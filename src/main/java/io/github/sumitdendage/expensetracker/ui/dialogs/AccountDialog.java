package io.github.sumitdendage.expensetracker.ui.dialogs;

import io.github.sumitdendage.expensetracker.model.Account;
import io.github.sumitdendage.expensetracker.ui.AppContext;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/** Form for adding an account; checks that the number is not already in use. */
public final class AccountDialog extends Dialog<Account> {

    private final TextField owner = new TextField();
    private final TextField number = new TextField();
    private final Label error = new Label();

    public AccountDialog(AppContext ctx) {
        ctx.prepare(this);
        setTitle("New account");

        DialogPane pane = getDialogPane();
        pane.getStyleClass().add("form-dialog");
        ButtonType save = new ButtonType("Add account", ButtonData.OK_DONE);
        pane.getButtonTypes().setAll(ButtonType.CANCEL, save);
        Dialogs.style(pane, save, "primary");
        Dialogs.style(pane, ButtonType.CANCEL, "secondary");

        owner.setPromptText("e.g. Pepa Ruiz");
        number.setPromptText("e.g. ES91 2100 0418 4502 0005 1332");
        error.getStyleClass().add("form-error");
        error.setWrapText(true);
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        error.visibleProperty().bind(error.managedProperty());
        owner.textProperty().addListener((obs, old, text) -> error.setText(""));
        number.textProperty().addListener((obs, old, text) -> error.setText(""));

        Label hint = new Label("Any identifier works: an IBAN, the last digits of a card, or a name like \"Cash wallet\".");
        hint.getStyleClass().add("form-hint");
        hint.setWrapText(true);

        VBox content = new VBox(16,
                Dialogs.heading("New account", "Add a bank account or wallet to track."),
                field("Account holder", owner),
                new VBox(6, field("Account number", number), hint),
                error);
        content.setPrefWidth(440);
        pane.setContent(content);

        Button saveButton = (Button) pane.lookupButton(save);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            String problem = validate(ctx);
            if (problem != null) {
                error.setText(problem);
                event.consume();
            }
        });
        setResultConverter(button -> button == save ? new Account(number.getText(), owner.getText()) : null);
        setOnShown(event -> Platform.runLater(owner::requestFocus));
    }

    private String validate(AppContext ctx) {
        if (owner.getText().isBlank()) {
            owner.requestFocus();
            return "Enter the account holder's name.";
        }
        if (number.getText().isBlank()) {
            number.requestFocus();
            return "Enter an account number.";
        }
        String normalized = Account.normalizeNumber(number.getText());
        if (ctx.ledger().findAccount(normalized).isPresent()) {
            number.requestFocus();
            return "You already have an account with this number.";
        }
        return null;
    }

    private static VBox field(String label, TextField input) {
        Label caption = new Label(label);
        caption.getStyleClass().add("form-label");
        return new VBox(6, caption, input);
    }
}
