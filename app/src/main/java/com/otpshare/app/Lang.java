package com.otpshare.app;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/** The language picked with the button in the app. Until then the phone's own language is used. */
final class Lang {
    private static final String HINDI = "hi";
    private static final String ENGLISH = "en";

    private Lang() {}

    /** The same context, but giving out texts in the picked language. */
    static Context wrap(Context c) {
        String picked = new Store(c).language();
        if (picked == null) return c;
        Configuration only = new Configuration();
        // A new Configuration would also reset the text size; 0 leaves the phone's setting alone.
        only.fontScale = 0;
        only.setLocale(Locale.forLanguageTag(picked));
        return c.createConfigurationContext(only);
    }

    /** Switches between Hindi and English, going by what the given screen shows now. */
    static void toggle(Context screen) {
        String now = screen.getResources().getConfiguration().getLocales().get(0).getLanguage();
        new Store(screen).setLanguage(HINDI.equals(now) ? ENGLISH : HINDI);
    }
}
