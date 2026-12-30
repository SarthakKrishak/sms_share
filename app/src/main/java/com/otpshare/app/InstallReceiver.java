package com.otpshare.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.util.Log;

/** Android reports here how the installation of an update is going. */
public class InstallReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent ask = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (ask != null) c.startActivity(ask.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        if (status == PackageInstaller.STATUS_SUCCESS || status == PackageInstaller.STATUS_FAILURE_ABORTED) return;
        Log.w("OtpShare", "Install status " + status + ": " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
        new Store(c).log(c.getString(status == PackageInstaller.STATUS_FAILURE_BLOCKED
                ? R.string.log_update_blocked : R.string.log_update_failed));
    }
}
