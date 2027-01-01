package com.itmecasey.barelycore.internal.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** How the config screen splits its sections into pages and searches them. */
public final class ConfigPages {
    /** The values under one header; an empty title has no header row. */
    public record Section<T>(String title, List<T> values) {}

    /** One row of a page: the value at {@code entry} of a section, or its header when {@code entry} is -1. */
    public record Line(int section, int entry) {}

    private ConfigPages() {}

    /** The rows all sections take on one endless page. */
    public static <T> int lines(List<Section<T>> sections) {
        return sections.stream().mapToInt(section -> section.values().size() + (section.title().isEmpty() ? 0 : 1)).sum();
    }

    /**
     * Pages of at most {@code rows} rows. A section that does not fit in what is left of a page starts on the next one;
     * only one longer than a whole page is split, with its header again on each page.
     */
    public static <T> List<List<Line>> paginate(List<Section<T>> sections, int rows) {
        List<List<Line>> pages = new ArrayList<>();
        List<Line> page = new ArrayList<>();
        for (int s = 0; s < sections.size(); s++) {
            // With room for a single row there is none for a header.
            boolean titled = !sections.get(s).title().isEmpty() && rows > 1;
            int size = sections.get(s).values().size();
            if (!page.isEmpty() && page.size() + size + (titled ? 1 : 0) > rows) {
                pages.add(page);
                page = new ArrayList<>();
            }
            for (int e = 0; e < size; e++) {
                if (page.size() >= rows) {
                    pages.add(page);
                    page = new ArrayList<>();
                }
                if (titled && (e == 0 || page.isEmpty())) {
                    page.add(new Line(s, -1));
                }
                page.add(new Line(s, e));
            }
        }
        if (!page.isEmpty()) {
            pages.add(page);
        }
        return pages;
    }

    /** The first page with a row of {@code section}. */
    public static int pageOf(List<List<Line>> pages, int section) {
        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i).stream().anyMatch(line -> line.section() == section)) {
                return i;
            }
        }
        return 0;
    }

    /** The values whose section and name together hold every word of {@code query}, whatever the case. */
    public static <T> List<Section<T>> search(List<Section<T>> sections, String query,
            Function<Section<T>, String> category, Function<T, String> name) {
        String[] words = query.toLowerCase(Locale.ROOT).strip().split("\\s+");
        List<Section<T>> found = new ArrayList<>();
        for (Section<T> section : sections) {
            List<T> values = section.values().stream().filter(value -> {
                String text = (category.apply(section) + " " + name.apply(value)).toLowerCase(Locale.ROOT);
                for (String word : words) {
                    if (!text.contains(word)) {
                        return false;
                    }
                }
                return true;
            }).toList();
            if (!values.isEmpty()) {
                found.add(new Section<>(section.title(), values));
            }
        }
        return found;
    }
}
