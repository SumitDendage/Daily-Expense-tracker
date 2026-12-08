package io.github.sumitdendage.expensetracker.ui.views;

import io.github.sumitdendage.expensetracker.model.Transaction;
import io.github.sumitdendage.expensetracker.model.TransactionType;
import io.github.sumitdendage.expensetracker.service.Analytics;
import io.github.sumitdendage.expensetracker.service.Analytics.BalancePoint;
import io.github.sumitdendage.expensetracker.service.Analytics.CategoryTotal;
import io.github.sumitdendage.expensetracker.service.Analytics.Summary;
import io.github.sumitdendage.expensetracker.ui.AppContext;
import io.github.sumitdendage.expensetracker.ui.MoneyFormat;
import io.github.sumitdendage.expensetracker.ui.Page;
import io.github.sumitdendage.expensetracker.ui.components.Card;
import io.github.sumitdendage.expensetracker.ui.components.DonutChart;
import io.github.sumitdendage.expensetracker.ui.components.EmptyState;
import io.github.sumitdendage.expensetracker.ui.components.Icon;
import io.github.sumitdendage.expensetracker.ui.components.StatCard;
import io.github.sumitdendage.expensetracker.ui.components.StatCard.Mood;
import io.github.sumitdendage.expensetracker.ui.components.TransactionTile;
import javafx.scene.Node;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;

/** Overview: balance, this month's income and spending, trends, recent activity and where money goes. */
public final class DashboardView extends PageView {

    private static final int TREND_MONTHS = 6;
    private static final int FLOW_MONTHS = 6;
    private static final int RECENT_COUNT = 6;
    private static final DateTimeFormatter AXIS_DATE = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private final HeroCard hero = new HeroCard();
    private final StatCard income = new StatCard("Income this month", Icon.TRENDING_UP, "success");
    private final StatCard expenses = new StatCard("Spent this month", Icon.TRENDING_DOWN, "danger");
    private final StatCard savings = new StatCard("Savings rate", Icon.SHOW_CHART, "primary");

    private final NumberAxis trendX = new NumberAxis();
    private final NumberAxis trendY = new NumberAxis();
    private final AreaChart<Number, Number> trend = new AreaChart<>(trendX, trendY);
    private final DonutChart spending = new DonutChart(156);
    private final VBox recent = new VBox(2);
    private final FlowChart flow;

    private final ScrollPane scroll;
    private final EmptyState noAccounts;

    public DashboardView(AppContext ctx) {
        super(ctx, Page.DASHBOARD);
        flow = new FlowChart(ctx::money);
        configureTrend();

        Button viewAll = new Button("View all");
        viewAll.getStyleClass().add("ghost");
        viewAll.setOnAction(e -> ctx.navigator().go(Page.TRANSACTIONS));

        VBox content = new VBox(GAP,
                row(new double[]{31, 23, 23, 23}, hero, income, expenses, savings),
                row(new double[]{55, 45},
                        new Card("Balance trend", "Last " + TREND_MONTHS + " months", null, trend),
                        new Card("Spending breakdown", "Last 30 days, by category", null, spending)),
                row(new double[]{50, 50},
                        new Card("Recent transactions", "Latest activity", viewAll, recent),
                        new Card("Cash flow", "Income vs. expenses per month", null, flow)));
        content.setPadding(PAGE_PADDING);
        scroll = scrollable(content);

        noAccounts = new EmptyState(Icon.WALLET, "Welcome! Let's add your first account",
                "Accounts hold your transactions. Add a bank account or a cash wallet to start tracking income and expenses.",
                "Add account", () -> ctx.actions().newAccount());
        getChildren().setAll(scroll);
    }

    @Override
    public String subtitle() {
        int hour = LocalTime.now().getHour();
        String greeting = hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
        return greeting + " — here's where your money stands.";
    }

    private void configureTrend() {
        trend.getStyleClass().add("trend-chart");
        trend.setCreateSymbols(false);
        trend.setLegendVisible(false);
        trend.setAnimated(false);
        trend.setVerticalGridLinesVisible(false);
        trend.setHorizontalZeroLineVisible(false);
        trend.setVerticalZeroLineVisible(false);
        trend.setMinHeight(220);
        trend.setPrefHeight(250);
        trendX.setAutoRanging(false);
        trendX.setMinorTickVisible(false);
        trendX.setAnimated(false);
        // The first date would collide with the lowest amount label in the corner, so it is left out.
        trendX.setTickLabelFormatter(axisFormat(n -> n.doubleValue() <= trendX.getLowerBound()
                ? "" : AXIS_DATE.format(LocalDate.ofEpochDay(n.longValue()))));
        trendY.setForceZeroInRange(false);
        trendY.setMinorTickVisible(false);
        trendY.setAnimated(false);
        trendY.setTickLabelFormatter(axisFormat(n -> ctx.money().compact(n.doubleValue())));
    }

    @Override
    public void refresh() {
        if (ctx.ledger().accounts().isEmpty()) {
            getChildren().setAll(noAccounts);
            return;
        }
        if (getChildren().get(0) != scroll) {
            getChildren().setAll(scroll);
        }

        MoneyFormat money = ctx.money();
        LocalDate today = ctx.today();
        YearMonth month = YearMonth.from(today);
        List<Transaction> txs = List.copyOf(ctx.ledger().scopedTransactions());

        Summary total = Analytics.summarize(txs);
        Summary now = Analytics.summarize(txs, d -> YearMonth.from(d).equals(month));
        Summary before = Analytics.summarize(txs, d -> YearMonth.from(d).equals(month.minusMonths(1)));

        hero.update(total.net(), scopeDescription(), now.income(), now.expenses(), money);
        showMoney(income, now.income(), money);
        income.setFoot(changeText(now.income(), before.income()), arrow(now.income(), before.income()),
                mood(now.income(), before.income(), true));
        showMoney(expenses, now.expenses(), money);
        expenses.setFoot(changeText(now.expenses(), before.expenses()), arrow(now.expenses(), before.expenses()),
                mood(now.expenses(), before.expenses(), false));
        showSavings(now, money);

        showTrend(txs, today);
        showSpending(txs, today, money);
        showRecent(txs, money);
        flow.show(Analytics.monthlyFlow(txs, month.minusMonths(FLOW_MONTHS - 1), month), money);
    }

    private static void showMoney(StatCard card, BigDecimal value, MoneyFormat money) {
        card.animate(value.doubleValue(), money::format, money.format(value));
    }

    private void showSavings(Summary now, MoneyFormat money) {
        OptionalDouble rate = now.savingsRate();
        if (rate.isEmpty()) {
            savings.setValueText("—");
            savings.setFoot("No income recorded yet this month", null, Mood.NEUTRAL);
            return;
        }
        double value = rate.getAsDouble() * 100;
        savings.animate(value, v -> Math.round(v) + "%", Math.round(value) + "%");
        BigDecimal net = now.net();
        if (net.signum() >= 0) {
            savings.setFoot("Kept " + money.format(net) + " of this month's income", null, Mood.GOOD);
        } else {
            savings.setFoot("Overspent by " + money.format(net.negate()) + " this month", null, Mood.BAD);
        }
    }

    private void showTrend(List<Transaction> txs, LocalDate today) {
        LocalDate from = today.minusMonths(TREND_MONTHS);
        XYChart.Series<Number, Number> series = new XYChart.Series<>();
        for (BalancePoint point : Analytics.balanceTrend(txs, from, today)) {
            series.getData().add(new XYChart.Data<>(point.date().toEpochDay(), point.balance().doubleValue()));
        }
        trend.getData().setAll(List.of(series));
        trendX.setLowerBound(from.toEpochDay());
        trendX.setUpperBound(today.toEpochDay());
        trendX.setTickUnit(Math.max(1, (today.toEpochDay() - from.toEpochDay()) / 6.0));
    }

    private void showSpending(List<Transaction> txs, LocalDate today, MoneyFormat money) {
        LocalDate from = today.minusDays(29);
        List<Transaction> window = txs.stream()
                .filter(t -> !t.date().isBefore(from) && !t.date().isAfter(today))
                .toList();
        List<CategoryTotal> totals = Analytics.byCategory(window, TransactionType.EXPENSE);
        BigDecimal sum = totals.stream().map(CategoryTotal::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        spending.setData(slices(totals, money, 6), money.rounded(sum), "spent",
                "No spending in the last 30 days.");
    }

    /** Donut slices for the largest categories; the rest are grouped as "Everything else". */
    static List<DonutChart.Slice> slices(List<CategoryTotal> totals, MoneyFormat money, int max) {
        List<DonutChart.Slice> slices = new ArrayList<>();
        BigDecimal rest = BigDecimal.ZERO;
        double restShare = 0;
        for (int i = 0; i < totals.size(); i++) {
            CategoryTotal total = totals.get(i);
            if (i < max - 1 || totals.size() == max) {
                slices.add(new DonutChart.Slice(total.category().label(), total.amount().doubleValue(),
                        total.category().color(), money.format(total.amount()), percent(total.share())));
            } else {
                rest = rest.add(total.amount());
                restShare += total.share();
            }
        }
        if (rest.signum() > 0) {
            slices.add(new DonutChart.Slice("Others", rest.doubleValue(), "#94A3B8",
                    money.format(rest), percent(restShare)));
        }
        return slices;
    }

    private void showRecent(List<Transaction> txs, MoneyFormat money) {
        // Newest date first; among the same date, the most recently added first.
        List<Transaction> ordered = new ArrayList<>(txs);
        Collections.reverse(ordered);
        ordered.sort(Comparator.comparing(Transaction::date).reversed());

        List<Node> rows = new ArrayList<>();
        ordered.stream().limit(RECENT_COUNT).forEach(t -> {
            TransactionTile tile = new TransactionTile(t, money);
            tile.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2) {
                    ctx.actions().edit(t);
                }
            });
            rows.add(tile);
        });
        if (rows.isEmpty()) {
            Label none = new Label("No transactions yet. Press “New transaction” to add one.");
            none.getStyleClass().add("muted");
            rows.add(none);
        }
        recent.getChildren().setAll(rows);
    }

    private static String changeText(BigDecimal now, BigDecimal before) {
        OptionalDouble change = Analytics.change(now, before);
        if (change.isEmpty()) {
            return "Nothing recorded last month";
        }
        return percent(Math.abs(change.getAsDouble())) + " vs last month";
    }

    private static Icon arrow(BigDecimal now, BigDecimal before) {
        if (before.signum() == 0 || now.compareTo(before) == 0) {
            return null;
        }
        return now.compareTo(before) > 0 ? Icon.ARROW_UP : Icon.ARROW_DOWN;
    }

    private static Mood mood(BigDecimal now, BigDecimal before, boolean higherIsBetter) {
        if (before.signum() == 0 || now.compareTo(before) == 0) {
            return Mood.NEUTRAL;
        }
        return (now.compareTo(before) > 0) == higherIsBetter ? Mood.GOOD : Mood.BAD;
    }
}
