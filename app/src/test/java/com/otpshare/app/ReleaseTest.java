package com.otpshare.app;

import static org.junit.Assert.*;

import org.junit.Test;

public class ReleaseTest {
    private static final String SHA = "ab12".repeat(16);

    private static String file(String code, String name, String sha, String notes) {
        return "versionCode=" + code + "\nversionName=" + name + "\nsha256=" + sha + "\nnotes=" + notes + "\n";
    }

    @Test public void readsAGoodFile() {
        Release r = Release.parse(file("4", "1.3", SHA.toUpperCase(), "New SMS wording. नया"));
        assertEquals(4, r.code);
        assertEquals("1.3", r.name);
        assertEquals(SHA, r.sha256);
        assertEquals("New SMS wording. नया", r.notes);
        assertEquals("OTPShare-4.apk", r.fileName());
    }

    @Test public void refusesDamagedFiles() {
        assertNull(Release.parse(null));
        assertNull(Release.parse(""));
        assertNull(Release.parse("<html>404</html>"));
        assertNull(Release.parse(file("../4", "1.3", SHA, "")));
        assertNull(Release.parse(file("-4", "1.3", SHA, "")));
        assertNull(Release.parse(file("4", "1.3/x", SHA, "")));
        assertNull(Release.parse(file("4", "1.3", "abc", "")));
        assertNull(Release.parse("notes=\\uZZZZ"));
    }

    @Test public void cutsVeryLongNotes() {
        assertEquals(300, Release.parse(file("4", "1.3", SHA, "a".repeat(5000))).notes.length());
    }
}
