package com.otpshare.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Tapping an OTP notification copies the code again and opens WhatsApp for pasting. */
public class CopyAndOpenActivity extends Activity {
    static final String EXTRA_CODE = "code";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String code = getIntent().getStringExtra(EXTRA_CODE);
        if (code != null) {
            OtpHandler.copy(this, code);
            new Store(this).dropWaiting(code);
        }
        Intent open = WhatsApp.launchIntent(this);
        if (open != null) startActivity(open);
        finish();
    }
}
