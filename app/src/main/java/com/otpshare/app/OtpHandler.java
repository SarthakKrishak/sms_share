package com.otpshare.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.PersistableBundle;

/** What happens to an OTP once it has arrived. */
final class OtpHandler {
    private OtpHandler() {}

    static void onOtp(Context c, String code) {
        Store store = new Store(c);
        switch (store.mode()) {
            case AUTO:
                if (GroupLink.sendOtp(c, code)) {
                    store.log(LogEntry.Type.SENT, OtpParser.mask(code));
                } else {
                    store.addWaiting(code);
                    copy(c, code);
                    Notifications.alert(c, code, false);
                    store.log(LogEntry.Type.NOT_SENT, OtpParser.mask(code));
                }
                break;
            case COPY:
                copy(c, code);
                Notifications.alert(c, code, true);
                store.log(LogEntry.Type.COPIED, OtpParser.mask(code));
                break;
            case STOPPED:
                break;
        }
    }

    /** Sends codes that were held back, as soon as the group becomes reachable again. */
    static void sendWaiting(Context c) {
        Store store = new Store(c);
        if (store.mode() != Mode.AUTO) return;
        for (String code : store.takeWaiting()) {
            if (GroupLink.sendOtp(c, code)) {
                Notifications.cancelAlert(c, code);
                store.logSentLate(OtpParser.mask(code));
            } else {
                store.addWaiting(code);
            }
        }
    }

    static void copy(Context c, String code) {
        ClipData clip = ClipData.newPlainText("OTP", OtpParser.toMessage(code));
        // Android then hides the code in its on-screen clipboard preview.
        PersistableBundle x = new PersistableBundle();
        x.putBoolean("android.content.extra.IS_SENSITIVE", true);
        clip.getDescription().setExtras(x);
        c.getSystemService(ClipboardManager.class).setPrimaryClip(clip);
    }
}
