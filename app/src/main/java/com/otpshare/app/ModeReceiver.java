package com.otpshare.app;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

/** Handles the mode buttons on the status notification. */
public class ModeReceiver extends BroadcastReceiver {
    static final String EXTRA_MODE = "mode";

    @Override
    public void onReceive(Context c, Intent intent) {
        apply(c, Mode.valueOf(intent.getStringExtra(EXTRA_MODE)));
    }

    static void apply(Context c, Mode mode) {
        Store store = new Store(c);
        // Codes held back earlier must not go out after he has changed his mind.
        if (mode != Mode.AUTO) store.takeWaiting();
        store.setMode(mode);
        // While stopped, Android does not hand this app any text messages at all.
        c.getPackageManager().setComponentEnabledSetting(new ComponentName(c, SmsReceiver.class),
                mode == Mode.STOPPED ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP);
        Notifications.refreshStatus(c);
    }
}
