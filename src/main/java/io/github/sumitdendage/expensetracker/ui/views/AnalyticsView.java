package io.github.sumitdendage.expensetracker.ui.views;

import io.github.sumitdendage.expensetracker.model.Transaction;
import io.github.sumitdendage.expensetracker.model.TransactionType;
import io.github.sumitdendage.expensetracker.service.Analytics;
import io.github.sumitdendage.expensetracker.service.Analytics.CategoryTotal;
import io.github.sumitdendage.expensetracker.service.Analytics.Summary;
import io.github.sumitdendage.expensetracker.service.Period;
import io.github.sumitdendage.expensetracker.ui.AppContext;
import io.github.sumitdendage.expensetracker.ui.MoneyFormat;
import io.github.sumitdendage.expensetracker.ui.Page;
import io.github.sumitdendage.expensetracker.ui.components.Card;
import io.github.sumitdendage.expensetracker.ui.components.CategoryVisuals;
import io.github.sumitdendage.expensetracker.ui.components.DonutChart;
import io.github.sumitdendage.expensetracker.ui.components.Icon;
import io.github.sumitdendage.expensetracker.ui.components.SegmentedControl;
import io.github.sumitdendage.expensetracker.ui.components.StatCard;
import io.github.sumitdendage.expensetracker.ui.components.StatCard.Mood;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Income versus spending for a chosen period: totals, income and expense breakdowns (the two pie charts
 * of the original app, now as donuts with legends), monthly cash flow and the top spending categories.
 */
public final class AnalyticsView extends PageView {

    private static final DateTimeFormatter RANGE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final int MAX_MONTHS = 12;

    private final SegmentedControl<Period> period = new SegmentedControl<>(List.of(Period.values()), Period::label);
    private final Label range = new Label();
    private final StatCard income = new StatCard("Income", Icon.TRENDING_UP, "success");
    private final StatCard expenses = new StatCard("Expenses", Icon.TRENDING_DOWN, "danger");
    private final StatCard net = new StatCard("Net savings", Icon.WALLET, "primary");
    private final StatCard daily = new StatCard("Average daily spend", Icon.CALENDAR, "warning");
    private final DonutChart incomeDonut = new DonutChart(168);
    private final DonutChart expenseDonut = new DonutChart(168);
    private final FlowChart flow;
    private final VBox categories = new VBox(16);

    public AnalyticsView(AppContext ctx) {
        super(ctx, Page.ANALYTICS);
        flow = new FlowChart(ctx::money);
        period.setValue(Period.LAST_6_MONTHS);
        period.valueProperty().addListener((obs, old, value) -> refresh());

        range.getStyleClass().add("range-label");
        HBox toolbar = new HBox(14, period, Card.spacer(), range);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(GAP,
                toolbar,
                row(new double[]{25, 25, 25, 25}, income, expenses, net, daily),
                row(new double[]{50, 50},
                        new Card("Income sources", "Where your money came from", null, incomeDonut),
                        new Card("Spending by category", "Where your money went", null, expenseDonut)),
                row(new double[]{56, 44},
                        new Card("Monthly cash flow", "Income vs. expenses per month", null, flow),
                        new Card("Top spending categories", "Share of total spending", null, categories)));
        content.setPadding(PAGE_PADDING);
        getChildren().setAll(scrollable(content));
    }

    @Override
    public void refresh() {
        MoneyFormat money = ctx.money();
        LocalDate today = ctx.today();
        Period selected = period.getValue();
        List<Transaction> all = List.copyOf(ctx.ledger().scopedTransactions());
        List<Transaction> txs = all.stream().filter(t -> selected.contains(t.date(), today)).toList();

        LocalDate start = selected == Period.ALL_TIME
                ? all.stream().map(Transaction::date).min(Comparator.naturalOrder()).orElse(today)
                : selected.start(today);
        LocalDate end = today.isBefore(selected.end(today)) ? today : selected.end(today);
        range.setText(RANGE.format(start) + "  –  " + RANGE.format(end));

        Summary summary = Analytics.summarize(txs);
        income.animate(summary.income().doubleValue(), money::format, money.format(summary.income()));
        income.setFoot(summary.count() + (summary.count() == 1 ? " transaction" : " transactions") + " in total",
                null, Mood.NEUTRAL);
        expenses.animate(summary.expenses().doubleValue(), money::format, money.format(summary.expenses()));
        expenses.setFoot(summary.income().signum() > 0
                ? percent(summary.expenses().doubleValue() / summary.income().doubleValue()) + " of income spent"
                : "No income in this period", null, Mood.NEUTRAL);
        net.animate(summary.net().doubleValue(), money::format, money.format(summary.net()));
        net.setFoot(summary.savingsRate().isPresent()
                        ? percent(summary.savingsRate().getAsDouble()) + " savings rate"
                        : "Add income to see your savings rate",
                null, summary.net().signum() >= 0 ? Mood.GOOD : Mood.BAD);
        BigDecimal perDay = Analytics.averageDailySpend(summary, start, end);
        daily.animate(perDay.doubleValue(), money::format, money.format(perDay));
        long days = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
        daily.setFoot("Over " + days + (days == 1 ? " day" : " days"), null, Mood.NEUTRAL);

        List<CategoryTotal> incomeTotals = Analytics.byCategory(txs, TransactionType.INCOME);
        List<CategoryTotal> expenseTotals = Analytics.byCategory(txs, TransactionType.EXPENSE);
        incomeDonut.setData(DashboardView.slices(incomeTotals, money, 6), money.rounded(summary.income()), "earned",
                "No income in this period.");
        expenseDonut.setData(DashboardView.slices(expenseTotals, money, 6), money.rounded(summary.expenses()), "spent",
                "No spending in this period.");

        YearMonth last = YearMonth.from(end);
        YearMonth first = YearMonth.from(start);
        if (first.plusMonths(MAX_MONTHS - 1).isBefore(last)) {
            first = last.minusMonths(MAX_MONTHS - 1);
        }
        flow.show(Analytics.monthlyFlow(txs, first, last), money);

        showCategories(expenseTotals, money);
    }

    private void showCategories(List<CategoryTotal> totals, MoneyFormat money) {
        if (totals.isEmpty()) {
            Label none = new Label("No spending in this period.");
            none.getStyleClass().add("muted");
            categories.getChildren().setAll(none);
            return;
        }
        categories.getChildren().setAll(totals.stream().limit(6).map(t -> categoryRow(t, money)).toList());
    }

    private static Node categoryRow(CategoryTotal total, MoneyFormat money) {
        Label name = new Label(total.category().label());
        name.getStyleClass().add("tx-title");
        Label amount = new Label(money.format(total.amount()));
        amount.getStyleClass().add("legend-value");
        HBox top = new HBox(8, name, Card.spacer(), amount);
        top.setAlignment(Pos.CENTER_LEFT);

        ProgressBar bar = new ProgressBar(total.share());
        bar.getStyleClass().add("category-bar");
        bar.setStyle("-fx-accent: " + total.category().color() + ";");
        bar.setMaxWidth(Double.MAX_VALUE);

        Label meta = new Label(percent(total.share()) + " of spending  ·  "
                + total.count() + (total.count() == 1 ? " transaction" : " transactions"));
        meta.getStyleClass().add("tx-meta");

        VBox text = new VBox(6, top, bar, meta);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox row = new HBox(12, CategoryVisuals.badge(total.category(), 36), text);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
