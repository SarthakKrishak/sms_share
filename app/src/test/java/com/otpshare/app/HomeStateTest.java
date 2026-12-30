package com.otpshare.app;

import static com.otpshare.app.HomeState.*;
import static org.junit.Assert.*;

import org.junit.Test;

public class HomeStateTest {
    @Test public void autoSendSaysReadyOnlyWhenEverythingIsInPlace() {
        assertEquals(READY, of(true, Mode.AUTO, true, true, true));
        assertEquals(WAITING, of(true, Mode.AUTO, true, true, false));
        assertEquals(NEEDS_GROUP, of(true, Mode.AUTO, true, false, false));
        assertEquals(NEEDS_PERMISSION, of(true, Mode.AUTO, false, true, true));
    }

    @Test public void copyOnlyNeedsNoGroup() {
        assertEquals(COPY, of(true, Mode.COPY, true, false, false));
        assertEquals(NEEDS_PERMISSION, of(true, Mode.COPY, false, false, false));
    }

    @Test public void stoppedAndFirstRunComeFirst() {
        assertEquals(STOPPED, of(true, Mode.STOPPED, false, false, false));
        assertEquals(FIRST_RUN, of(false, Mode.STOPPED, true, false, false));
    }
}
