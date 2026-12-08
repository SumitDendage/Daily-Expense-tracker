package io.github.sumitdendage.expensetracker.model;

import java.math.BigDecimal;

/** Whether money comes in or goes out. */
public enum TransactionType {
    INCOME("Income"),
    EXPENSE("Expense");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public TransactionType opposite() {
        return this == INCOME ? EXPENSE : INCOME;
    }

    /** Positive (and zero) amounts are income, negative amounts are expenses. */
    public static TransactionType ofAmount(BigDecimal amount) {
        return amount.signum() < 0 ? EXPENSE : INCOME;
    }

    @Override
    public String toString() {
        return label;
    }
}
