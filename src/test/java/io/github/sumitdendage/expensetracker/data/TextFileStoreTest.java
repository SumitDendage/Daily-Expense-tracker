package io.github.sumitdendage.expensetracker.data;

import io.github.sumitdendage.expensetracker.model.Account;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextFileStoreTest {

    @TempDir
    Path dir;

    @Test
    void missingFilesMeanNoData() throws IOException {
        TextFileStore store = new TextFileStore(dir.resolve("does-not-exist"));
        assertEquals(List.of(), store.loadAccounts());
        assertEquals(List.of(), store.loadTransactions());
    }

    @Test
    void savedDataLoadsBackUnchanged() throws IOException {
        TextFileStore store = new TextFileStore(dir);
        List<Account> accounts = List.of(new Account("ES91 2100", "Pepa Ruiz"), new Account("IE29", "Juan Pérez"));
        List<Transaction> transactions = List.of(
                Transaction.create("ES912100", LocalDate.of(2026, 1, 31), "Salary", Category.SALARY,
                        new BigDecimal("2500")),
                Transaction.create("IE29", LocalDate.of(2026, 2, 3), "Café, croissant", Category.FOOD,
                        new BigDecimal("-6.4")),
                Transaction.create("IE29", LocalDate.of(2026, 2, 4), "Canceled: Café, croissant", Category.FOOD,
                        new BigDecimal("6.40")));

        store.saveAccounts(accounts);
        store.saveTransactions(transactions);

        assertEquals(accounts, store.loadAccounts());
        List<Transaction> loaded = store.loadTransactions();
        assertEquals(transactions.size(), loaded.size());
        for (int i = 0; i < transactions.size(); i++) {
            Transaction expected = transactions.get(i);
            Transaction actual = loaded.get(i);
            assertEquals(expected.accountNumber(), actual.accountNumber());
            assertEquals(expected.date(), actual.date());
            assertEquals(expected.description(), actual.description());
            assertEquals(expected.category(), actual.category());
            assertEquals(expected.amount(), actual.amount());
        }
        assertFalse(Files.exists(dir.resolve(TextFileStore.TRANSACTIONS_FILE + ".tmp")), "temp file left behind");
    }

    @Test
    void writesTheDocumentedFormat() throws IOException {
        TextFileStore store = new TextFileStore(dir);
        store.saveTransactions(List.of(Transaction.create("ES1", LocalDate.of(2026, 3, 5), "Groceries",
                Category.FOOD, new BigDecimal("-45.5"))));
        assertEquals(List.of("ES1;05/03/2026;Groceries;-45.50;FOOD"),
                Files.readAllLines(dir.resolve(TextFileStore.TRANSACTIONS_FILE)));
    }

    @Test
    void readsFilesFromTheOriginalAppWithoutCategories() throws IOException {
        Files.writeString(dir.resolve(TextFileStore.TRANSACTIONS_FILE), String.join("\n",
                "ES1;01/03/2026;Salary March;1500.00",
                "ES1;5/3/2026;Grocery shopping;-45,5",
                "ES1;06/03/2026;Canceled: Salary March;-1500.00",
                "ES1;07/03/2026;Canceled: Grocery shopping;45.50",
                "ES1;08/03/2026;Mystery;-3"));

        List<Transaction> loaded = new TextFileStore(dir).loadTransactions();

        assertEquals(List.of(Category.SALARY, Category.FOOD, Category.SALARY, Category.FOOD, Category.OTHER_EXPENSE),
                loaded.stream().map(Transaction::category).toList());
        assertEquals(new BigDecimal("-45.50"), loaded.get(1).amount());
        assertEquals(LocalDate.of(2026, 3, 5), loaded.get(1).date());
    }

    @Test
    void unknownCategoryIsGuessedInstead() throws IOException {
        Files.writeString(dir.resolve(TextFileStore.TRANSACTIONS_FILE), "ES1;01/03/2026;Taxi home;-12;SPACESHIPS\n");
        assertEquals(Category.TRANSPORT, new TextFileStore(dir).loadTransactions().get(0).category());
    }

    @Test
    void skipsBrokenLinesAndKeepsTheRest() throws IOException {
        Files.writeString(dir.resolve(TextFileStore.TRANSACTIONS_FILE), String.join("\n",
                "this is not a transaction",
                "ES1;31/02/2026;Impossible date;-1",
                "ES1;yesterday;Bad date;-1",
                "ES1;01/03/2026;Bad amount;twelve",
                ";01/03/2026;No account;-1",
                "ES1;01/03/2026;   ;-1",
                "",
                "ES1;02/03/2026;Lunch;-9.90;FOOD"));
        Files.writeString(dir.resolve(TextFileStore.ACCOUNTS_FILE), String.join("\n",
                "only-one-column",
                "ES1;Pepa",
                "es1;Duplicate of the first",
                "ES2;   "));

        TextFileStore store = new TextFileStore(dir);
        List<Transaction> transactions = store.loadTransactions();
        assertEquals(1, transactions.size());
        assertEquals("Lunch", transactions.get(0).description());
        assertEquals(List.of(new Account("ES1", "Pepa")), store.loadAccounts());
    }

    @Test
    void ignoresByteOrderMarks() throws IOException {
        Files.writeString(dir.resolve(TextFileStore.ACCOUNTS_FILE), "﻿ES1;Pepa\r\nES2;Juan﻿\r\n");
        assertEquals(List.of(new Account("ES1", "Pepa"), new Account("ES2", "Juan")),
                new TextFileStore(dir).loadAccounts());
    }

    @Test
    void fallsBackToLatin1ForOldWindowsFiles() throws IOException {
        Files.write(dir.resolve(TextFileStore.ACCOUNTS_FILE), "IE29;Juan Pérez\n".getBytes(StandardCharsets.ISO_8859_1));
        assertEquals("Juan Pérez", new TextFileStore(dir).loadAccounts().get(0).owner());
    }

    @Test
    void readsUtf8() throws IOException {
        Files.write(dir.resolve(TextFileStore.ACCOUNTS_FILE), "IE29;Juan Pérez ₹\n".getBytes(StandardCharsets.UTF_8));
        assertEquals("Juan Pérez ₹", new TextFileStore(dir).loadAccounts().get(0).owner());
    }

    @Test
    void createsTheFolderWhenSaving() throws IOException {
        Path nested = dir.resolve("a").resolve("b");
        new TextFileStore(nested).saveAccounts(List.of(new Account("ES1", "Pepa")));
        assertTrue(Files.isRegularFile(nested.resolve(TextFileStore.ACCOUNTS_FILE)));
    }
}
