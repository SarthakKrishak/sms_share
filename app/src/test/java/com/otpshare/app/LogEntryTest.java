package com.otpshare.app;

import static org.junit.Assert.*;

import org.junit.Test;

public class LogEntryTest {
    @Test public void survivesSaving() {
        LogEntry e = LogEntry.decode(new LogEntry(5, LogEntry.Type.LOOKALIKE, "A|B").encode());
        assertEquals(5, e.time);
        assertEquals(LogEntry.Type.LOOKALIKE, e.type);
        assertEquals("A|B", e.detail);
    }

    @Test public void showsLinesFromOlderVersionsAsTheyAre() {
        LogEntry e = LogEntry.decode("7|Another group is also named A|B.");
        assertEquals(LogEntry.Type.TEXT, e.type);
        assertEquals("Another group is also named A|B.", e.detail);
        assertEquals("\u2022\u202259 sent to group", LogEntry.decode("7|\u2022\u202259 sent to group").detail);
    }
}
