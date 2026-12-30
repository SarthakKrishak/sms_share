package com.otpshare.app;

import java.util.regex.Pattern;

/** A WhatsApp group as seen in a notification. */
final class Chat {
    private static final Pattern INVISIBLE =
            Pattern.compile("[\\u200e\\u200f\\u202a-\\u202e\\u2066-\\u2069]");
    /** WhatsApp appends "(3 messages)" to the group name when several are unread. */
    private static final Pattern UNREAD_COUNT = Pattern.compile(
            "\\s*\\([0-9]+\\s+(?:new\\s+)?(?:messages?|(?:नए\\s+)?(?:संदेश|मैसेज))\\)\\s*$",
            Pattern.CASE_INSENSITIVE);

    /** The app that posted the notification; Android vouches for it. */
    final String pkg;
    /** WhatsApp's own group id (…@g.us) when the notification carries one, otherwise empty. */
    final String jid;
    /** The notification's per-chat key, otherwise empty. */
    final String tag;
    /** Only for showing to people. Anyone can copy a name, so it never decides anything. */
    final String name;

    Chat(String pkg, String jid, String tag, String name) {
        this.pkg = clean(pkg);
        this.jid = jid != null && jid.endsWith("@g.us") ? clean(jid) : "";
        this.tag = clean(tag);
        this.name = cleanName(name);
    }

    private static String clean(String s) {
        return s == null ? "" : s.replaceAll("\\s", "");
    }

    static String cleanName(String raw) {
        if (raw == null) return "";
        String s = INVISIBLE.matcher(raw).replaceAll("").replaceAll("\\s+", " ").trim();
        return UNREAD_COUNT.matcher(s).replaceAll("").trim();
    }

    boolean hasIdentity() {
        return !pkg.isEmpty() && (!jid.isEmpty() || !tag.isEmpty());
    }

    /** Same app and same id. A group that merely has the same name is a different group. */
    boolean sameAs(Chat other) {
        if (other == null || !pkg.equals(other.pkg)) return false;
        if (!jid.isEmpty() && !other.jid.isEmpty()) return jid.equals(other.jid);
        return !tag.isEmpty() && tag.equals(other.tag);
    }

    /** The newest details of this group, keeping its id if this notification lacked one. */
    Chat updatedFrom(Chat newer) {
        return new Chat(pkg, newer.jid.isEmpty() ? jid : newer.jid,
                newer.tag.isEmpty() ? tag : newer.tag, newer.name);
    }

    String encode() {
        return String.join("\t", pkg, jid, tag, name);
    }

    static Chat decode(String s) {
        if (s == null) return null;
        String[] p = s.split("\t", -1);
        return p.length == 4 ? new Chat(p[0], p[1], p[2], p[3]) : null;
    }
}
