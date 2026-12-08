package io.github.sumitdendage.expensetracker.ui.components;

import io.github.sumitdendage.expensetracker.model.Transaction;
import io.github.sumitdendage.expensetracker.ui.MoneyFormat;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** A compact row for a transaction: category badge, description, category and date, and the amount. */
public final class TransactionTile extends HBox {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    public TransactionTile(Transaction transaction, MoneyFormat money) {
        getStyleClass().add("tx-tile");
        setSpacing(12);
        setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(transaction.description());
        title.getStyleClass().add("tx-title");
        title.setTextOverrun(OverrunStyle.ELLIPSIS);
        Label meta = new Label(transaction.category().label() + "  ·  " + DATE.format(transaction.date()));
        meta.getStyleClass().add("tx-meta");
        VBox text = new VBox(2, title, meta);
        text.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);

        getChildren().addAll(CategoryVisuals.badge(transaction.category(), 38), text, amount(transaction.amount(), money));
    }

    /** A signed amount, green for money in. */
    public static Label amount(BigDecimal amount, MoneyFormat money) {
        Label label = new Label(money.signed(amount));
        label.getStyleClass().addAll("amount", amount.signum() >= 0 ? "amount-in" : "amount-out");
        label.setMinWidth(USE_PREF_SIZE);
        return label;
    }
}
