package io.github.sumitdendage.expensetracker.model;

/** Small helpers for cleaning user-entered text before it is stored. */
final class Text {

    private Text() {
    }

    /**
     * Strips the value and removes characters that would break the
     * semicolon-separated storage format (separators, line breaks, BOMs).
     *
     * @throws IllegalArgumentException when the cleaned value is empty
     */
    static String clean(String value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " is required.");
        }
        String cleaned = value
                .replace("﻿", "")
                .replace(';', ',')
                .replaceAll("\\R", " ")
                .strip();
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return cleaned;
    }
}
