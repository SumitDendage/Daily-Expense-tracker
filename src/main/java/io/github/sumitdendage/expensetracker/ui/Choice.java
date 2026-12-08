package io.github.sumitdendage.expensetracker.ui;

/**
 * An entry in a filter combo box: either a concrete value or "all" ({@code value == null}).
 * Avoids putting {@code null} items into JavaFX controls.
 */
public record Choice<T>(T value, String label) {

    public static <T> Choice<T> all(String label) {
        return new Choice<>(null, label);
    }

    public boolean isAll() {
        return value == null;
    }

    @Override
    public String toString() {
        return label;
    }
}
