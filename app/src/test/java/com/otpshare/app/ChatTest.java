package com.otpshare.app;

import static org.junit.Assert.*;

import org.junit.Test;

public class ChatTest {
    private static final String WA = "com.whatsapp";

    @Test public void dropsUnreadCountButKeepsRealBrackets() {
        assertEquals("SBM Blocks", Chat.cleanName("SBM Blocks (3 messages)"));
        assertEquals("SBM Blocks", Chat.cleanName("\u200eSBM Blocks (1 message)"));
        assertEquals("SBM (2026 batch)", Chat.cleanName("SBM (2026 batch)"));
    }

    @Test public void aCopiedNameIsNeverEnough() {
        assertFalse(new Chat(WA, "1@g.us", "1:a", "SBM").sameAs(new Chat(WA, "2@g.us", "1:a", "SBM")));
        assertFalse(new Chat(WA, null, "1:a", "SBM").sameAs(new Chat(WA, null, "1:b", "SBM")));
        assertFalse(new Chat(WA, null, null, "SBM").sameAs(new Chat(WA, null, null, "SBM")));
        assertFalse(new Chat(WA, "1@g.us", null, "SBM").sameAs(new Chat(WA, null, "1:a", "SBM")));
        assertFalse(new Chat(WA, null, null, "SBM").hasIdentity());
    }

    @Test public void anotherAppIsNeverTheSameGroup() {
        assertFalse(new Chat(WA, "1@g.us", "1:a", "SBM").sameAs(new Chat("com.whatsapp.w4b", "1@g.us", "1:a", "SBM")));
    }

    @Test public void theSameGroupIsRecognised() {
        Chat first = new Chat(WA, null, "1:a", "SBM");
        Chat later = new Chat(WA, "1@g.us", "1:a", "SBM Blocks");
        assertTrue(first.sameAs(later));
        Chat merged = first.updatedFrom(later);
        assertTrue(merged.sameAs(new Chat(WA, "1@g.us", "1:changed", "SBM Blocks")));
        assertEquals("SBM Blocks", merged.name);
    }

    @Test public void privateChatIdsAreNotGroups() {
        assertFalse(new Chat(WA, "9198@s.whatsapp.net", null, "Ramesh").hasIdentity());
    }

    @Test public void survivesSaving() {
        Chat c = Chat.decode(new Chat(WA, "1@g.us", "1:ab=\n", "SBM ब्लॉक").encode());
        assertEquals("1@g.us", c.jid);
        assertEquals("1:ab=", c.tag);
        assertEquals("SBM ब्लॉक", c.name);
        assertNull(Chat.decode(null));
        assertNull(Chat.decode("\tSBM"));
    }
}
