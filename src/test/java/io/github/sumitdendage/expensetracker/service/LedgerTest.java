package io.github.sumitdendage.expensetracker.service;

import io.github.sumitdendage.expensetracker.data.DataStore;
import io.github.sumitdendage.expensetracker.data.TextFileStore;
import io.github.sumitdendage.expensetracker.model.Account;
import io.github.sumitdendage.expensetracker.model.Category;
import io.github.sumitdendage.expensetracker.model.Transaction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LedgerTest {

    private static final LocalDate DAY = LocalDate.of(2026, 3, 1);

    @TempDir
    Path dir;

    private TextFileStore store;
    private Ledger ledger;
    private Account pepa;
    private Account juan;

    @BeforeEach
    void setUp() {
        store = new TextFileStore(dir);
        ledger = new Ledger(store, Runnable::run);
        pepa = ledger.addAccount("ES91 2100", "Pepa Ruiz");
        juan = ledger.addAccount("IE29 AIBK", "Juan Pérez");
    }

    @AfterEach
    void tearDown() {
        ledger.shutdown();
    }

    private Transaction add(Account account, int day, String description, Category category, String amount) {
        Transaction t = Transaction.create(account.number(), DAY.withDayOfMonth(day), description, category,
                new BigDecimal(amount));
        ledger.add(t);
        return t;
    }

    @Test
    void refusesADuplicateAccountNumber() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ledger.addAccount("es912100", "Someone else"));
        assertTrue(error.getMessage().contains("ES912100"));
        assertEquals(2, ledger.accounts().size());
    }

    @Test
    void transactionsNeedAnExistingAccount() {
        Transaction orphan = Transaction.create("NOPE", DAY, "Lunch", Category.FOOD, BigDecimal.TEN.negate());
        assertThrows(IllegalArgumentException.class, () -> ledger.add(orphan));
        assertTrue(ledger.transactions().isEmpty());
    }

    @Test
    void exposedListsAreReadOnly() {
        Transaction lunch = add(pepa, 2, "Lunch", Category.FOOD, "-12");
        assertThrows(UnsupportedOperationException.class, () -> ledger.accounts().add(new Account("X1", "Eve")));
        assertThrows(UnsupportedOperationException.class, () -> ledger.transactions().remove(lunch));
        assertThrows(UnsupportedOperationException.class, () -> ledger.scopedTransactions().clear());
    }

    @Test
    void updateReplacesTheEntryWithTheSameId() {
        Transaction lunch = add(pepa, 2, "Lunch", Category.FOOD, "-12");
        Transaction edited = new Transaction(lunch.id(), juan.number(), lunch.date(), "Team lunch",
                Category.FOOD, new BigDecimal("-15"));

        ledger.update(edited);

        assertEquals(List.of(edited), ledger.transactions());
        Transaction stranger = Transaction.create(pepa.number(), DAY, "Ghost", Category.FOOD, BigDecimal.ONE);
        assertThrows(NoSuchElementException.class, () -> ledger.update(stranger));
    }

    @Test
    void deleteCanBeUndoneInPlace() {
        Transaction first = add(pepa, 1, "First", Category.FOOD, "-1");
        Transaction second = add(pepa, 2, "Second", Category.FOOD, "-2");
        Transaction third = add(pepa, 3, "Third", Category.FOOD, "-3");

        int index = ledger.delete(second);
        assertEquals(1, index);
        assertEquals(List.of(first, third), ledger.transactions());
        assertEquals(-1, ledger.delete(second), "already deleted");

        ledger.restore(index, second);
        assertEquals(List.of(first, second, third), ledger.transactions());
        ledger.restore(index, second);
        assertEquals(3, ledger.transactions().size(), "restoring twice must not duplicate");
    }

    @Test
    void undoIsIgnoredOnceTheAccountIsGone() {
        Transaction lunch = add(pepa, 2, "Lunch", Category.FOOD, "-12");
        int index = ledger.delete(lunch);
        ledger.removeAccount(pepa);
        ledger.restore(index, lunch);
        assertTrue(ledger.transactions().isEmpty());
    }

    @Test
    void reversingAddsACancellingEntryOnce() {
        Transaction salary = add(pepa, 1, "Salary", Category.SALARY, "2500");

        Transaction reversal = ledger.reverse(salary, DAY.plusDays(4));

        assertEquals(List.of(salary, reversal), ledger.transactions());
        assertTrue(ledger.isReversed(salary));
        assertFalse(ledger.isReversed(reversal));
        assertEquals(0, Analytics.balance(ledger.transactions()).signum());
        assertThrows(IllegalStateException.class, () -> ledger.reverse(salary, DAY));
        assertThrows(IllegalStateException.class, () -> ledger.reverse(reversal, DAY));
    }

    @Test
    void identicalRecurringEntriesAreReversedOneAtATime() {
        Transaction january = add(pepa, 1, "Apartment rent", Category.HOUSING, "-950");
        Transaction february = add(pepa, 2, "Apartment rent", Category.HOUSING, "-950");
        Transaction march = add(pepa, 3, "Apartment rent", Category.HOUSING, "-950");
        Transaction otherAccount = add(juan, 1, "Apartment rent", Category.HOUSING, "-950");

        ledger.reverse(february, DAY.withDayOfMonth(10));

        // One reversal cancels one payment (the earliest), never all payments that look the same.
        assertTrue(ledger.isReversed(january));
        assertFalse(ledger.isReversed(february));
        assertFalse(ledger.isReversed(march));
        assertFalse(ledger.isReversed(otherAccount));

        ledger.reverse(march, DAY.withDayOfMonth(11));
        assertTrue(ledger.isReversed(february));
        assertFalse(ledger.isReversed(march));
        ledger.reverse(march, DAY.withDayOfMonth(12));
        assertTrue(ledger.isReversed(march));
        assertThrows(IllegalStateException.class, () -> ledger.reverse(march, DAY));
    }

    @Test
    void aReversalOfADifferentAmountDoesNotCount() {
        Transaction rent = add(pepa, 1, "Rent", Category.HOUSING, "-950");
        add(pepa, 2, "Canceled: Rent", Category.HOUSING, "100");
        assertFalse(ledger.isReversed(rent));
    }

    @Test
    void scopeNarrowsTheTransactionsShown() {
        Transaction pepaLunch = add(pepa, 2, "Lunch", Category.FOOD, "-12");
        Transaction juanTaxi = add(juan, 3, "Taxi", Category.TRANSPORT, "-20");

        assertEquals(List.of(pepaLunch, juanTaxi), ledger.scopedTransactions());
        ledger.scopeProperty().set(juan);
        assertEquals(List.of(juanTaxi), ledger.scopedTransactions());
        Transaction juanLater = add(juan, 4, "Bus", Category.TRANSPORT, "-2");
        assertEquals(List.of(juanTaxi, juanLater), ledger.scopedTransactions());
        assertEquals(List.of(pepaLunch), ledger.transactionsOf(pepa));
    }

    @Test
    void removingAnAccountRemovesItsTransactionsAndScope() {
        add(pepa, 2, "Lunch", Category.FOOD, "-12");
        Transaction juanTaxi = add(juan, 3, "Taxi", Category.TRANSPORT, "-20");
        ledger.scopeProperty().set(pepa);

        ledger.removeAccount(pepa);

        assertEquals(List.of(juan), ledger.accounts());
        assertEquals(List.of(juanTaxi), ledger.transactions());
        assertNull(ledger.scopeProperty().get());
    }

    @Test
    void everyChangeIsSavedAndLoadsBack() throws IOException {
        add(pepa, 2, "Lunch", Category.FOOD, "-12");
        Transaction salary = add(juan, 1, "Salary", Category.SALARY, "2000");
        ledger.reverse(salary, DAY.withDayOfMonth(5));
        ledger.flush();

        Ledger reloaded = new Ledger(store, Runnable::run);
        try {
            reloaded.load();
            assertEquals(ledger.accounts(), reloaded.accounts());
            assertEquals(describe(ledger.transactions()), describe(reloaded.transactions()));
            assertTrue(reloaded.isReversed(reloaded.transactions().get(1)));
        } finally {
            reloaded.shutdown();
        }
    }

    @Test
    void reportsFailedSaves() {
        AtomicReference<Throwable> reported = new AtomicReference<>();
        Ledger failing = new Ledger(new BrokenStore(), Runnable::run);
        try {
            failing.setOnSaveError(reported::set);
            failing.addAccount("ES1", "Pepa");
            failing.flush();
            assertInstanceOf(IOException.class, reported.get());
            assertEquals(1, failing.accounts().size(), "the change stays in memory");
        } finally {
            failing.shutdown();
        }
    }

    private static List<String> describe(List<Transaction> transactions) {
        List<String> lines = new ArrayList<>();
        for (Transaction t : transactions) {
            lines.add(String.join("|", t.accountNumber(), t.date().toString(), t.description(),
                    t.category().name(), t.amount().toPlainString()));
        }
        return lines;
    }

    /** A store whose disk is always full. */
    private static final class BrokenStore implements DataStore {

        @Override
        public List<Account> loadAccounts() {
            return List.of();
        }

        @Override
        public List<Transaction> loadTransactions() {
            return List.of();
        }

        @Override
        public void saveAccounts(List<Account> accounts) throws IOException {
            throw new IOException("No space left on device");
        }

        @Override
        public void saveTransactions(List<Transaction> transactions) throws IOException {
            throw new IOException("No space left on device");
        }

        @Override
        public String location() {
            return "nowhere";
        }
    }
}
