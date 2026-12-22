package com.itmecasey.barelycore.fabric.platform;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The part of TOML the config files use: sections, comments and one value per line. */
final class TomlText {
    record Entry(String section, String key, String comment, Object value) {}

    private TomlText() {}

    static String write(List<Entry> entries) {
        Map<String, StringBuilder> sections = new LinkedHashMap<>();
        sections.put("", new StringBuilder());
        for (Entry entry : entries) {
            var text = sections.computeIfAbsent(entry.section(), key -> new StringBuilder());
            if (entry.comment() != null) entry.comment().lines().forEach(line -> text.append("# ").append(line).append('\n'));
            text.append(entry.key()).append(" = ").append(format(entry.value())).append('\n');
        }
        var out = new StringBuilder();
        sections.forEach((section, text) -> {
            if (!section.isEmpty()) out.append('[').append(section).append("]\n");
            out.append(text);
        });
        return out.toString();
    }

    private static String format(Object value) {
        if (value instanceof Boolean || value instanceof Number) return value.toString();
        if (value instanceof List<?> list) return com.itmecasey.barelycore.internal.config.TomlLists.write(list);
        String text = value instanceof Enum<?> constant ? constant.name() : value.toString();
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + '"';
    }

    /** Dotted path to raw text: strings lose their quotes, everything else is as written. */
    static Map<String, String> read(String text) {
        Map<String, String> values = new LinkedHashMap<>();
        String section = "";
        for (String raw : text.split("\\R")) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length() - 1).strip() + ".";
                continue;
            }
            int equals = line.indexOf('=');
            if (equals < 0) continue;
            String value = line.substring(equals + 1).strip();
            if (value.startsWith("\"")) {
                value = unquote(value);
            } else if (!value.startsWith("[") && value.indexOf('#') >= 0) {
                value = value.substring(0, value.indexOf('#')).strip();
            }
            values.put(section + line.substring(0, equals).strip(), value);
        }
        return values;
    }

    private static String unquote(String quoted) {
        var out = new StringBuilder();
        for (int i = 1; i < quoted.length(); i++) {
            char c = quoted.charAt(i);
            if (c == '"') break;
            if (c == '\\' && i + 1 < quoted.length()) {
                char next = quoted.charAt(++i);
                out.append(next == 'n' ? '\n' : next);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
