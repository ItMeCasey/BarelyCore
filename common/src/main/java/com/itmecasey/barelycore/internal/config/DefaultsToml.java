package com.itmecasey.barelycore.internal.config;

import java.util.LinkedHashMap;
import java.util.Map;

/** Reads the part of TOML that config files use: sections, comments and one value per line. */
final class DefaultsToml {
    private DefaultsToml() {}

    /** Dotted path to raw text: strings lose their quotes, everything else is as written. */
    static Map<String, String> read(String text) {
        Map<String, String> values = new LinkedHashMap<>();
        String section = "";
        for (String raw : text.split("\\R")) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("[") && line.indexOf(']') > 0) {
                section = key(line.substring(1, line.indexOf(']'))) + ".";
                continue;
            }
            int equals = line.indexOf('=');
            if (equals < 0) {
                continue;
            }
            String value = line.substring(equals + 1).strip();
            if (value.startsWith("\"")) {
                value = unquote(value);
            } else if (value.startsWith("'") && value.indexOf('\'', 1) > 0) {
                value = value.substring(1, value.indexOf('\'', 1));
            } else if (!value.startsWith("[") && value.indexOf('#') >= 0) {
                value = value.substring(0, value.indexOf('#')).strip();
            }
            values.put(section + key(line.substring(0, equals)), value);
        }
        return values;
    }

    private static String key(String written) {
        return written.strip().replace("\"", "");
    }

    static String value(Object value) {
        if (value instanceof Boolean || value instanceof Number) {
            return value.toString();
        }
        if (value instanceof java.util.List<?> list) {
            return TomlLists.write(list);
        }
        String text = value instanceof Enum<?> constant ? constant.name() : value.toString();
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + '"';
    }

    private static String unquote(String quoted) {
        StringBuilder out = new StringBuilder();
        for (int i = 1; i < quoted.length(); i++) {
            char c = quoted.charAt(i);
            if (c == '"') {
                break;
            }
            if (c == '\\' && i + 1 < quoted.length()) {
                char next = quoted.charAt(++i);
                out.append(next == 'n' ? '\n' : next == 't' ? '\t' : next);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
