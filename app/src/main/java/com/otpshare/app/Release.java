package com.otpshare.app;

import java.io.IOException;
import java.io.StringReader;
import java.util.Properties;

/** The small "latest.txt" file that says which version is newest. Every field is checked. */
final class Release {
    final int code;
    final String name;
    final String sha256;
    final String notes;

    private Release(int code, String name, String sha256, String notes) {
        this.code = code;
        this.name = name;
        this.sha256 = sha256;
        this.notes = notes;
    }

    /** Returns null when the text is damaged or not in the expected form. */
    static Release parse(String text) {
        if (text == null) return null;
        Properties p = new Properties();
        try {
            p.load(new StringReader(text));
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
        String code = p.getProperty("versionCode", "").trim();
        String name = p.getProperty("versionName", "").trim();
        String sha = p.getProperty("sha256", "").trim().toLowerCase(java.util.Locale.ROOT);
        String notes = p.getProperty("notes", "").trim();
        if (!code.matches("[0-9]{1,6}") || !name.matches("[0-9.]{1,12}") || !sha.matches("[0-9a-f]{64}")) {
            return null;
        }
        return new Release(Integer.parseInt(code), name, sha,
                notes.length() > 300 ? notes.substring(0, 300) : notes);
    }

    String fileName() {
        return "OTPShare-" + code + ".apk";
    }
}
