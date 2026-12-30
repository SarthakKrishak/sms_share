package com.otpshare.app;

/** The one thing the top of the screen has to say. */
enum HomeState {
    FIRST_RUN, STOPPED, NEEDS_PERMISSION, NEEDS_GROUP, WAITING, READY, COPY;

    static HomeState of(boolean setupDone, Mode mode, boolean permissionsOk, boolean hasGroup, boolean hasLink) {
        if (!setupDone) return FIRST_RUN;
        if (mode == Mode.STOPPED) return STOPPED;
        if (!permissionsOk) return NEEDS_PERMISSION;
        if (mode == Mode.COPY) return COPY;
        if (!hasGroup) return NEEDS_GROUP;
        return hasLink ? READY : WAITING;
    }
}
