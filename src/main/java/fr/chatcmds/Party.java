package fr.chatcmds;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Names of your current party, read from the chat only (the API does not know the party).
 * Filled by /p list, join / leave messages and Party > chat lines.
 */
final class Party {
    private Party() {}

    private static final Pattern NAME = Pattern.compile("\\w{1,16}");
    private static final Pattern RANK = Pattern.compile("\\[[^\\]]*\\]");
    private static final Pattern JOINED = Pattern.compile("^(?:\\[[^\\]]+\\] ?)*(\\w{1,16}) joined the party\\.$");
    private static final Pattern YOU_JOINED = Pattern.compile("^You have joined (?:\\[[^\\]]+\\] ?)*(\\w{1,16})'s? party!$");
    private static final Pattern WITH = Pattern.compile("^You'll be partying with: (.+)$");
    private static final Pattern LEFT = Pattern.compile(
            "^(?:\\[[^\\]]+\\] ?)*(\\w{1,16}) (?:has left the party|was removed from the party|has been removed from the party).*$");
    private static final Pattern CHAT = Pattern.compile("^Party > (?:\\[[^\\]]+\\] ?)*(\\w{1,16}): .*$");
    private static final Pattern LIST_HEADER = Pattern.compile("^Party Members \\(\\d+\\)$");
    private static final Pattern LIST_LINE = Pattern.compile("^Party (?:Leader|Moderators|Members): (.*)$");

    private static final Set<String> MEMBERS = new LinkedHashSet<>();

    static synchronized void observe(String text) {
        if (LIST_HEADER.matcher(text).matches()) {
            MEMBERS.clear();
            return;
        }
        Matcher l = LIST_LINE.matcher(text);
        if (l.matches()) {
            for (String part : l.group(1).split("●")) addName(part);
            return;
        }
        Matcher w = WITH.matcher(text);
        if (w.matches()) {
            for (String part : w.group(1).split(",")) addName(part);
            return;
        }
        Matcher j = JOINED.matcher(text);
        if (j.matches()) {
            MEMBERS.add(j.group(1));
            return;
        }
        Matcher yj = YOU_JOINED.matcher(text);
        if (yj.matches()) {
            MEMBERS.clear();
            MEMBERS.add(yj.group(1));
            return;
        }
        Matcher left = LEFT.matcher(text);
        if (left.matches()) {
            MEMBERS.remove(left.group(1));
            return;
        }
        Matcher c = CHAT.matcher(text);
        if (c.matches()) {
            MEMBERS.add(c.group(1));
            return;
        }
        if (text.startsWith("You left the party")
                || text.startsWith("You are not currently in a party")
                || text.startsWith("The party was disbanded")
                || text.contains("has disbanded the party")
                || text.startsWith("You have been kicked from the party")) {
            MEMBERS.clear();
        }
    }

    private static void addName(String raw) {
        String n = RANK.matcher(raw).replaceAll("").trim();
        if (NAME.matcher(n).matches()) MEMBERS.add(n);
    }

    /** Party members other than you, in the order they were seen. */
    static synchronized List<String> members(String me) {
        List<String> out = new ArrayList<>();
        for (String m : MEMBERS) if (me == null || !m.equalsIgnoreCase(me)) out.add(m);
        return out;
    }
}
