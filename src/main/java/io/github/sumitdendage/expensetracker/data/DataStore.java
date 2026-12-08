package io.github.sumitdendage.expensetracker.data;

import io.github.sumitdendage.expensetracker.model.Account;
import io.github.sumitdendage.expensetracker.model.Transaction;

import java.io.IOException;
import java.util.List;

/** Where accounts and transactions are kept. Implementations are called from a background thread. */
public interface DataStore {

    List<Account> loadAccounts() throws IOException;

    List<Transaction> loadTransactions() throws IOException;

    void saveAccounts(List<Account> accounts) throws IOException;

    void saveTransactions(List<Transaction> transactions) throws IOException;

    /** A human-readable description of the storage location, shown in Settings. */
    String location();
}
