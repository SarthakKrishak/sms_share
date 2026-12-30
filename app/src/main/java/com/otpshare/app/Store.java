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

    void setMode(Mode m) { prefs.edit().putString("mode", m.name()).putBoolean("setup_done", true).apply(); }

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

    void log(LogEntry.Type type, String detail) {
        List<String> all = lines("log");
        all.add(0, new LogEntry(System.currentTimeMillis(), type, detail).encode());
        putLines("log", all, MAX_LOG);
    }

    /** For warnings that could repeat with every message. */
    void logOnce(LogEntry.Type type, String detail) {
        List<LogEntry> all = log();
        if (all.isEmpty() || all.get(0).type != type || !all.get(0).detail.equals(detail)) log(type, detail);
    }

    /** A held-back OTP went out after all: its "not sent" line becomes "sent". */
    void logSentLate(String maskedCode) {
        List<String> all = lines("log");
        for (String line : all) {
            LogEntry e = LogEntry.decode(line);
            if (e.type == LogEntry.Type.NOT_SENT && e.detail.equals(maskedCode)) {
                all.remove(line);
                break;
            }
        }
        putLines("log", all, MAX_LOG);
        log(LogEntry.Type.SENT_LATE, maskedCode);
    }

    List<LogEntry> log() {
        List<LogEntry> out = new ArrayList<>();
        for (String line : lines("log")) out.add(LogEntry.decode(line));
        return out;
    }

    /** True once he has chosen a group or a mode; until then the screen shows only the setup. */
    boolean setupDone() {
        return prefs.getBoolean("setup_done", false) || group() != null || mode() != Mode.STOPPED;
    }

    /** "hi" or "en" once picked in the app, otherwise null. */
    String language() { return prefs.getString("language", null); }

    void setLanguage(String tag) { prefs.edit().putString("language", tag).apply(); }

    boolean autostartSeen() { return prefs.getBoolean("autostart_seen", false); }

    void setAutostartSeen() { prefs.edit().putBoolean("autostart_seen", true).apply(); }

    /** Redraws the app's screen, set only while it is open. */
    static Runnable screen;

    /** Something outside the preferences changed. Costs nothing while the screen is closed. */
    static void touch() { if (screen != null) screen.run(); }

    private List<String> lines(String key) {
        List<String> out = new ArrayList<>();
        for (String s : prefs.getString(key, "").split("\n")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    private void putLines(String key, List<String> lines, int max) {
        prefs.edit().putString(key, String.join("\n", lines.subList(0, Math.min(max, lines.size())))).apply();
    }
}
