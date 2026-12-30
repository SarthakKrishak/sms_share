package com.otpshare.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;

final class Notifications {
    private static final String CH_STATUS = "status";
    private static final String CH_OTP = "otp";
    private static final String CH_UPDATE = "update";
    private static final int ID_STATUS = 1;
    private static final int ID_OTP = 2;
    private static final int ID_UPDATE = 3;
    private static final String X_LINK = "otpshare.link";
    private static final String X_LINK_GROUP = "otpshare.linkGroup";

    private Notifications() {}

    private static NotificationManager manager(Context c) {
        NotificationManager m = c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel(
                CH_STATUS, c.getString(R.string.channel_status), NotificationManager.IMPORTANCE_LOW));
        m.createNotificationChannel(new NotificationChannel(
                CH_OTP, c.getString(R.string.channel_otp), NotificationManager.IMPORTANCE_HIGH));
        m.createNotificationChannel(new NotificationChannel(
                CH_UPDATE, c.getString(R.string.channel_update), NotificationManager.IMPORTANCE_DEFAULT));
        return m;
    }

    static void updateAvailable(Context c, Release r) {
        if (r == null) {
            manager(c).cancel(ID_UPDATE);
            return;
        }
        manager(c).notify(ID_UPDATE, new Notification.Builder(c, CH_UPDATE)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(c.getString(R.string.update_title, r.name))
                .setContentText(c.getString(R.string.update_tap))
                .setGroup(CH_UPDATE)
                .setOnlyAlertOnce(true)
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, 0,
                        new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
                .build());
    }

    /** Shows the current mode with buttons to change it, or removes it when stopped. */
    static void refreshStatus(Context c) {
        new Store(c).dropExpiredWaiting();
        show(c, GroupLink.get(c));
    }

    static void clearSavedLink(Context c) {
        show(c, null);
    }

    private static void show(Context c, Notification.Action link) {
        NotificationManager m = manager(c);
        Store store = new Store(c);
        Mode mode = store.mode();
        if (mode == Mode.STOPPED) {
            m.cancel(ID_STATUS);
            return;
        }
        Chat group = store.group();
        boolean auto = mode == Mode.AUTO;
        String text;
        if (!auto) text = c.getString(R.string.status_copy_detail);
        else if (group == null) text = c.getString(R.string.status_no_group);
        else if (link == null) text = c.getString(R.string.status_waiting, group.name);
        else text = c.getString(R.string.status_ready, group.name);

        Notification.Builder b = new Notification.Builder(c, CH_STATUS)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(c.getString(auto ? R.string.status_auto : R.string.status_copy))
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                // Own group: otherwise Android bundles it with OTP alerts and hides the Stop button.
                .setGroup(CH_STATUS)
                .setOngoing(true)
                .setShowWhen(false)
                .setOnlyAlertOnce(true)
                .setContentIntent(PendingIntent.getActivity(c, 0,
                        new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
                .addAction(modeButton(c, auto ? Mode.COPY : Mode.AUTO,
                        auto ? R.string.mode_copy : R.string.mode_auto))
                .addAction(modeButton(c, Mode.STOPPED, R.string.btn_stop));
        if (link != null) {
            Bundle x = new Bundle();
            x.putParcelable(X_LINK, link);
            x.putString(X_LINK_GROUP, group.encode());
            b.addExtras(x);
        }
        m.notify(ID_STATUS, b.build());
    }

    /** The Reply button survives a restart of this app because Android holds this notification. */
    static Notification.Action savedLink(Context c, Chat group) {
        for (StatusBarNotification sbn : manager(c).getActiveNotifications()) {
            if (sbn.getId() != ID_STATUS) continue;
            Bundle x = sbn.getNotification().extras;
            if (group.sameAs(Chat.decode(x.getString(X_LINK_GROUP)))) return x.getParcelable(X_LINK);
        }
        return null;
    }

    static void alert(Context c, String code, boolean copyMode) {
        Intent tap = new Intent(c, CopyAndOpenActivity.class)
                .setData(Uri.parse("otp:" + code))
                .putExtra(CopyAndOpenActivity.EXTRA_CODE, code)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        String text = c.getString(copyMode ? R.string.alert_copied : R.string.alert_not_sent);
        // Shown instead of the code on a lock screen that hides private content.
        Notification locked = new Notification.Builder(c, CH_OTP)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(c.getString(R.string.alert_locked))
                .build();
        manager(c).notify(code, ID_OTP, new Notification.Builder(c, CH_OTP)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(OtpParser.toMessage(code))
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setGroup(CH_OTP)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(locked)
                .setAutoCancel(true)
                .setTimeoutAfter(15 * 60 * 1000)
                .setContentIntent(PendingIntent.getActivity(c, 0, tap, PendingIntent.FLAG_IMMUTABLE))
                .build());
    }

    static void cancelAlert(Context c, String code) {
        manager(c).cancel(code, ID_OTP);
    }

    private static Notification.Action modeButton(Context c, Mode mode, int label) {
        Intent i = new Intent(c, ModeReceiver.class).putExtra(ModeReceiver.EXTRA_MODE, mode.name());
        PendingIntent p = PendingIntent.getBroadcast(c, mode.ordinal(), i, PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(null, c.getString(label), p).build();
    }
}
