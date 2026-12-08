package io.github.sumitdendage.expensetracker.ui.dialogs;

import io.github.sumitdendage.expensetracker.model.Account;
import io.github.sumitdendage.expensetracker.model.Category;
import io.github.sumitdendage.expensetracker.model.Transaction;
import io.github.sumitdendage.expensetracker.model.TransactionType;
import io.github.sumitdendage.expensetracker.service.Ledger;
import io.github.sumitdendage.expensetracker.ui.AppContext;
import io.github.sumitdendage.expensetracker.ui.components.CategoryVisuals;
import io.github.sumitdendage.expensetracker.ui.components.DateFields;
import io.github.sumitdendage.expensetracker.ui.components.SegmentedControl;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Form for adding or editing a transaction. The user enters a positive amount and picks
 * Expense or Income; the category is suggested from the description until they choose one.
 */
public final class TransactionDialog extends Dialog<Transaction> {

    private static final Pattern AMOUNT = Pattern.compile("\\d{0,10}([.,]\\d{0,2})?");

    private final SegmentedControl<TransactionType> type =
            new SegmentedControl<>(List.of(TransactionType.EXPENSE, TransactionType.INCOME), TransactionType::label)
                    .stretch();
    private final TextField amount = new TextField();
    private final TextField description = new TextField();
    private final ComboBox<Category> category = new ComboBox<>();
    private final DatePicker date = new DatePicker();
    private final ComboBox<Account> account = new ComboBox<>();
    private final Label error = new Label();

    private boolean categoryChosen;
    private boolean settingCategory;

    /**
     * @param existing the transaction to edit, or {@code null} to add a new one
     */
    public TransactionDialog(AppContext ctx, Transaction existing) {
        ctx.prepare(this);
        Ledger ledger = ctx.ledger();
        boolean editing = existing != null;
        setTitle(editing ? "Edit transaction" : "New transaction");

        DialogPane pane = getDialogPane();
        pane.getStyleClass().add("form-dialog");
        ButtonType save = new ButtonType(editing ? "Save changes" : "Add transaction", ButtonData.OK_DONE);
        pane.getButtonTypes().setAll(ButtonType.CANCEL, save);
        Dialogs.style(pane, save, "primary");
        Dialogs.style(pane, ButtonType.CANCEL, "secondary");

        // Amount: digits with up to two decimals, behind the currency symbol.
        amount.setTextFormatter(new TextFormatter<>(change ->
                AMOUNT.matcher(change.getControlNewText()).matches() ? change : null));
        amount.setPromptText("0.00");
        amount.getStyleClass().add("amount-field");
        Label symbol = new Label(ctx.money().symbol().strip());
        symbol.getStyleClass().add("amount-symbol");
        HBox amountBox = new HBox(6, symbol, amount);
        amountBox.getStyleClass().addAll("input-group", "amount-input");
        amountBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(amount, Priority.ALWAYS);

        description.setPromptText("e.g. Groceries at the supermarket");

        category.setCellFactory(list -> CategoryVisuals.cell());
        category.setButtonCell(CategoryVisuals.cell());
        category.setMaxWidth(Double.MAX_VALUE);
        category.setVisibleRowCount(10);
        DateFields.configure(date);
        date.setMaxWidth(Double.MAX_VALUE);

        account.setItems(ledger.accounts());
        account.setCellFactory(list -> accountCell());
        account.setButtonCell(accountCell());
        account.setMaxWidth(Double.MAX_VALUE);

        error.getStyleClass().add("form-error");
        error.setWrapText(true);
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        error.visibleProperty().bind(error.managedProperty());

        // Keep the category list in step with the type, and suggest one from the description.
        type.valueProperty().addListener((obs, old, value) -> onTypeChanged(value));
        description.textProperty().addListener((obs, old, text) -> {
            if (!categoryChosen) {
                setCategory(Category.guess(text, type.getValue()));
            }
        });
        category.valueProperty().addListener((obs, old, value) -> {
            if (!settingCategory && value != null) {
                categoryChosen = true;
            }
        });
        amount.textProperty().addListener((obs, old, text) -> error.setText(""));
        description.textProperty().addListener((obs, old, text) -> error.setText(""));

        if (editing) {
            type.setValue(existing.type());
            onTypeChanged(existing.type());
            amount.setText(existing.amount().abs().toPlainString());
            description.setText(existing.description());
            setCategory(existing.category());
            categoryChosen = true;
            date.setValue(existing.date());
            account.setValue(ledger.findAccount(existing.accountNumber()).orElse(null));
        } else {
            onTypeChanged(type.getValue());
            date.setValue(ctx.today());
            Account preferred = ledger.scopeProperty().get();
            account.setValue(preferred != null ? preferred : ledger.accounts().isEmpty() ? null : ledger.accounts().get(0));
        }

        GridPane form = new GridPane();
        form.getStyleClass().add("form");
        form.setHgap(14);
        form.setVgap(6);
        ColumnConstraints half = new ColumnConstraints();
        half.setPercentWidth(50);
        form.getColumnConstraints().addAll(half, half);
        form.add(field("Amount", amountBox), 0, 0, 2, 1);
        form.add(field("Description", description), 0, 1, 2, 1);
        form.add(field("Category", category), 0, 2);
        form.add(field("Date", date), 1, 2);
        form.add(field("Account", account), 0, 3, 2, 1);

        VBox content = new VBox(18,
                Dialogs.heading(editing ? "Edit transaction" : "New transaction",
                        editing ? "Update the details of this entry." : "Record money coming in or going out."),
                type, form, error);
        content.setPrefWidth(460);
        pane.setContent(content);

        Button saveButton = (Button) pane.lookupButton(save);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            String problem = validate();
            if (problem != null) {
                error.setText(problem);
                event.consume();
            }
        });
        setResultConverter(button -> button == save ? build(existing) : null);
        setOnShown(event -> Platform.runLater(() -> {
            amount.requestFocus();
            amount.end();
        }));
    }

    private void onTypeChanged(TransactionType value) {
        Category current = category.getValue();
        settingCategory = true;
        category.getItems().setAll(Category.forType(value));
        settingCategory = false;
        if (current != null && current.type() == value) {
            setCategory(current);
        } else {
            categoryChosen = false;
            setCategory(Category.guess(description.getText(), value));
        }
    }

    private void setCategory(Category value) {
        settingCategory = true;
        category.setValue(value);
        settingCategory = false;
    }

    /** @return a message describing the first problem, or {@code null} when the form is valid */
    private String validate() {
        commitTypedDate();
        BigDecimal value = parseAmount();
        if (value == null) {
            amount.requestFocus();
            return "Enter an amount.";
        }
        if (value.signum() <= 0) {
            amount.requestFocus();
            return "The amount must be greater than zero.";
        }
        if (description.getText().isBlank()) {
            description.requestFocus();
            return "Add a short description.";
        }
        if (category.getValue() == null) {
            return "Choose a category.";
        }
        if (date.getValue() == null) {
            date.requestFocus();
            return "Pick a valid date.";
        }
        if (account.getValue() == null) {
            return "Choose an account.";
        }
        return null;
    }

    private Transaction build(Transaction existing) {
        BigDecimal value = parseAmount();
        BigDecimal signed = type.getValue() == TransactionType.EXPENSE ? value.negate() : value;
        UUID id = existing != null ? existing.id() : UUID.randomUUID();
        return new Transaction(id, account.getValue().number(), date.getValue(),
                description.getText(), category.getValue(), signed);
    }

    private BigDecimal parseAmount() {
        String text = amount.getText().strip().replace(',', '.');
        if (text.isEmpty() || text.equals(".")) {
            return null;
        }
        return new BigDecimal(text.startsWith(".") ? "0" + text : text);
    }

    /** A date typed into the field only counts once committed; do that before validating. */
    private void commitTypedDate() {
        String typed = date.getEditor().getText();
        if (typed == null || typed.isBlank()) {
            date.setValue(null);
            return;
        }
        try {
            LocalDate parsed = date.getConverter().fromString(typed);
            date.setValue(parsed);
        } catch (RuntimeException e) {
            date.setValue(null);
        }
    }

    private static Node field(String label, Node input) {
        Label caption = new Label(label);
        caption.getStyleClass().add("form-label");
        VBox box = new VBox(6, caption, input);
        box.setPadding(new Insets(0, 0, 8, 0));
        return box;
    }

    private static ListCell<Account> accountCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Account item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.owner() + "  ·  " + item.maskedNumber());
            }
        };
    }
}
