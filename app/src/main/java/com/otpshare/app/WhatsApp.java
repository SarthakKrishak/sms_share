package com.otpshare.app;

import android.content.Context;
import android.content.Intent;

import java.util.Arrays;
import java.util.List;

final class WhatsApp {
    static final List<String> PACKAGES = Arrays.asList("com.whatsapp", "com.whatsapp.w4b");

    private WhatsApp() {}

    static Intent launchIntent(Context c) {
        for (String p : PACKAGES) {
            Intent i = c.getPackageManager().getLaunchIntentForPackage(p);
            if (i != null) return i;
        }
        return null;
    }
}
