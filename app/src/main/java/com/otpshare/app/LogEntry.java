package com.otpshare.app;

/** One line of the history. The detail never holds a full OTP. */
final class LogEntry {
    enum Type { SENT, SENT_LATE, NOT_SENT, COPIED, OTHER_SBM, LOOKALIKE, UPDATE_BLOCKED, UPDATE_FAILED, TEXT }

    final long time;
    final Type type;
    final String detail;

    LogEntry(long time, Type type, String detail) {
        this.time = time;
        this.type = type;
        this.detail = detail;
    }

    String encode() {
        return time + "|" + type + "|" + detail;
    }

    /** Lines written by version 1.2 and older hold ready-made text and are shown as they are. */
    static LogEntry decode(String line) {
        int first = line.indexOf('|');
        long time = Long.parseLong(line.substring(0, first));
        String rest = line.substring(first + 1);
        int second = rest.indexOf('|');
        if (second > 0) {
            for (Type t : Type.values()) {
                if (t.name().equals(rest.substring(0, second))) return new LogEntry(time, t, rest.substring(second + 1));
            }
        }
        return new LogEntry(time, Type.TEXT, rest);
    }
}
