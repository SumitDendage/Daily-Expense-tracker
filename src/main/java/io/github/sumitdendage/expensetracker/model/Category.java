package io.github.sumitdendage.expensetracker.model;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Spending and income categories. Each category knows its type, a display colour and a few
 * keywords used to suggest a category from a transaction's description.
 */
public enum Category {
    // Income
    SALARY("Salary", TransactionType.INCOME, "#10B981",
            "salary", "payroll", "wage", "paycheck", "stipend"),
    FREELANCE("Freelance", TransactionType.INCOME, "#06B6D4",
            "freelance", "client", "invoice", "consulting", "side project"),
    INVESTMENTS("Investments", TransactionType.INCOME, "#6366F1",
            "dividend", "interest", "investment", "stock", "share", "mutual fund", "crypto"),
    GIFTS_REFUNDS("Gifts & refunds", TransactionType.INCOME, "#F59E0B",
            "gift", "refund", "cashback", "bonus", "reimbursement"),
    OTHER_INCOME("Other income", TransactionType.INCOME, "#84CC16"),

    // Expenses
    FOOD("Food & dining", TransactionType.EXPENSE, "#F97316",
            "food", "restaurant", "dinner", "lunch", "breakfast", "cafe", "coffee", "pizza", "burger",
            "grocery", "groceries", "supermarket", "snack", "swiggy", "zomato"),
    TRANSPORT("Transport", TransactionType.EXPENSE, "#3B82F6",
            "uber", "taxi", "cab", "fuel", "petrol", "diesel", "gasoline", "bus", "train", "metro",
            "parking", "toll"),
    HOUSING("Housing & rent", TransactionType.EXPENSE, "#8B5CF6",
            "rent", "mortgage", "landlord", "maintenance", "furniture"),
    BILLS("Bills & utilities", TransactionType.EXPENSE, "#EAB308",
            "electricity", "electric", "water bill", "gas bill", "internet", "wifi", "phone", "mobile",
            "recharge", "bill", "utility", "utilities", "insurance"),
    SHOPPING("Shopping", TransactionType.EXPENSE, "#EC4899",
            "amazon", "flipkart", "shopping", "clothes", "clothing", "shoe", "store", "mall", "gadget"),
    HEALTH("Health & fitness", TransactionType.EXPENSE, "#EF4444",
            "pharmacy", "doctor", "hospital", "clinic", "gym", "medicine", "medical", "dentist"),
    ENTERTAINMENT("Entertainment", TransactionType.EXPENSE, "#A855F7",
            "netflix", "spotify", "prime video", "movie", "cinema", "concert", "game", "streaming"),
    EDUCATION("Education", TransactionType.EXPENSE, "#0EA5E9",
            "course", "book", "tuition", "school", "college", "university", "udemy", "exam", "fee"),
    TRAVEL("Travel", TransactionType.EXPENSE, "#F43F5E",
            "flight", "hotel", "airbnb", "trip", "holiday", "vacation"),
    OTHER_EXPENSE("Other expense", TransactionType.EXPENSE, "#64748B");

    private final String label;
    private final TransactionType type;
    private final String color;
    private final Pattern keywords;

    Category(String label, TransactionType type, String color, String... keywords) {
        this.label = label;
        this.type = type;
        this.color = color;
        this.keywords = keywords.length == 0 ? null : Pattern.compile(
                Arrays.stream(keywords).map(Pattern::quote)
                        .collect(Collectors.joining("|", "\\b(?:", ")(?:s|es)?\\b")),
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    public String label() {
        return label;
    }

    public TransactionType type() {
        return type;
    }

    /** Hex colour, e.g. {@code #F97316}. */
    public String color() {
        return color;
    }

    /** All categories of the given type, in display order. */
    public static List<Category> forType(TransactionType type) {
        return Arrays.stream(values()).filter(c -> c.type == type).toList();
    }

    /** The catch-all category for a type. */
    public static Category other(TransactionType type) {
        return type == TransactionType.INCOME ? OTHER_INCOME : OTHER_EXPENSE;
    }

    /**
     * Suggests a category of the given type from a description, matching whole words
     * (so "business" is not mistaken for "bus").
     */
    public static Category guess(String description, TransactionType type) {
        String text = description == null ? "" : description;
        if (text.startsWith(Transaction.REVERSAL_PREFIX)) {
            text = text.substring(Transaction.REVERSAL_PREFIX.length());
        }
        for (Category category : values()) {
            if (category.type == type && category.keywords != null && category.keywords.matcher(text).find()) {
                return category;
            }
        }
        return other(type);
    }

    /** Parses a stored category by constant name or label, ignoring case. */
    public static Optional<Category> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String value = raw.strip();
        return Arrays.stream(values())
                .filter(c -> c.name().equals(value.toUpperCase(Locale.ROOT)) || c.label.equalsIgnoreCase(value))
                .findFirst();
    }

    @Override
    public String toString() {
        return label;
    }
}
