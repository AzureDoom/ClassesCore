package com.azuredoom.classescore.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import javax.annotation.Nullable;

import com.azuredoom.classescore.ClassesCore;
import com.azuredoom.classescore.data.ClassDefinition;
import com.azuredoom.classescore.data.ClassRegistry;

/**
 * A utility class providing helper methods for UI-related tasks, including string handling and sorting of class-related
 * data structures. This class is not meant to be instantiated.
 */
public final class UIUtil {

    private UIUtil() {}

    public static final int ROWS_PER_PAGE = 8;

    /**
     * Retrieves a sorted list of {@link ClassDefinition} objects. The sorting is performed based on the display name of
     * each class, ignoring the case. Any null entries in the list of classes are filtered out.
     *
     * @return a sorted {@link List} containing non-null {@link ClassDefinition} objects, ordered by their lowercased
     *         display names.
     */
    public static List<ClassDefinition> getSortedClasses() {
        return ClassesCore.getClassRegistryIfPresent()
            .map(ClassRegistry::all)
            .orElse(List.of())
            .stream()
            .filter(Objects::nonNull)
            .sorted(Comparator.comparing(def -> safe(def.displayName()).toLowerCase()))
            .toList();
    }

    /**
     * Ensures that the provided string is not null by returning an empty string if the input is null, or the original
     * string otherwise.
     *
     * @param value the string to be checked; can be null.
     * @return an empty string if the input is null, or the original string if it is non-null.
     */
    public static String safe(@Nullable String value) {
        return value == null ? "" : value;
    }

    public static String rowDescription(@Nullable String value) {
        var text = safe(value).replaceAll("(?U)\\s+", " ").strip();
        var lines = new ArrayList<String>();
        while (!text.isEmpty() && lines.size() < 3) {
            var limit = lines.size() == 2 ? 40 : 41;
            if (text.codePointCount(0, text.length()) <= limit) {
                lines.add(text);
                text = "";
                break;
            }
            var end = text.offsetByCodePoints(0, limit);
            var space = text.lastIndexOf(' ', end);
            if (space > 0) {
                end = space;
            }
            lines.add(text.substring(0, end).stripTrailing());
            text = text.substring(end).stripLeading();
        }
        if (!text.isEmpty()) {
            var last = lines.size() - 1;
            lines.set(last, lines.get(last) + "…");
        }
        return String.join("\n", lines);
    }

    public static int previewDescriptionHeight(@Nullable String value) {
        var lines = 0;
        for (var paragraph : safe(value).split("\\R", -1)) {
            var columns = 0;
            lines++;
            for (var word : paragraph.split("(?U)\\s+")) {
                var length = word.codePointCount(0, word.length());
                if (length == 0) {
                    continue;
                }
                if (columns > 0 && columns + 1 + length > 30) {
                    lines++;
                    columns = 0;
                }
                if (columns > 0) {
                    columns++;
                }
                columns += length;
                lines += (columns - 1) / 30;
                columns = (columns - 1) % 30 + 1;
            }
        }
        return Math.max(24, lines * 19 + 4);
    }
}
