package io.github.sumitdendage.expensetracker.ui.views;

import io.github.sumitdendage.expensetracker.model.Category;
import io.github.sumitdendage.expensetracker.model.Transaction;
import io.github.sumitdendage.expensetracker.model.TransactionType;
import io.github.sumitdendage.expensetracker.service.Analytics;
import io.github.sumitdendage.expensetracker.service.Analytics.Summary;
import io.github.sumitdendage.expensetracker.ui.AppContext;
import io.github.sumitdendage.expensetracker.ui.Choice;
import io.github.sumitdendage.expensetracker.ui.MoneyFormat;
import io.github.sumitdendage.expensetracker.ui.Page;
import io.github.sumitdendage.expensetracker.ui.components.Card;
import io.github.sumitdendage.expensetracker.ui.components.CategoryVisuals;
import io.github.sumitdendage.expensetracker.ui.components.DateFields;
import io.github.sumitdendage.expensetracker.ui.components.EmptyState;
import io.github.sumitdendage.expensetracker.ui.components.Icon;
import io.github.sumitdendage.expensetracker.ui.components.Icons;
import io.github.sumitdendage.expensetracker.ui.components.SegmentedControl;
import io.github.sumitdendage.expensetracker.ui.components.TransactionTile;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.MenuItem;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Every transaction in a sortable table with live search and filters. Rows can be edited
 * (double-click or Enter), reversed or deleted with undo (context menu, row buttons or Delete key).
 */
public final class TransactionsView extends PageView {

    private enum TypeFilter {
        ALL("All", null), INCOME("Income", TransactionType.INCOME), EXPENSE("Expenses", TransactionType.EXPENSE);

        final String label;
        final TransactionType type;

        TypeFilter(String label, TransactionType type) {
            this.label = label;
            this.type = type;
        }
    }

    private final TextField search = new TextField();
    private final SegmentedControl<TypeFilter> typeFilter =
            new SegmentedControl<>(List.of(TypeFilter.values()), f -> f.label);
    private final ComboBox<Choice<Category>> categoryFilter = new ComboBox<>();
    private final DatePicker from = new DatePicker();
    private final DatePicker to = new DatePicker();
    private final TextField minAmount = new TextField();
    private final Button clear = new Button("Clear filters");

    private final TableView<Transaction> table = new TableView<>();
    private final FilteredList<Transaction> filtered;
    private final SortedList<Transaction> sorted;
    private final Label count = new Label();
    private final Label totalIn = new Label();
    private final Label totalOut = new Label();
    private final Label totalNet = new Label();
    private final StackPane placeholder = new StackPane();

    public TransactionsView(AppContext ctx) {
        super(ctx, Page.TRANSACTIONS);
        filtered = new FilteredList<>(ctx.ledger().scopedTransactions());
        sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());

        buildFilters();
        buildTable();

        Button export = new Button("Export CSV", Icons.of(Icon.DOWNLOAD, 18));
        export.getStyleClass().add("secondary");
        export.setOnAction(e -> export());

        HBox searchBox = new HBox(8, Icons.of(Icon.SEARCH, 18), search);
        searchBox.getStyleClass().addAll("input-group", "search-box");
        searchBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(search, Priority.ALWAYS);
        HBox.setHgrow(searchBox, Priority.ALWAYS);
        searchBox.setMaxWidth(520);

        HBox firstRow = new HBox(12, searchBox, typeFilter, Card.spacer(), export);
        firstRow.setAlignment(Pos.CENTER_LEFT);
        HBox secondRow = new HBox(12, categoryFilter, labelled("From", from), labelled("To", to),
                labelled("Min. amount", minAmount), clear);
        secondRow.setAlignment(Pos.CENTER_LEFT);
        VBox toolbar = new VBox(12, firstRow, secondRow);
        toolbar.getStyleClass().addAll("card", "toolbar-card");

        HBox footer = new HBox(10, count, Card.spacer(), totalIn, totalOut, totalNet);
        footer.getStyleClass().add("table-footer");
        footer.setAlignment(Pos.CENTER_LEFT);
        VBox tableCard = new VBox(0, table, footer);
        tableCard.getStyleClass().addAll("card", "table-card");
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox content = new VBox(GAP, toolbar, tableCard);
        content.setPadding(PAGE_PADDING);
        VBox.setVgrow(tableCard, Priority.ALWAYS);
        getChildren().setAll(content);

        filtered.addListener((ListChangeListener<Transaction>) change -> updateFooter());
        ctx.ledger().scopedTransactions().addListener((ListChangeListener<Transaction>) change -> updateFooter());
    }

    // ------------------------------------------------------------------ filters

    private void buildFilters() {
        search.setPromptText("Search description, category or amount…");
        search.getStyleClass().add("bare");

        List<Choice<Category>> categories = new ArrayList<>();
        categories.add(Choice.all("All categories"));
        for (Category c : Category.values()) {
            categories.add(new Choice<>(c, c.label()));
        }
        categoryFilter.getItems().setAll(categories);
        categoryFilter.setValue(categories.get(0));
        categoryFilter.setCellFactory(list -> categoryCell());
        categoryFilter.setButtonCell(categoryCell());
        categoryFilter.setVisibleRowCount(12);
        categoryFilter.setPrefWidth(200);

        DateFields.configure(from);
        DateFields.configure(to);
        from.setPromptText("Any date");
        to.setPromptText("Any date");
        from.setPrefWidth(150);
        to.setPrefWidth(150);
        minAmount.setPromptText("0.00");
        minAmount.setPrefWidth(110);
        minAmount.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,10}([.,]\\d{0,2})?") ? change : null));

        clear.getStyleClass().add("ghost");
        clear.setGraphic(Icons.of(Icon.CLOSE, 16));
        clear.setOnAction(e -> clearFilters());
        clear.disableProperty().bind(Bindings.createBooleanBinding(() -> !filtersActive(),
                search.textProperty(), typeFilter.valueProperty(), categoryFilter.valueProperty(),
                from.valueProperty(), to.valueProperty(), minAmount.textProperty()));

        filtered.predicateProperty().bind(Bindings.createObjectBinding(this::predicate,
                search.textProperty(), typeFilter.valueProperty(), categoryFilter.valueProperty(),
                from.valueProperty(), to.valueProperty(), minAmount.textProperty()));

        search.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                search.clear();
            } else if (e.getCode() == KeyCode.DOWN) {
                table.requestFocus();
                table.getSelectionModel().selectFirst();
            }
        });
    }

    /** All active filters combined into one test; rebuilt whenever a filter changes. */
    private Predicate<Transaction> predicate() {
        String query = search.getText().strip().toLowerCase(Locale.ROOT);
        TransactionType type = typeFilter.getValue() == null ? null : typeFilter.getValue().type;
        Category category = categoryFilter.getValue() == null ? null : categoryFilter.getValue().value();
        LocalDate start = from.getValue();
        LocalDate end = to.getValue();
        BigDecimal min = parseAmount(minAmount.getText());

        Predicate<Transaction> test = t -> t.matches(query);
        if (type != null) {
            test = test.and(t -> t.type() == type);
        }
        if (category != null) {
            test = test.and(t -> t.category() == category);
        }
        if (start != null) {
            test = test.and(t -> !t.date().isBefore(start));
        }
        if (end != null) {
            test = test.and(t -> !t.date().isAfter(end));
        }
        if (min != null) {
            test = test.and(t -> t.amount().abs().compareTo(min) >= 0);
        }
        return test;
    }

    private boolean filtersActive() {
        return !search.getText().isBlank()
                || typeFilter.getValue() != TypeFilter.ALL
                || (categoryFilter.getValue() != null && !categoryFilter.getValue().isAll())
                || from.getValue() != null
                || to.getValue() != null
                || parseAmount(minAmount.getText()) != null;
    }

    private void clearFilters() {
        search.clear();
        typeFilter.setValue(TypeFilter.ALL);
        categoryFilter.setValue(categoryFilter.getItems().get(0));
        from.setValue(null);
        to.setValue(null);
        minAmount.clear();
    }

    private static BigDecimal parseAmount(String text) {
        String value = text == null ? "" : text.strip().replace(',', '.');
        if (value.isEmpty() || value.equals(".")) {
            return null;
        }
        return new BigDecimal(value.startsWith(".") ? "0" + value : value);
    }

    // ------------------------------------------------------------------ table

    private void buildTable() {
        table.getStyleClass().add("transactions-table");
        table.setItems(sorted);
        table.setFixedCellSize(58);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(placeholder);

        TableColumn<Transaction, LocalDate> date = new TableColumn<>("DATE");
        date.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().date()));
        date.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : TransactionTile.DATE.format(item));
            }
        });
        fixed(date, 130);
        date.setSortType(TableColumn.SortType.DESCENDING);

        TableColumn<Transaction, Transaction> description = new TableColumn<>("DESCRIPTION");
        description.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue()));
        description.setComparator(Comparator.comparing(Transaction::description, String.CASE_INSENSITIVE_ORDER));
        description.setCellFactory(column -> new DescriptionCell());
        description.setMinWidth(220);

        TableColumn<Transaction, String> account = new TableColumn<>("ACCOUNT");
        account.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(accountLabel(cd.getValue().accountNumber())));
        account.setMinWidth(160);
        account.setPrefWidth(220);
        account.visibleProperty().bind(ctx.ledger().scopeProperty().isNull());

        TableColumn<Transaction, BigDecimal> amount = new TableColumn<>("AMOUNT");
        amount.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().amount()));
        amount.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : TransactionTile.amount(item, ctx.money()));
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        fixed(amount, 150);
        amount.getStyleClass().add("align-right");

        TableColumn<Transaction, Transaction> actions = new TableColumn<>("");
        actions.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue()));
        actions.setCellFactory(column -> new ActionsCell());
        actions.setSortable(false);
        fixed(actions, 96);

        table.getColumns().setAll(List.of(date, description, account, amount, actions));
        table.getSortOrder().add(date);

        table.setRowFactory(view -> {
            TableRow<Transaction> row = new TableRow<>();
            ContextMenu menu = rowMenu(row);
            row.contextMenuProperty().bind(Bindings.when(row.emptyProperty())
                    .then((ContextMenu) null).otherwise(menu));
            row.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !row.isEmpty()) {
                    ctx.actions().edit(row.getItem());
                }
            });
            return row;
        });
        table.setOnKeyPressed(e -> {
            Transaction selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
                ctx.actions().delete(selected);
                e.consume();
            } else if (e.getCode() == KeyCode.ENTER) {
                ctx.actions().edit(selected);
                e.consume();
            }
        });
    }

    private ContextMenu rowMenu(TableRow<Transaction> row) {
        MenuItem edit = new MenuItem("Edit…", Icons.of(Icon.EDIT, 16));
        edit.setOnAction(e -> ctx.actions().edit(row.getItem()));
        MenuItem reverse = new MenuItem("Reverse (cancel)…", Icons.of(Icon.UNDO, 16));
        reverse.setOnAction(e -> ctx.actions().reverse(row.getItem()));
        MenuItem delete = new MenuItem("Delete", Icons.of(Icon.DELETE, 16));
        delete.getStyleClass().add("danger");
        delete.setOnAction(e -> ctx.actions().delete(row.getItem()));
        ContextMenu menu = new ContextMenu(edit, reverse, new SeparatorMenuItem(), delete);
        menu.setOnShowing(e -> {
            Transaction t = row.getItem();
            if (t != null) {
                edit.setDisable(t.isReversal());
                reverse.setDisable(t.isReversal() || ctx.ledger().isReversed(t));
            }
        });
        return menu;
    }

    private static void fixed(TableColumn<?, ?> column, double width) {
        column.setMinWidth(width);
        column.setPrefWidth(width);
        column.setMaxWidth(width);
        column.setResizable(false);
    }

    private String accountLabel(String number) {
        return ctx.ledger().findAccount(number)
                .map(a -> a.owner() + "  ·  " + a.maskedNumber())
                .orElse(number);
    }

    private static ListCell<Choice<Category>> categoryCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Choice<Category> item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.label());
                setGraphic(empty || item == null || item.isAll() ? null : CategoryVisuals.badge(item.value(), 22));
            }
        };
    }

    private static Node labelled(String text, Node control) {
        Label label = new Label(text);
        label.getStyleClass().add("filter-label");
        HBox box = new HBox(8, label, control);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    // ------------------------------------------------------------------ footer and empty states

    private void updateFooter() {
        MoneyFormat money = ctx.money();
        int all = ctx.ledger().scopedTransactions().size();
        count.setText(filtered.size() == all
                ? all + (all == 1 ? " transaction" : " transactions")
                : "Showing " + filtered.size() + " of " + all);
        count.getStyleClass().setAll("label", "footer-count");

        Summary summary = Analytics.summarize(filtered);
        totalIn.setText("In  " + money.format(summary.income()));
        totalIn.getStyleClass().setAll("label", "chip", "chip-in");
        totalOut.setText("Out  " + money.format(summary.expenses()));
        totalOut.getStyleClass().setAll("label", "chip", "chip-out");
        totalNet.setText("Net  " + money.signed(summary.net()));
        totalNet.getStyleClass().setAll("label", "chip", "chip-net");

        if (all == 0) {
            placeholder.getChildren().setAll(new EmptyState(Icon.RECEIPT, "No transactions yet",
                    "Record your first income or expense to see it here.",
                    "New transaction", () -> ctx.actions().newTransaction()));
        } else {
            placeholder.getChildren().setAll(new EmptyState(Icon.SEARCH, "Nothing matches your filters",
                    "Try a different search term or clear the filters.", null, null));
        }
    }

    @Override
    public void refresh() {
        updateFooter();
        table.refresh();
    }

    /** Puts the cursor in the search box. */
    public void focusSearch() {
        Platform.runLater(() -> {
            search.requestFocus();
            search.selectAll();
        });
    }

    /** Exports the rows currently shown, in their current order. */
    public void export() {
        ctx.actions().export(List.copyOf(sorted));
    }

    // ------------------------------------------------------------------ cells

    private final class DescriptionCell extends TableCell<Transaction, Transaction> {

        private final StackPane badge = new StackPane();
        private final Label title = new Label();
        private final Label meta = new Label();
        private final HBox box;

        DescriptionCell() {
            title.getStyleClass().add("tx-title");
            title.setTextOverrun(OverrunStyle.ELLIPSIS);
            meta.getStyleClass().add("tx-meta");
            VBox text = new VBox(2, title, meta);
            text.setAlignment(Pos.CENTER_LEFT);
            text.setMinWidth(0);
            box = new HBox(12, badge, text);
            box.setAlignment(Pos.CENTER_LEFT);
        }

        @Override
        protected void updateItem(Transaction item, boolean empty) {
            super.updateItem(item, empty);
            setText(null);
            if (empty || item == null) {
                setGraphic(null);
                return;
            }
            badge.getChildren().setAll(CategoryVisuals.badge(item.category(), 36));
            title.setText(item.description());
            meta.setText(item.isReversal() ? item.category().label() + "  ·  Reversal" : item.category().label());
            setGraphic(box);
        }
    }

    private final class ActionsCell extends TableCell<Transaction, Transaction> {

        private final Button edit = Icons.button(Icon.EDIT, "Edit");
        private final Button delete = Icons.button(Icon.DELETE, "Delete");
        private final HBox box = new HBox(2, edit, delete);

        ActionsCell() {
            box.getStyleClass().add("row-actions");
            box.setAlignment(Pos.CENTER_RIGHT);
            delete.getStyleClass().add("danger-hover");
            edit.setOnAction(e -> ctx.actions().edit(getItem()));
            delete.setOnAction(e -> ctx.actions().delete(getItem()));
        }

        @Override
        protected void updateItem(Transaction item, boolean empty) {
            super.updateItem(item, empty);
            setText(null);
            if (empty || item == null) {
                setGraphic(null);
                return;
            }
            edit.setDisable(item.isReversal());
            setGraphic(box);
        }
    }
}
