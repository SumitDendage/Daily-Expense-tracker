package io.github.sumitdendage.expensetracker.service;

import io.github.sumitdendage.expensetracker.model.Category;
import io.github.sumitdendage.expensetracker.model.Transaction;
import io.github.sumitdendage.expensetracker.model.TransactionType;
import io.github.sumitdendage.expensetracker.service.Analytics.BalancePoint;
import io.github.sumitdendage.expensetracker.service.Analytics.CategoryTotal;
import io.github.sumitdendage.expensetracker.service.Analytics.MonthlyFlow;
import io.github.sumitdendage.expensetracker.service.Analytics.Summary;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalyticsTest {

    private static Transaction tx(String date, String description, Category category, String amount) {
        return Transaction.create("ES1", LocalDate.parse(date), description, category, new BigDecimal(amount));
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), () -> "expected " + expected + " but was " + actual);
    }

    private final Transaction salary = tx("2026-03-01", "Salary", Category.SALARY, "3000");
    private final Transaction gig = tx("2026-03-02", "Freelance gig", Category.FREELANCE, "500");
    private final Transaction gigReversal = gig.reversal(LocalDate.parse("2026-03-03"));
    private final Transaction rent = tx("2026-03-04", "Rent", Category.HOUSING, "-1000");
    private final Transaction food = tx("2026-03-05", "Groceries", Category.FOOD, "-250");
    private final Transaction foodRefund = tx("2026-03-06", "Refund: groceries", Category.FOOD, "50");
    private final List<Transaction> march = List.of(salary, gig, gigReversal, rent, food, foodRefund);

    @Test
    void countsByCategoryTypeNotBySign() {
        Summary summary = Analytics.summarize(march);

        // The reversed gig lowers income instead of counting as spending; the refund lowers spending.
        assertAmount("3000", summary.income());
        assertAmount("1200", summary.expenses());
        assertAmount("1800", summary.net());
        assertEquals(6, summary.count());
        assertAmount(summary.net().toPlainString(), Analytics.balance(march));
        assertEquals(0.6, summary.savingsRate().orElseThrow(), 1e-9);
    }

    @Test
    void savingsRateNeedsIncome() {
        assertTrue(Analytics.summarize(List.of(rent)).savingsRate().isEmpty());
        assertTrue(Summary.EMPTY.savingsRate().isEmpty());
    }

    @Test
    void summarizesOnlyTheChosenDates() {
        Summary firstHalf = Analytics.summarize(march, d -> d.getDayOfMonth() <= 3);
        assertAmount("3000", firstHalf.income());
        assertAmount("0", firstHalf.expenses());
        assertEquals(3, firstHalf.count());
    }

    @Test
    void groupsSpendingByCategoryLargestFirst() {
        List<CategoryTotal> totals = Analytics.byCategory(march, TransactionType.EXPENSE);

        assertEquals(List.of(Category.HOUSING, Category.FOOD), totals.stream().map(CategoryTotal::category).toList());
        assertAmount("1000", totals.get(0).amount());
        assertAmount("200", totals.get(1).amount());
        assertEquals(1000 / 1200.0, totals.get(0).share(), 1e-9);
        assertEquals(1.0, totals.stream().mapToDouble(CategoryTotal::share).sum(), 1e-9);
        assertEquals(2, totals.get(1).count());
    }

    @Test
    void leavesOutCategoriesThatCancelOut() {
        List<CategoryTotal> income = Analytics.byCategory(march, TransactionType.INCOME);
        assertEquals(List.of(Category.SALARY), income.stream().map(CategoryTotal::category).toList());
        assertEquals(List.of(), Analytics.byCategory(List.of(gig, gigReversal), TransactionType.INCOME));
    }

    @Test
    void monthlyFlowIncludesEmptyMonths() {
        Transaction may = tx("2026-05-10", "Salary", Category.SALARY, "3100");
        Transaction outside = tx("2026-07-01", "Holiday", Category.TRAVEL, "-800");

        List<MonthlyFlow> flow = Analytics.monthlyFlow(List.of(salary, rent, may, outside),
                YearMonth.of(2026, 3), YearMonth.of(2026, 6));

        assertEquals(List.of(YearMonth.of(2026, 3), YearMonth.of(2026, 4), YearMonth.of(2026, 5), YearMonth.of(2026, 6)),
                flow.stream().map(MonthlyFlow::month).toList());
        assertAmount("3000", flow.get(0).income());
        assertAmount("1000", flow.get(0).expenses());
        assertAmount("2000", flow.get(0).net());
        assertAmount("0", flow.get(1).income());
        assertAmount("0", flow.get(1).expenses());
        assertAmount("3100", flow.get(2).income());
        assertAmount("0", flow.get(3).expenses());
    }

    @Test
    void balanceTrendStartsFromTheEarlierBalance() {
        Transaction before = tx("2026-02-20", "Opening", Category.OTHER_INCOME, "100");
        Transaction sameDay = tx("2026-03-01", "Coffee", Category.FOOD, "-5");
        Transaction after = tx("2026-04-01", "Later", Category.FOOD, "-999");

        List<BalancePoint> trend = Analytics.balanceTrend(List.of(before, salary, sameDay, rent, after),
                LocalDate.parse("2026-03-01"), LocalDate.parse("2026-03-31"));

        assertEquals(List.of(LocalDate.parse("2026-03-01"), LocalDate.parse("2026-03-01"),
                        LocalDate.parse("2026-03-04"), LocalDate.parse("2026-03-31")),
                trend.stream().map(BalancePoint::date).toList());
        assertAmount("100", trend.get(0).balance());
        assertAmount("3095", trend.get(1).balance());
        assertAmount("2095", trend.get(2).balance());
        assertAmount("2095", trend.get(3).balance());
    }

    @Test
    void balanceTrendWithoutTransactionsIsFlat() {
        List<BalancePoint> trend = Analytics.balanceTrend(List.of(), LocalDate.parse("2026-03-01"),
                LocalDate.parse("2026-03-31"));
        assertEquals(2, trend.size());
        assertAmount("0", trend.get(1).balance());
    }

    @Test
    void averageDailySpendCountsBothEnds() {
        Summary summary = new Summary(BigDecimal.ZERO, new BigDecimal("310"), 3);
        assertAmount("10", Analytics.averageDailySpend(summary, LocalDate.parse("2026-03-01"),
                LocalDate.parse("2026-03-31")));
        assertAmount("310", Analytics.averageDailySpend(summary, LocalDate.parse("2026-03-01"),
                LocalDate.parse("2026-03-01")));
    }

    @Test
    void relativeChange() {
        assertEquals(0.2, Analytics.change(new BigDecimal("120"), new BigDecimal("100")).orElseThrow(), 1e-9);
        assertEquals(-0.5, Analytics.change(new BigDecimal("50"), new BigDecimal("100")).orElseThrow(), 1e-9);
        assertEquals(1.5, Analytics.change(new BigDecimal("50"), new BigDecimal("-100")).orElseThrow(), 1e-9);
        assertTrue(Analytics.change(new BigDecimal("50"), BigDecimal.ZERO).isEmpty());
    }

    @Test
    void periodsCoverTheExpectedDates() {
        LocalDate today = LocalDate.parse("2026-12-08");
        assertEquals(LocalDate.parse("2026-12-01"), Period.THIS_MONTH.start(today));
        assertEquals(LocalDate.parse("2026-07-01"), Period.LAST_6_MONTHS.start(today));
        assertEquals(LocalDate.parse("2026-01-01"), Period.THIS_YEAR.start(today));
        assertTrue(Period.LAST_3_MONTHS.contains(LocalDate.parse("2026-10-01"), today));
        assertFalse(Period.LAST_3_MONTHS.contains(LocalDate.parse("2026-09-30"), today));
        assertTrue(Period.ALL_TIME.contains(LocalDate.parse("1999-01-01"), today));
    }
}
