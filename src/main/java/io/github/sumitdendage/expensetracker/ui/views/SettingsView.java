package io.github.sumitdendage.expensetracker.ui.views;

import io.github.sumitdendage.expensetracker.data.TextFileStore;
import io.github.sumitdendage.expensetracker.ui.AppContext;
import io.github.sumitdendage.expensetracker.ui.CurrencyOption;
import io.github.sumitdendage.expensetracker.ui.Page;
import io.github.sumitdendage.expensetracker.ui.Shortcuts;
import io.github.sumitdendage.expensetracker.ui.Theme;
import io.github.sumitdendage.expensetracker.ui.components.Card;
import io.github.sumitdendage.expensetracker.ui.components.SegmentedControl;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

/** Theme, display currency, where data lives, and the keyboard shortcuts. */
public final class SettingsView extends PageView {

    private final Label preview = new Label();
    private final TextField location = new TextField();
    private final Label counts = new Label();

    public SettingsView(AppContext ctx) {
        super(ctx, Page.SETTINGS);

        SegmentedControl<Theme> theme = new SegmentedControl<>(List.of(Theme.values()), Theme::label);
        theme.valueProperty().bindBidirectional(ctx.settings().themeProperty());

        ComboBox<CurrencyOption> currency = new ComboBox<>();
        currency.getItems().setAll(CurrencyOption.values());
        currency.valueProperty().bindBidirectional(ctx.settings().currencyProperty());
        currency.setPrefWidth(260);
        preview.getStyleClass().add("muted");

        location.setEditable(false);
        location.setText(ctx.ledger().store().location());
        location.setPrefColumnCount(40);
        counts.getStyleClass().add("muted");

        Card appearance = new Card("Appearance", null, null,
                setting("Theme", "Switch between a light and a dark look. Shortcut: "
                        + Shortcuts.TOGGLE_THEME.getDisplayText(), theme));
        Card money = new Card("Currency", null, null, new VBox(10,
                setting("Display currency", "Used to format amounts. Stored amounts are not converted.", currency),
                preview));
        Card data = new Card("Your data", "Saved automatically after every change", null, new VBox(10,
                setting("Storage folder", "Accounts are kept in " + TextFileStore.ACCOUNTS_FILE + " and transactions in "
                        + TextFileStore.TRANSACTIONS_FILE + ", plain text files that you can back up or edit.", null),
                location, counts));
        Card shortcuts = new Card("Keyboard shortcuts", null, null, shortcutGrid());

        VBox content = new VBox(GAP, appearance, money, data, shortcuts);
        content.setPadding(PAGE_PADDING);
        content.setMaxWidth(820);
        VBox wrapper = new VBox(content);
        getChildren().setAll(scrollable(wrapper));
    }

    @Override
    public void refresh() {
        preview.setText("Preview:  " + ctx.money().format(new BigDecimal("12345.67"))
                + "   " + ctx.money().signed(new BigDecimal("-42.50")));
        int accounts = ctx.ledger().accounts().size();
        int transactions = ctx.ledger().transactions().size();
        counts.setText(accounts + (accounts == 1 ? " account" : " accounts") + " and "
                + transactions + (transactions == 1 ? " transaction" : " transactions") + " stored.");
    }

    private static Node setting(String title, String description, Node control) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("setting-title");
        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass().add("muted");
        descriptionLabel.setWrapText(true);
        VBox text = new VBox(3, titleLabel, descriptionLabel);
        HBox row = new HBox(24, text);
        row.setAlignment(Pos.CENTER_LEFT);
        if (control != null) {
            row.getChildren().addAll(Card.spacer(), control);
        }
        return row;
    }

    private static Node shortcutGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);
        ColumnConstraints keyColumn = new ColumnConstraints();
        keyColumn.setMinWidth(Region.USE_PREF_SIZE);
        ColumnConstraints actionColumn = new ColumnConstraints();
        actionColumn.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(keyColumn, actionColumn, keyColumn, actionColumn);

        List<Shortcuts.Entry> entries = Shortcuts.all();
        int half = (entries.size() + 1) / 2;
        for (int i = 0; i < entries.size(); i++) {
            Shortcuts.Entry entry = entries.get(i);
            Label keys = new Label(entry.keys());
            keys.getStyleClass().add("kbd");
            keys.setMinWidth(Region.USE_PREF_SIZE);
            Label action = new Label(entry.action());
            action.getStyleClass().add("muted");
            action.setWrapText(true);
            int column = i < half ? 0 : 2;
            int row = i < half ? i : i - half;
            grid.add(keys, column, row);
            grid.add(action, column + 1, row);
        }
        return grid;
    }
}
