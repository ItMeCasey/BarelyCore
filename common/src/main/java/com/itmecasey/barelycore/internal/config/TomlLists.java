package com.itmecasey.barelycore.internal.config;

import java.util.ArrayList;
import java.util.List;

/** A TOML array of strings on one line, such as {@code ["a", "b"]}. */
public final class TomlLists {
    private TomlLists() {
    }

    public static String write(List<?> values) {
        var out = new StringBuilder("[");
        for (Object value : values) {
            if (out.length() > 1) {
                out.append(", ");
            }
            out.append('"').append(value.toString().replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")).append('"');
        }
        return out.append(']').toString();
    }

    /** The strings of the array; null when the text is not one. */
    public static List<String> read(String raw) {
        String text = raw.strip();
        if (!text.startsWith("[")) {
            return null;
        }
        List<String> values = new ArrayList<>();
        int i = 1;
        while (i < text.length()) {
            char c = text.charAt(i++);
            if (c == ']') {
                return List.copyOf(values);
            }
            if (c == ',' || Character.isWhitespace(c)) {
                continue;
            }
            if (c != '"' && c != '\'') {
                return null;
            }
            var value = new StringBuilder();
            boolean closed = false;
            while (i < text.length() && !closed) {
                char next = text.charAt(i++);
                if (next == c) {
                    closed = true;
                } else if (next == '\\' && c == '"' && i < text.length()) {
                    char escaped = text.charAt(i++);
                    value.append(escaped == 'n' ? '\n' : escaped);
                } else {
                    value.append(next);
                }
            }
            if (!closed) {
                return null;
            }
            values.add(value.toString());
        }
        return null;
    }
}
