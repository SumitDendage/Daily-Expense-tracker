package io.github.sumitdendage.expensetracker.model;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * A bank account or wallet whose transactions are tracked.
 *
 * @param number unique account identifier, such as an IBAN; whitespace is removed and letters are upper-cased
 * @param owner  name of the account holder
 */
public record Account(String number, String owner) {

    public Account {
        number = normalizeNumber(number);
        owner = Text.clean(owner, "Owner");
    }

    /**
     * Normalises an account number so that {@code "es91 2100"} and {@code "ES912100"} refer to the same account.
     *
     * @throws IllegalArgumentException when nothing is left after normalising
     */
    public static String normalizeNumber(String raw) {
        String normalized = raw == null ? "" : raw
                .replace("﻿", "")
                .replaceAll("[\\s;]+", "")
                .toUpperCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Account number is required.");
        }
        return normalized;
    }

    /** The last four characters behind bullets, e.g. {@code •••• 1332}. */
    public String maskedNumber() {
        return number.length() <= 4 ? number : "•••• " + number.substring(number.length() - 4);
    }

    /** The number in groups of four, e.g. {@code ES91 2100 0418 ...}, as printed on statements. */
    public String groupedNumber() {
        return number.replaceAll("(.{4})(?!$)", "$1 ");
    }

    /** Up to two initials of the owner, e.g. {@code PR} for "Pepa Ruiz". */
    public String initials() {
        return Arrays.stream(owner.split("\\s+"))
                .filter(part -> !part.isEmpty())
                .limit(2)
                .map(part -> part.substring(0, 1).toUpperCase(Locale.ROOT))
                .collect(Collectors.joining());
    }
}
