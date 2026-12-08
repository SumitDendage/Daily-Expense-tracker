package io.github.sumitdendage.expensetracker.ui;

/** Moves between pages. Implemented by the main window. */
public interface Navigator {

    void go(Page page);

    /** Opens the Transactions page and puts the cursor in its search box. */
    void searchTransactions();
}
