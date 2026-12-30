package com.otpshare.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Everything the app remembers, kept in its private storage. */
final class Store {
    private static final int MAX_LOG = 15;
    private static final int MAX_WAITING = 5;
    static final long WAITING_LIFETIME_MS = 5 * 60 * 1000;

    /** In memory only, so that no OTP is written to storage for this. */
    private static String lastSms;

    private final SharedPreferences prefs;

    Store(Context c) {
        prefs = c.getApplicationContext().getSharedPreferences("otpshare", Context.MODE_PRIVATE);
    }

    SharedPreferences prefs() { return prefs; }

    Mode mode() {
        try {
            return Mode.valueOf(prefs.getString("mode", Mode.STOPPED.name()));
        } catch (IllegalArgumentException e) {
            return Mode.STOPPED;
        }
    }

    void setMode(Mode m) { prefs.edit().putString("mode", m.name()).apply(); }

    Chat group() { return Chat.decode(prefs.getString("group", null)); }

    void setGroup(Chat c) { prefs.edit().putString("group", c.encode()).apply(); }

    /** True only the first time a given text is seen; a repeated code in a new text still counts. */
    static boolean isNewSms(String code, long sentAt) {
        String key = code + "@" + sentAt;
        if (key.equals(lastSms)) return false;
        lastSms = key;
        return true;
    }

    /** Codes that could not be sent yet because WhatsApp gave us no way to reply. */
    void addWaiting(String code) {
        List<String> all = lines("waiting");
        all.add(0, System.currentTimeMillis() + "|" + code);
        putLines("waiting", all, MAX_WAITING);
    }

    /** Returns the codes still worth sending, oldest first, and forgets them. */
    List<String> takeWaiting() {
        List<String> fresh = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (String line : lines("waiting")) {
            int bar = line.indexOf('|');
            if (now - Long.parseLong(line.substring(0, bar)) <= WAITING_LIFETIME_MS) {
                fresh.add(0, line.substring(bar + 1));
            }
        }
        prefs.edit().remove("waiting").apply();
        return fresh;
    }

    /** Held-back codes are the only full OTPs ever stored; remove them once they are too old. */
    void dropExpiredWaiting() {
        List<String> all = lines("waiting");
        long oldest = System.currentTimeMillis() - WAITING_LIFETIME_MS;
        if (all.removeIf(l -> Long.parseLong(l.substring(0, l.indexOf('|'))) < oldest)) {
            putLines("waiting", all, MAX_WAITING);
        }
    }

    void dropWaiting(String code) {
        List<String> all = lines("waiting");
        if (all.removeIf(l -> l.endsWith("|" + code))) putLines("waiting", all, MAX_WAITING);
    }

    /** The last downloaded latest.txt. */
    String latest() { return prefs.getString("latest", null); }

    void setLatest(String text) { prefs.edit().putString("latest", text).apply(); }

    void log(String text) {
        List<String> all = lines("log");
        all.add(0, System.currentTimeMillis() + "|" + text);
        putLines("log", all, MAX_LOG);
    }

    /** For warnings that could repeat with every message. */
    void logOnce(String text) {
        List<String> all = lines("log");
        if (all.isEmpty() || !all.get(0).endsWith("|" + text)) log(text);
    }

    List<String> log() { return lines("log"); }

    /** Nudges the open screen to redraw when something outside the preferences changed. */
    void touch() { prefs.edit().putLong("tick", System.nanoTime()).apply(); }

    private List<String> lines(String key) {
        List<String> out = new ArrayList<>();
        for (String s : prefs.getString(key, "").split("\n")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    private void putLines(String key, List<String> lines, int max) {
        prefs.edit().putString(key, String.join("\n", lines.subList(0, Math.min(max, lines.size())))).apply();
    }
}
