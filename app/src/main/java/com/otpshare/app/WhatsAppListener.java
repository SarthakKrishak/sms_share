package com.otpshare.app;

import android.app.Notification;
import android.app.RemoteInput;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Watches WhatsApp group notifications only to pick up their Reply button. */
public class WhatsAppListener extends NotificationListenerService {

    @Override
    public void onListenerConnected() {
        StatusBarNotification[] active = getActiveNotifications();
        if (active != null) for (StatusBarNotification sbn : active) handle(sbn);
        Notifications.refreshStatus(this);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        handle(sbn);
    }

    private void handle(StatusBarNotification sbn) {
        if (!WhatsApp.PACKAGES.contains(sbn.getPackageName())) return;
        Notification n = sbn.getNotification();
        Notification.Action reply = findReply(n);
        Chat chat = groupOf(sbn);
        if (reply == null || chat == null) return;

        Store store = new Store(this);
        Chat chosen = store.group();
        GroupLink.remember(chat, reply);
        if (chat.sameAs(chosen)) {
            Chat updated = chosen.updatedFrom(chat);
            if (!updated.encode().equals(chosen.encode())) store.setGroup(updated);
            Notifications.refreshStatus(this);
            OtpHandler.sendWaiting(this);
        } else if (chosen != null && chat.name.equalsIgnoreCase(chosen.name)) {
            store.logOnce(getString(R.string.log_lookalike, chat.name));
        }
        store.touch();
    }

    /** The group this notification belongs to, or null for a one-to-one chat. */
    private static Chat groupOf(StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        Bundle x = n.extras;
        String id = n.getShortcutId();
        boolean group = x.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)
                || (id != null && id.endsWith("@g.us"));
        if (!group) return null;
        CharSequence name = x.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE);
        if (name == null) name = x.getCharSequence("android.hiddenConversationTitle");
        if (name == null) {
            // Older layout: "Group name: Sender"
            CharSequence title = x.getCharSequence(Notification.EXTRA_TITLE);
            if (title == null) return null;
            int colon = title.toString().lastIndexOf(": ");
            name = colon > 0 ? title.subSequence(0, colon) : title;
        }
        String tag = sbn.getTag() == null ? null : sbn.getId() + ":" + sbn.getTag();
        Chat chat = new Chat(sbn.getPackageName(), id, tag, name.toString());
        return chat.name.isEmpty() || !chat.hasIdentity() ? null : chat;
    }

    private static Notification.Action findReply(Notification n) {
        List<Notification.Action> all = new ArrayList<>();
        if (n.actions != null) all.addAll(Arrays.asList(n.actions));
        all.addAll(new Notification.WearableExtender(n).getActions());
        for (Notification.Action a : all) {
            if (a.actionIntent == null || a.getRemoteInputs() == null) continue;
            for (RemoteInput in : a.getRemoteInputs()) if (in.getAllowFreeFormInput()) return a;
        }
        return null;
    }
}
