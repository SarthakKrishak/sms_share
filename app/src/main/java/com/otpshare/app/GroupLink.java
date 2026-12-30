package com.otpshare.app;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds the "Reply" button of the latest notification from each WhatsApp group. The button keeps
 * working after the notification is gone, so one group message is enough to send many OTPs.
 *
 * <p>This is the only way anything leaves the app, and it can carry only two things: an OTP or the
 * fixed test message. Other groups are kept in memory for the group list and never saved.
 */
final class GroupLink {
    private static final String TAG = "OtpShare";
    private static final int MAX_GROUPS = 30;
    private static final Map<String, Notification.Action> LINKS = new LinkedHashMap<>();

    private GroupLink() {}

    static void remember(Chat chat, Notification.Action reply) {
        LINKS.keySet().removeIf(k -> chat.sameAs(Chat.decode(k)));
        LINKS.put(chat.encode(), reply);
        if (LINKS.size() > MAX_GROUPS) LINKS.remove(LINKS.keySet().iterator().next());
    }

    /** Groups heard from since the app started, newest first. */
    static List<Chat> seenGroups() {
        List<Chat> out = new ArrayList<>();
        for (String k : LINKS.keySet()) out.add(0, Chat.decode(k));
        return out;
    }

    static Notification.Action get(Context c) {
        Chat group = new Store(c).group();
        if (group == null) return null;
        for (Map.Entry<String, Notification.Action> e : LINKS.entrySet()) {
            if (group.sameAs(Chat.decode(e.getKey()))) return e.getValue();
        }
        // The process was restarted: take back the copy kept inside our own status notification.
        Notification.Action saved = Notifications.savedLink(c, group);
        if (saved != null) LINKS.put(group.encode(), saved);
        return saved;
    }

    static boolean sendOtp(Context c, String code) {
        return OtpParser.isCode(code) && send(c, OtpParser.toMessage(code));
    }

    static boolean sendTest(Context c) {
        return send(c, c.getString(R.string.test_text));
    }

    /** Hands the text to WhatsApp. False means it was certainly not sent. */
    private static boolean send(Context c, String text) {
        Notification.Action reply = get(c);
        if (reply == null) return false;
        // The button must belong to the very app the chosen group is in.
        if (!new Store(c).group().pkg.equals(reply.actionIntent.getCreatorPackage())) {
            forget(c);
            return false;
        }
        RemoteInput[] inputs = reply.getRemoteInputs();
        Bundle typed = new Bundle();
        for (RemoteInput in : inputs) typed.putCharSequence(in.getResultKey(), text);
        Intent fill = new Intent();
        RemoteInput.addResultsToIntent(inputs, fill, typed);
        if (Build.VERSION.SDK_INT >= 28) {
            RemoteInput.setResultsSource(fill, RemoteInput.SOURCE_FREE_FORM_INPUT);
        }
        try {
            reply.actionIntent.send(c, 0, fill);
            return true;
        } catch (PendingIntent.CanceledException e) {
            Log.w(TAG, "WhatsApp withdrew the reply button");
            forget(c);
            return false;
        }
    }

    private static void forget(Context c) {
        Chat group = new Store(c).group();
        LINKS.keySet().removeIf(k -> group.sameAs(Chat.decode(k)));
        Notifications.clearSavedLink(c);
    }
}
