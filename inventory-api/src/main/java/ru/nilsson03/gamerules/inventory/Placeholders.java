package ru.nilsson03.gamerules.inventory;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Placeholders {
    private static final Pattern TOKEN = Pattern.compile("\\{([a-zA-Z0-9_-]+)}");

    private Placeholders() {
    }

    /** Creates a mutable map from alternating placeholder names and values. */
    public static Map<String, String> of(Object... pairs) {
        if (pairs.length % 2 != 0) {
            throw new IllegalArgumentException("Expected placeholder name/value pairs");
        }
        Map<String, String> values = new HashMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            if (!(pairs[index] instanceof String)) {
                throw new IllegalArgumentException("Placeholder names must be strings");
            }
            values.put((String) pairs[index], String.valueOf(pairs[index + 1]));
        }
        return values;
    }

    public static String replace(String text, Map<String, String> values) {
        Matcher matcher = TOKEN.matcher(text);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(result, Matcher.quoteReplacement(
                    values.getOrDefault(matcher.group(1), matcher.group())));
        }
        return matcher.appendTail(result).toString();
    }
}
