package com.itmecasey.barelycore.internal.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Turns config names such as {@code maxRange} or {@code max_range} into words for a screen. */
public final class ConfigText {
    private ConfigText() {}

    public static String humanize(String name) {
        List<String> words = new ArrayList<>();
        StringBuilder word = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == '_' || c == '-' || c == ' ' || c == '.') {
                flush(words, word);
            } else {
                boolean boundary = i > 0 && Character.isUpperCase(c) && (Character.isLowerCase(name.charAt(i - 1))
                        || Character.isDigit(name.charAt(i - 1)) || i + 1 < name.length()
                                && Character.isLowerCase(name.charAt(i + 1)) && Character.isUpperCase(name.charAt(i - 1)));
                if (boundary) flush(words, word);
                word.append(c);
            }
        }
        flush(words, word);
        return String.join(" ", words);
    }

    private static void flush(List<String> words, StringBuilder word) {
        if (word.length() == 0) return;
        String text = word.toString();
        words.add(text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1).toLowerCase(Locale.ROOT));
        word.setLength(0);
    }
}
