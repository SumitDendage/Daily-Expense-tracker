package io.github.sumitdendage.expensetracker.data;

import io.github.sumitdendage.expensetracker.model.Category;
import io.github.sumitdendage.expensetracker.model.Transaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvExporterTest {

    @Test
    void escapesOnlyWhenNeeded() {
        assertEquals("plain", CsvExporter.escape("plain"));
        assertEquals("\"a, b\"", CsvExporter.escape("a, b"));
        assertEquals("\"say \"\"hi\"\"\"", CsvExporter.escape("say \"hi\""));
        assertEquals("\"two\nlines\"", CsvExporter.escape("two\nlines"));
        assertEquals("", CsvExporter.escape(null));
    }

    @Test
    void writesAHeaderAndOneLinePerTransaction() {
        List<Transaction> rows = List.of(
                Transaction.create("ES1", LocalDate.of(2026, 3, 5), "Dinner, drinks", Category.FOOD,
                        new BigDecimal("-42.5")),
                Transaction.create("ES2", LocalDate.of(2026, 3, 6), "Salary", Category.SALARY,
                        new BigDecimal("2000")));
        Map<String, String> owners = Map.of("ES1", "Pepa Ruiz", "ES2", "Juan Pérez");

        List<String> lines = CsvExporter.toLines(rows, owners::get);

        assertEquals(List.of(
                "﻿" + CsvExporter.HEADER,
                "2026-03-05,ES1,Pepa Ruiz,\"Dinner, drinks\",Food & dining,Expense,-42.50",
                "2026-03-06,ES2,Juan Pérez,Salary,Salary,Income,2000.00"), lines);
    }

    @Test
    void writesUtf8(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("export.csv");
        CsvExporter.write(file, List.of(Transaction.create("ES2", LocalDate.of(2026, 3, 6), "Café",
                Category.FOOD, new BigDecimal("-3"))), number -> "Juan Pérez");
        String text = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(text.startsWith("﻿Date,"));
        assertTrue(text.contains("Juan Pérez,Café"));
    }
}
