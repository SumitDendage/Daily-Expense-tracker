package io.github.sumitdendage.expensetracker.ui.views;

import io.github.sumitdendage.expensetracker.model.Account;
import io.github.sumitdendage.expensetracker.ui.AppContext;
import io.github.sumitdendage.expensetracker.ui.Page;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.util.StringConverter;

import java.util.function.Function;

/** Base class for the pages shown in the main area. */
public abstract class PageView extends StackPane {

    /** Space around page content; the top is smaller because the header sits above it. */
    protected static final Insets PAGE_PADDING = new Insets(8, 28, 28, 28);
    protected static final double GAP = 18;

    protected final AppContext ctx;
    private final Page page;

    protected PageView(AppContext ctx, Page page) {
        this.ctx = ctx;
        this.page = page;
        getStyleClass().addAll("page", page.name().toLowerCase(java.util.Locale.ROOT) + "-page");
    }

    /** Re-reads the data and redraws. Called when the page is shown and whenever data or settings change. */
    public abstract void refresh();

    /** Subtitle under the page title in the header. */
    public String subtitle() {
        return page.subtitle();
    }

    /** "Across 2 accounts" or "Pepa Ruiz · •••• 1332", describing the account scope. */
    protected String scopeDescription() {
        Account scope = ctx.ledger().scopeProperty().get();
        if (scope != null) {
            return scope.owner() + "  ·  " + scope.maskedNumber();
        }
        int count = ctx.ledger().accounts().size();
        return count == 1 ? "1 account" : "Across " + count + " accounts";
    }

    protected static ScrollPane scrollable(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("page-scroll");
        return scroll;
    }

    /** A row of cards whose widths follow the given percentages. */
    protected static GridPane row(double[] percents, Node... cells) {
        GridPane grid = new GridPane();
        grid.setHgap(GAP);
        for (int i = 0; i < cells.length; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(percents[i]);
            column.setHgrow(Priority.ALWAYS);
            column.setFillWidth(true);
            grid.getColumnConstraints().add(column);
            grid.add(cells[i], i, 0);
        }
        return grid;
    }

    protected static StringConverter<Number> axisFormat(Function<Number, String> format) {
        return new StringConverter<>() {
            @Override
            public String toString(Number value) {
                return format.apply(value);
            }

            @Override
            public Number fromString(String text) {
                throw new UnsupportedOperationException();
            }
        };
    }

    protected static String percent(double share) {
        double value = share * 100;
        return value > 0 && value < 1 ? "<1%" : Math.round(value) + "%";
    }
}
