package com.otpshare.app;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Decides whether a text is an SBM login OTP, and pulls the code out of it. */
final class OtpParser {
    /** AD-SBMGOI-S, AX-SBMGOI-S and any other operator prefix, but nothing else. */
    private static final Pattern SENDER =
            Pattern.compile("^(?:[A-Z]{2}-)?SBMGOI(?:-[A-Z])?$", Pattern.CASE_INSENSITIVE);
    /**
     * The whole login text, word for word. Deliberately strict: a password reset or any other code
     * from the same sender must never be shared.
     */
    private static final Pattern LOGIN_TEXT = Pattern.compile(
            "^\\s*Your mobile verification code\\s*:\\s*([0-9]{4,8})\\s*\\.?\\s*-\\s*SBM-?G\\s*\\.?\\s*$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CODE = Pattern.compile("^[0-9]{4,8}$");

    private OtpParser() {}

    static boolean isSbmSender(String sender) {
        return sender != null && SENDER.matcher(sender.trim()).matches();
    }

    /** Returns the code, or null when the text is anything other than the login OTP. */
    static String findCode(String body) {
        if (body == null) return null;
        Matcher m = LOGIN_TEXT.matcher(body);
        return m.matches() ? m.group(1) : null;
    }

    static boolean isCode(String s) {
        return s != null && CODE.matcher(s).matches();
    }

    static String toMessage(String code) {
        return "OTP - " + code;
    }

    /** For the history: enough to recognise a code, not enough to use it. */
    static String mask(String code) {
        return "\u2022\u2022\u2022\u2022" + code.substring(code.length() - 2);
    }
}
