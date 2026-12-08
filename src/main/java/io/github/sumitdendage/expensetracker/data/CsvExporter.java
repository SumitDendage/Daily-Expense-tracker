package io.github.sumitdendage.expensetracker.data;

import io.github.sumitdendage.expensetracker.model.Transaction;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Writes transactions to a CSV file that opens cleanly in Excel, LibreOffice and Google Sheets. */
public final class CsvExporter {

    static final String HEADER = "Date,Account,Owner,Description,Category,Type,Amount";

    private CsvExporter() {
    }

    /**
     * @param ownerOf looks up the account owner's name for an account number
     */
    public static void write(Path file, List<Transaction> rows, Function<String, String> ownerOf) throws IOException {
        Files.write(file, toLines(rows, ownerOf), StandardCharsets.UTF_8);
    }

    static List<String> toLines(List<Transaction> rows, Function<String, String> ownerOf) {
        List<String> lines = new ArrayList<>(rows.size() + 1);
        // A byte-order mark tells Excel the file is UTF-8, so names like "Pérez" survive.
        lines.add("﻿" + HEADER);
        for (Transaction t : rows) {
            lines.add(String.join(",",
                    t.date().toString(),
                    escape(t.accountNumber()),
                    escape(ownerOf.apply(t.accountNumber())),
                    escape(t.description()),
                    escape(t.category().label()),
                    t.type().label(),
                    t.amount().toPlainString()));
        }
        return lines;
    }

    static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }
}
