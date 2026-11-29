package com.laylatrip.assistant;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Passenger count parser for the guided (non-LLM) investor demonstration.
 * Explicit numeric traveler counts win; a spouse traveling WITH the user counts as two.
 * This is a limited keyword heuristic, not general natural-language understanding.
 */
final class TravelerCountParser {
    private static final Pattern EXPLICIT = Pattern.compile(
        "(?iu)(\\d{1,2})\\s*(?:travelers?|travellers?|people|persons?|adults?|مسافرين|مسافر|اشخاص|افراد)"
    );
    private static final Pattern SELF = Pattern.compile("(?u)(?:^|\\s)(?:انا|احنا|نحن)(?:\\s|$)");
    private static final Pattern SPOUSE = Pattern.compile("(?u)(?:مراتي|زوجتي|جوزي|زوجي)");
    private static final Pattern WITH_SPOUSE = Pattern.compile(
        "(?u)(?:^|\\s)(?:مع|معايا|معي|ومعايا)\\s+(?:مراتي|زوجتي|جوزي|زوجي)(?:\\s|$)|(?:^|\\s)و(?:مراتي|زوجتي|جوزي|زوجي)(?:\\s|$)"
    );

    private TravelerCountParser() {}

    static int parse(String message, Integer previousCount) {
        String q = normalize(message);
        Matcher match = EXPLICIT.matcher(q);
        if (match.find()) {
            try { return Integer.parseInt(match.group(1)); }
            catch (NumberFormatException ignored) { /* use heuristic */ }
        }
        boolean englishPair = q.contains("my wife and i") || q.contains("my husband and i")
            || q.contains("me and my wife") || q.contains("me and my husband")
            || q.contains("with my wife") || q.contains("with my husband")
            || q.contains("my wife and me") || q.contains("my husband and me")
            || q.contains("couple");
        boolean arabicPair = WITH_SPOUSE.matcher(q).find()
            || (SELF.matcher(q).find() && SPOUSE.matcher(q).find())
            || q.contains("احنا الاتنين") || q.contains("نحن الاثنين");
        if (arabicPair || englishPair) return 2;
        return previousCount == null ? 1 : previousCount;
    }

    private static String normalize(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '٠' && ch <= '٩') ch = (char) ('0' + ch - '٠');
            if (ch >= '۰' && ch <= '۹') ch = (char) ('0' + ch - '۰');
            if (ch == 'أ' || ch == 'إ' || ch == 'آ') ch = 'ا';
            if (ch == 'ى') ch = 'ي';
            if ((ch >= '\u064B' && ch <= '\u065F') || ch == '\u0640') continue;
            if (Character.isLetterOrDigit(ch)) b.append(ch); else b.append(' ');
        }
        return b.toString().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }
}
