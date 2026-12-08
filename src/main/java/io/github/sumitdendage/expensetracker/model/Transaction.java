package io.github.sumitdendage.expensetracker.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * One dated movement of money on an account. Positive amounts are money in, negative amounts money out.
 *
 * @param id            in-memory identity, so identical-looking entries can still be told apart
 * @param accountNumber number of the {@link Account} the transaction belongs to
 * @param date          booking date
 * @param description   free text shown in lists
 * @param category      spending or income category
 * @param amount        signed amount, rounded to two decimals
 */
public record Transaction(UUID id, String accountNumber, LocalDate date, String description,
                          Category category, BigDecimal amount) {

    /** Description prefix of the entry that reverses (cancels) another one. Kept from the original app. */
    public static final String REVERSAL_PREFIX = "Canceled: ";

    public Transaction {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(amount, "amount");
        accountNumber = Account.normalizeNumber(accountNumber);
        description = Text.clean(description, "Description");
        amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    /** Creates a transaction with a new random id. */
    public static Transaction create(String accountNumber, LocalDate date, String description,
                                     Category category, BigDecimal amount) {
        return new Transaction(UUID.randomUUID(), accountNumber, date, description, category, amount);
    }

    /** The type of the category, which decides whether this counts as income or spending. */
    public TransactionType type() {
        return category.type();
    }

    public boolean isCredit() {
        return amount.signum() >= 0;
    }

    /** True for an entry that cancels an earlier one (its description starts with "Canceled: "). */
    public boolean isReversal() {
        return description.startsWith(REVERSAL_PREFIX);
    }

    /** The balancing entry that cancels this transaction: same account and category, opposite amount. */
    public Transaction reversal(LocalDate on) {
        return create(accountNumber, on, REVERSAL_PREFIX + description, category, amount.negate());
    }

    /** Case-insensitive match against description, category and amount; {@code query} must be lower case. */
    public boolean matches(String query) {
        return query.isEmpty()
                || description.toLowerCase(Locale.ROOT).contains(query)
                || category.label().toLowerCase(Locale.ROOT).contains(query)
                || amount.abs().toPlainString().contains(query);
    }
}
