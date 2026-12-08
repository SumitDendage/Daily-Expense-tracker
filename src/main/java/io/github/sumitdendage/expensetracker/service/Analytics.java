package io.github.sumitdendage.expensetracker.service;

import io.github.sumitdendage.expensetracker.model.Category;
import io.github.sumitdendage.expensetracker.model.Transaction;
import io.github.sumitdendage.expensetracker.model.TransactionType;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * Pure calculations behind the dashboard and analytics pages.
 *
 * <p>Income and spending are counted by category type, not by sign: a reversal of a salary payment
 * lowers income rather than counting as spending, and a refunded purchase lowers spending. The
 * balance is always {@code income - expenses}, which equals the sum of all amounts.</p>
 */
public final class Analytics {

    private Analytics() {
    }

    /** Totals for a set of transactions. */
    public record Summary(BigDecimal income, BigDecimal expenses, int count) {

        public static final Summary EMPTY = new Summary(BigDecimal.ZERO, BigDecimal.ZERO, 0);

        public BigDecimal net() {
            return income.subtract(expenses);
        }

        /** Share of income that was not spent, e.g. 0.25 for 25 %; empty when there was no income. */
        public OptionalDouble savingsRate() {
            return income.signum() <= 0
                    ? OptionalDouble.empty()
                    : OptionalDouble.of(net().divide(income, MathContext.DECIMAL64).doubleValue());
        }
    }

    /** How much went to (or came from) one category, and its share of the total. */
    public record CategoryTotal(Category category, BigDecimal amount, double share, int count) {
    }

    /** Income and spending in one calendar month. */
    public record MonthlyFlow(YearMonth month, BigDecimal income, BigDecimal expenses) {

        public BigDecimal net() {
            return income.subtract(expenses);
        }
    }

    /** The running balance at the end of a day. */
    public record BalancePoint(LocalDate date, BigDecimal balance) {
    }

    public static BigDecimal balance(Collection<Transaction> transactions) {
        return transactions.stream().map(Transaction::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public static Summary summarize(Collection<Transaction> transactions) {
        return summarize(transactions, date -> true);
    }

    public static Summary summarize(Collection<Transaction> transactions, Predicate<LocalDate> when) {
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expenses = BigDecimal.ZERO;
        int count = 0;
        for (Transaction t : transactions) {
            if (!when.test(t.date())) {
                continue;
            }
            count++;
            if (t.type() == TransactionType.INCOME) {
                income = income.add(t.amount());
            } else {
                expenses = expenses.subtract(t.amount());
            }
        }
        return new Summary(income, expenses, count);
    }

    /**
     * Net totals per category of the given type, largest first. Categories whose reversals
     * and refunds cancel them out completely are left out.
     */
    public static List<CategoryTotal> byCategory(Collection<Transaction> transactions, TransactionType type) {
        Map<Category, BigDecimal> totals = new EnumMap<>(Category.class);
        Map<Category, Integer> counts = new EnumMap<>(Category.class);
        for (Transaction t : transactions) {
            if (t.type() != type) {
                continue;
            }
            BigDecimal value = type == TransactionType.INCOME ? t.amount() : t.amount().negate();
            totals.merge(t.category(), value, BigDecimal::add);
            counts.merge(t.category(), 1, Integer::sum);
        }
        totals.values().removeIf(value -> value.signum() <= 0);
        BigDecimal sum = totals.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return totals.entrySet().stream()
                .map(e -> new CategoryTotal(e.getKey(), e.getValue(),
                        e.getValue().divide(sum, MathContext.DECIMAL64).doubleValue(),
                        counts.get(e.getKey())))
                .sorted(Comparator.comparing(CategoryTotal::amount).reversed())
                .toList();
    }

    /** Income and spending for every month from {@code from} to {@code to}, including empty months. */
    public static List<MonthlyFlow> monthlyFlow(Collection<Transaction> transactions, YearMonth from, YearMonth to) {
        Map<YearMonth, BigDecimal[]> months = new LinkedHashMap<>();
        for (YearMonth month = from; !month.isAfter(to); month = month.plusMonths(1)) {
            months.put(month, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }
        for (Transaction t : transactions) {
            BigDecimal[] totals = months.get(YearMonth.from(t.date()));
            if (totals == null) {
                continue;
            }
            if (t.type() == TransactionType.INCOME) {
                totals[0] = totals[0].add(t.amount());
            } else {
                totals[1] = totals[1].subtract(t.amount());
            }
        }
        List<MonthlyFlow> result = new ArrayList<>(months.size());
        months.forEach((month, totals) -> result.add(new MonthlyFlow(month, totals[0], totals[1])));
        return result;
    }

    /**
     * The running balance from {@code from} to {@code to}: one point at the start (carrying the balance of
     * everything before it), one per day with transactions, and one at the end.
     */
    public static List<BalancePoint> balanceTrend(Collection<Transaction> transactions, LocalDate from, LocalDate to) {
        BigDecimal running = BigDecimal.ZERO;
        TreeMap<LocalDate, BigDecimal> perDay = new TreeMap<>();
        for (Transaction t : transactions) {
            if (t.date().isBefore(from)) {
                running = running.add(t.amount());
            } else if (!t.date().isAfter(to)) {
                perDay.merge(t.date(), t.amount(), BigDecimal::add);
            }
        }
        List<BalancePoint> points = new ArrayList<>(perDay.size() + 2);
        points.add(new BalancePoint(from, running));
        for (Map.Entry<LocalDate, BigDecimal> day : perDay.entrySet()) {
            running = running.add(day.getValue());
            points.add(new BalancePoint(day.getKey(), running));
        }
        if (!points.get(points.size() - 1).date().equals(to)) {
            points.add(new BalancePoint(to, running));
        }
        return points;
    }

    /** Average spending per calendar day between two dates, both inclusive. */
    public static BigDecimal averageDailySpend(Summary summary, LocalDate from, LocalDate to) {
        long days = Math.max(1, ChronoUnit.DAYS.between(from, to) + 1);
        return summary.expenses().divide(BigDecimal.valueOf(days), MathContext.DECIMAL64);
    }

    /** Relative change from {@code previous} to {@code current}, e.g. 0.12 for +12 %; empty if previous is zero. */
    public static OptionalDouble change(BigDecimal current, BigDecimal previous) {
        if (previous.signum() == 0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(current.subtract(previous).divide(previous.abs(), MathContext.DECIMAL64).doubleValue());
    }
}
