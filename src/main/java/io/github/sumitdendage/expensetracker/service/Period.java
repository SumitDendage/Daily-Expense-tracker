package io.github.sumitdendage.expensetracker.service;

import java.time.LocalDate;
import java.time.YearMonth;

/** Reporting periods offered on the Analytics page, relative to today. */
public enum Period {
    THIS_MONTH("This month"),
    LAST_3_MONTHS("3 months"),
    LAST_6_MONTHS("6 months"),
    THIS_YEAR("This year"),
    ALL_TIME("All time");

    private final String label;

    Period(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** First day of the period; {@link LocalDate#MIN} for all time. */
    public LocalDate start(LocalDate today) {
        LocalDate firstOfMonth = today.withDayOfMonth(1);
        return switch (this) {
            case THIS_MONTH -> firstOfMonth;
            case LAST_3_MONTHS -> firstOfMonth.minusMonths(2);
            case LAST_6_MONTHS -> firstOfMonth.minusMonths(5);
            case THIS_YEAR -> today.withDayOfYear(1);
            case ALL_TIME -> LocalDate.MIN;
        };
    }

    /** Last day of the period; {@link LocalDate#MAX} for all time. */
    public LocalDate end(LocalDate today) {
        return switch (this) {
            case THIS_MONTH, LAST_3_MONTHS, LAST_6_MONTHS -> YearMonth.from(today).atEndOfMonth();
            case THIS_YEAR -> today.withDayOfYear(today.lengthOfYear());
            case ALL_TIME -> LocalDate.MAX;
        };
    }

    public boolean contains(LocalDate date, LocalDate today) {
        return !date.isBefore(start(today)) && !date.isAfter(end(today));
    }

    @Override
    public String toString() {
        return label;
    }
}
