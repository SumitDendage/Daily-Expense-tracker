package io.github.sumitdendage.expensetracker.ui.views;

import io.github.sumitdendage.expensetracker.service.Analytics.MonthlyFlow;
import io.github.sumitdendage.expensetracker.ui.MoneyFormat;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Grouped bars of income (green) and expenses (red) per month. */
final class FlowChart extends BarChart<String, Number> {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH_YEAR = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH);

    FlowChart(Supplier<MoneyFormat> money) {
        super(new CategoryAxis(), new NumberAxis());
        getStyleClass().add("flow-chart");
        setAnimated(false);
        getXAxis().setAnimated(false);
        getYAxis().setAnimated(false);
        setLegendVisible(true);
        setVerticalGridLinesVisible(false);
        setHorizontalZeroLineVisible(false);
        setBarGap(4);
        setCategoryGap(18);
        setMinHeight(220);
        setPrefHeight(260);
        NumberAxis y = (NumberAxis) getYAxis();
        y.setMinorTickVisible(false);
        y.setTickLabelFormatter(PageView.axisFormat(n -> money.get().compact(n.doubleValue())));
    }

    void show(List<MonthlyFlow> months, MoneyFormat money) {
        boolean spansYears = months.size() > 1
                && months.get(0).month().getYear() != months.get(months.size() - 1).month().getYear();
        DateTimeFormatter format = spansYears && months.size() > 12 ? MONTH_YEAR : MONTH;

        XYChart.Series<String, Number> income = new XYChart.Series<>();
        income.setName("Income");
        XYChart.Series<String, Number> expenses = new XYChart.Series<>();
        expenses.setName("Expenses");
        for (MonthlyFlow month : months) {
            String label = format.format(month.month());
            income.getData().add(new XYChart.Data<>(label, month.income().max(java.math.BigDecimal.ZERO).doubleValue()));
            expenses.getData().add(new XYChart.Data<>(label, month.expenses().max(java.math.BigDecimal.ZERO).doubleValue()));
        }
        getData().setAll(List.of(income, expenses));

        DateTimeFormatter full = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
        for (int i = 0; i < months.size(); i++) {
            MonthlyFlow month = months.get(i);
            tooltip(income.getData().get(i).getNode(), "Income · " + full.format(month.month()), money.format(month.income()));
            tooltip(expenses.getData().get(i).getNode(), "Expenses · " + full.format(month.month()), money.format(month.expenses()));
        }
    }

    private static void tooltip(Node node, String title, String value) {
        if (node != null) {
            Tooltip tip = new Tooltip(title + "\n" + value);
            tip.setShowDelay(Duration.millis(100));
            Tooltip.install(node, tip);
        }
    }
}
