package io.github.sumitdendage.expensetracker.data;

import io.github.sumitdendage.expensetracker.model.Account;
import io.github.sumitdendage.expensetracker.model.Category;
import io.github.sumitdendage.expensetracker.model.Transaction;
import io.github.sumitdendage.expensetracker.model.TransactionType;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Stores data in two semicolon-separated text files, compatible with the original version of the app:
 *
 * <pre>
 * accounts.txt      number;owner
 * transactions.txt  accountNumber;dd/MM/yyyy;description;amount;CATEGORY
 * </pre>
 *
 * The category column is new and optional: older four-column lines are still read and get a category
 * guessed from their description. Files are written to a temporary file first and then moved into
 * place, so a crash mid-save never leaves a half-written file behind.
 */
public final class TextFileStore implements DataStore {

    public static final String ACCOUNTS_FILE = "accounts.txt";
    public static final String TRANSACTIONS_FILE = "transactions.txt";

    private static final Logger LOG = Logger.getLogger(TextFileStore.class.getName());
    private static final String SEPARATOR = ";";
    private static final DateTimeFormatter WRITE_DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    /** Strict, so an impossible date such as 31/02 is reported instead of quietly becoming 28/02. */
    private static final DateTimeFormatter READ_DATE = DateTimeFormatter.ofPattern("d/M/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private final Path directory;

    public TextFileStore(Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
    }

    public Path directory() {
        return directory;
    }

    @Override
    public String location() {
        return directory.toString();
    }

    @Override
    public List<Account> loadAccounts() throws IOException {
        List<Account> accounts = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        List<String> lines = readLines(directory.resolve(ACCOUNTS_FILE));
        for (int i = 0; i < lines.size(); i++) {
            String[] parts = lines.get(i).split(SEPARATOR, -1);
            if (parts.length < 2) {
                skip(ACCOUNTS_FILE, i, "expected number;owner");
                continue;
            }
            try {
                Account account = new Account(parts[0], parts[1]);
                if (seen.add(account.number())) {
                    accounts.add(account);
                }
            } catch (IllegalArgumentException e) {
                skip(ACCOUNTS_FILE, i, e.getMessage());
            }
        }
        return accounts;
    }

    @Override
    public List<Transaction> loadTransactions() throws IOException {
        List<Transaction> transactions = new ArrayList<>();
        List<String> lines = readLines(directory.resolve(TRANSACTIONS_FILE));
        for (int i = 0; i < lines.size(); i++) {
            String[] parts = lines.get(i).split(SEPARATOR, -1);
            if (parts.length < 4) {
                skip(TRANSACTIONS_FILE, i, "expected account;date;description;amount");
                continue;
            }
            try {
                LocalDate date = LocalDate.parse(parts[1].strip(), READ_DATE);
                String description = parts[2];
                BigDecimal amount = new BigDecimal(parts[3].strip().replace(',', '.'));
                Category category = (parts.length > 4 ? Category.parse(parts[4]) : Optional.<Category>empty())
                        .orElseGet(() -> Category.guess(description, legacyType(description, amount)));
                transactions.add(Transaction.create(parts[0], date, description, category, amount));
            } catch (DateTimeParseException | IllegalArgumentException e) {
                skip(TRANSACTIONS_FILE, i, e.getMessage());
            }
        }
        return transactions;
    }

    @Override
    public void saveAccounts(List<Account> accounts) throws IOException {
        writeAtomically(ACCOUNTS_FILE, accounts.stream()
                .map(a -> a.number() + SEPARATOR + a.owner())
                .toList());
    }

    @Override
    public void saveTransactions(List<Transaction> transactions) throws IOException {
        writeAtomically(TRANSACTIONS_FILE, transactions.stream()
                .map(t -> String.join(SEPARATOR,
                        t.accountNumber(),
                        WRITE_DATE.format(t.date()),
                        t.description(),
                        t.amount().toPlainString(),
                        t.category().name()))
                .toList());
    }

    /** Older files have no category; a reversal of income is negative but still belongs to an income category. */
    private static TransactionType legacyType(String description, BigDecimal amount) {
        TransactionType bySign = TransactionType.ofAmount(amount);
        return description.startsWith(Transaction.REVERSAL_PREFIX) ? bySign.opposite() : bySign;
    }

    private void writeAtomically(String fileName, List<String> lines) throws IOException {
        Files.createDirectories(directory);
        Path target = directory.resolve(fileName);
        Path temp = directory.resolve(fileName + ".tmp");
        Files.write(temp, lines, StandardCharsets.UTF_8);
        try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Reads non-blank lines as UTF-8, falling back to ISO-8859-1 for files written by the old
     * version with a Windows code page. Byte-order marks are dropped wherever they appear.
     */
    static List<String> readLines(Path file) throws IOException {
        if (Files.notExists(file)) {
            return List.of();
        }
        byte[] bytes = Files.readAllBytes(file);
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            text = new String(bytes, StandardCharsets.ISO_8859_1);
        }
        return text.replace("﻿", "")
                .lines()
                .filter(line -> !line.isBlank())
                .toList();
    }

    private static void skip(String file, int index, String reason) {
        LOG.log(Level.WARNING, "Skipping line {0} of {1}: {2}", new Object[]{index + 1, file, reason});
    }
}
