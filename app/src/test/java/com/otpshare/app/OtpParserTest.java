package com.otpshare.app;

import static org.junit.Assert.*;

import org.junit.Test;

public class OtpParserTest {
    @Test public void readsTheRealMessage() {
        assertEquals("204659", OtpParser.findCode("Your mobile verification code : 204659.-SBM-G"));
        assertEquals("001234", OtpParser.findCode("Your mobile verification code: 001234. - SBM-G \n"));
        assertEquals("OTP - 204659", OtpParser.toMessage("204659"));
    }

    @Test public void refusesEveryOtherText() {
        for (String s : new String[]{
                "Your password reset code : 204659.-SBM-G",
                "Your OTP is 204659",
                "Your mobile verification code : 204659.-SBM-G. Payment of Rs 9000 approved",
                "Alert! Your mobile verification code : 204659.-SBM-G",
                "Your mobile verification code : 204659 or 111111.-SBM-G",
                "Your mobile verification code : 9876543210.-SBM-G",
                "Your mobile verification code : 204659.-HDFC",
                "Swachh Bharat Mission: 10500 villages declared ODF Plus", "", null})
            assertNull(String.valueOf(s), OtpParser.findCode(s));
    }

    @Test public void onlyPlainDigitsCountAsACode() {
        assertTrue(OtpParser.isCode("204659"));
        for (String s : new String[]{"204659 hi", "abc", "123", "123456789", "२०४६५९", "", null})
            assertFalse(String.valueOf(s), OtpParser.isCode(s));
    }

    @Test public void historyHidesTheCode() {
        assertEquals("\u2022\u2022\u2022\u202259", OtpParser.mask("204659"));
    }

    @Test public void acceptsOnlySbmSenders() {
        for (String s : new String[]{"AD-SBMGOI-S", "AX-SBMGOI-S", "VM-SBMGOI-S", "SBMGOI", "ax-sbmgoi-s"})
            assertTrue(s, OtpParser.isSbmSender(s));
        for (String s : new String[]{"AX-SBIINB-S", "AD-HDFCBK-S", "AX-XSBMGOI-S", "SBMGOI2", "+919876543210", "", null})
            assertFalse(String.valueOf(s), OtpParser.isSbmSender(s));
    }
}
