package io.github.sumitdendage.expensetracker.service;

import io.github.sumitdendage.expensetracker.data.DataStore;
import io.github.sumitdendage.expensetracker.model.Account;
import io.github.sumitdendage.expensetracker.model.Transaction;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The app's single source of truth: observable lists of accounts and transactions that the UI binds to.
 *
 * <p>Every change is saved right away on a dedicated background thread, so the UI never waits for the
 * disk. Saves run in the order the changes were made, each with a snapshot of the data at that moment.
 * Must be used from the JavaFX application thread (or one thread, in tests).</p>
 */
public final class Ledger {

    private static final Logger LOG = Logger.getLogger(Ledger.class.getName());

    private final DataStore store;
    private final Executor uiExecutor;
    private final ExecutorService io;

    private final ObservableList<Account> accounts = FXCollections.observableArrayList();
    private final ObservableList<Account> accountsView = FXCollections.unmodifiableObservableList(accounts);
    private final ObservableList<Transaction> transactions = FXCollections.observableArrayList();
    private final ObservableList<Transaction> transactionsView = FXCollections.unmodifiableObservableList(transactions);
    private final ObjectProperty<Account> scope = new SimpleObjectProperty<>(this, "scope");
    private final FilteredList<Transaction> scoped = new FilteredList<>(transactionsView);

    private Consumer<Throwable> onSaveError = error -> { };

    /** Creates a ledger that reports save errors on the JavaFX application thread. */
    public Ledger(DataStore store) {
        this(store, Platform::runLater);
    }

    /**
     * @param uiExecutor runs save-error callbacks; {@code Runnable::run} in tests
     */
    public Ledger(DataStore store, Executor uiExecutor) {
        this.store = Objects.requireNonNull(store);
        this.uiExecutor = Objects.requireNonNull(uiExecutor);
        this.io = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ledger-io");
            thread.setDaemon(true);
            return thread;
        });
        scoped.predicateProperty().bind(Bindings.createObjectBinding(() -> {
            Account account = scope.get();
            Predicate<Transaction> all = t -> true;
            return account == null ? all : t -> t.accountNumber().equals(account.number());
        }, scope));
    }

    // ------------------------------------------------------------------ queries

    public DataStore store() {
        return store;
    }

    /** All accounts, read-only. */
    public ObservableList<Account> accounts() {
        return accountsView;
    }

    /** All transactions of all accounts, read-only. */
    public ObservableList<Transaction> transactions() {
        return transactionsView;
    }

    /** Transactions of the account in {@link #scopeProperty()}, or of every account when the scope is empty. */
    public ObservableList<Transaction> scopedTransactions() {
        return scoped;
    }

    /** The account the dashboard and lists focus on; {@code null} means all accounts. */
    public ObjectProperty<Account> scopeProperty() {
        return scope;
    }

    public Optional<Account> findAccount(String number) {
        return accounts.stream().filter(a -> a.number().equals(number)).findFirst();
    }

    public List<Transaction> transactionsOf(Account account) {
        return transactions.stream().filter(t -> t.accountNumber().equals(account.number())).toList();
    }

    /**
     * Whether this transaction has been cancelled by a reversal entry ("Canceled: ...").
     *
     * <p>The data files do not link a reversal to the entry it cancels, and recurring entries such as a
     * monthly rent look identical. So each reversal is matched to one entry with the same account,
     * description and amount, the earliest first: with three identical rent payments and one reversal,
     * only the first payment counts as reversed and the other two can still be reversed.</p>
     */
    public boolean isReversed(Transaction transaction) {
        if (transaction.isReversal()) {
            return false;
        }
        String reversalDescription = Transaction.REVERSAL_PREFIX + transaction.description();
        BigDecimal reversedAmount = transaction.amount().negate();
        long reversals = transactions.stream()
                .filter(t -> t.accountNumber().equals(transaction.accountNumber())
                        && t.description().equals(reversalDescription)
                        && t.amount().compareTo(reversedAmount) == 0)
                .count();
        if (reversals == 0) {
            return false;
        }
        // A stable sort, so identical entries on the same day keep the order they were added in.
        List<Transaction> twins = transactions.stream()
                .filter(t -> t.accountNumber().equals(transaction.accountNumber())
                        && t.description().equals(transaction.description())
                        && t.amount().compareTo(transaction.amount()) == 0)
                .sorted(Comparator.comparing(Transaction::date))
                .toList();
        for (int i = 0; i < twins.size() && i < reversals; i++) {
            if (twins.get(i).id().equals(transaction.id())) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ loading

    /** Replaces the in-memory data with what is in the store. */
    public void load() throws IOException {
        List<Account> loadedAccounts = store.loadAccounts();
        List<Transaction> loadedTransactions = store.loadTransactions();
        accounts.setAll(loadedAccounts);
        transactions.setAll(loadedTransactions);
        if (scope.get() != null && !accounts.contains(scope.get())) {
            scope.set(null);
        }
    }

    // ------------------------------------------------------------------ commands

    /**
     * @throws IllegalArgumentException if the number is blank or already used
     */
    public Account addAccount(String number, String owner) {
        Account account = new Account(number, owner);
        if (findAccount(account.number()).isPresent()) {
            throw new IllegalArgumentException("An account with number " + account.number() + " already exists.");
        }
        accounts.add(account);
        saveAccounts();
        return account;
    }

    /** Removes the account together with all of its transactions. */
    public void removeAccount(Account account) {
        if (account.equals(scope.get())) {
            scope.set(null);
        }
        boolean hadTransactions = transactions.removeIf(t -> t.accountNumber().equals(account.number()));
        if (accounts.remove(account)) {
            saveAccounts();
        }
        if (hadTransactions) {
            saveTransactions();
        }
    }

    /**
     * @throws IllegalArgumentException if the transaction's account does not exist
     */
    public void add(Transaction transaction) {
        requireAccount(transaction.accountNumber());
        transactions.add(transaction);
        saveTransactions();
    }

    /** Replaces the transaction with the same id. */
    public void update(Transaction transaction) {
        requireAccount(transaction.accountNumber());
        int index = indexOf(transaction.id());
        if (index < 0) {
            throw new NoSuchElementException("That transaction no longer exists.");
        }
        transactions.set(index, transaction);
        saveTransactions();
    }

    /**
     * Deletes a transaction.
     *
     * @return its former position, to pass to {@link #restore} for undo; {@code -1} if it was not found
     */
    public int delete(Transaction transaction) {
        int index = indexOf(transaction.id());
        if (index >= 0) {
            transactions.remove(index);
            saveTransactions();
        }
        return index;
    }

    /** Puts a deleted transaction back at its former position (undo). */
    public void restore(int index, Transaction transaction) {
        if (indexOf(transaction.id()) >= 0 || findAccount(transaction.accountNumber()).isEmpty()) {
            return;
        }
        transactions.add(Math.max(0, Math.min(index, transactions.size())), transaction);
        saveTransactions();
    }

    /**
     * Adds the entry that cancels a transaction, dated {@code on}.
     *
     * @throws IllegalStateException if it is itself a reversal or was already reversed
     */
    public Transaction reverse(Transaction transaction, LocalDate on) {
        if (transaction.isReversal()) {
            throw new IllegalStateException("A reversal entry can't be reversed again.");
        }
        if (isReversed(transaction)) {
            throw new IllegalStateException("This transaction was already reversed.");
        }
        Transaction reversal = transaction.reversal(on);
        add(reversal);
        return reversal;
    }

    // ------------------------------------------------------------------ persistence

    /** Called on the UI executor when a background save fails. */
    public void setOnSaveError(Consumer<Throwable> handler) {
        this.onSaveError = Objects.requireNonNull(handler);
    }

    /** Blocks until all pending saves have been written. */
    public void flush() {
        try {
            io.submit(() -> { }).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            LOG.log(Level.WARNING, "Waiting for pending saves failed", e);
        }
    }

    /** Writes pending saves and stops the background thread. */
    public void shutdown() {
        io.shutdown();
        try {
            if (!io.awaitTermination(10, TimeUnit.SECONDS)) {
                LOG.warning("Pending saves did not finish in time");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void saveAccounts() {
        List<Account> snapshot = List.copyOf(accounts);
        submit(() -> store.saveAccounts(snapshot));
    }

    private void saveTransactions() {
        List<Transaction> snapshot = List.copyOf(transactions);
        submit(() -> store.saveTransactions(snapshot));
    }

    private void submit(IoTask task) {
        io.execute(() -> {
            try {
                task.run();
            } catch (IOException | RuntimeException e) {
                LOG.log(Level.SEVERE, "Could not save data", e);
                uiExecutor.execute(() -> onSaveError.accept(e));
            }
        });
    }

    private int indexOf(UUID id) {
        for (int i = 0; i < transactions.size(); i++) {
            if (transactions.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private void requireAccount(String number) {
        if (findAccount(number).isEmpty()) {
            throw new IllegalArgumentException("Account " + number + " does not exist.");
        }
    }

    @FunctionalInterface
    private interface IoTask {
        void run() throws IOException;
    }
}
