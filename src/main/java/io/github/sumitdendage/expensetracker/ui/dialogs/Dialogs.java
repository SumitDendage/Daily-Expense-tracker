package io.github.sumitdendage.expensetracker.ui.dialogs;

import io.github.sumitdendage.expensetracker.ui.AppContext;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Themed confirmation and error dialogs. */
public final class Dialogs {

    private Dialogs() {
    }

    /**
     * Asks a yes/no question.
     *
     * @param destructive styles the confirm button red, for actions that delete data
     * @return whether the user confirmed
     */
    public static boolean confirm(AppContext ctx, String title, String message, String confirmText, boolean destructive) {
        Dialog<ButtonType> dialog = ctx.prepare(new Dialog<>());
        dialog.setTitle(title);
        ButtonType confirm = new ButtonType(confirmText, ButtonData.OK_DONE);
        DialogPane pane = dialog.getDialogPane();
        pane.getButtonTypes().setAll(ButtonType.CANCEL, confirm);
        pane.setContent(body(title, message));
        style(pane, confirm, destructive ? "danger" : "primary");
        style(pane, ButtonType.CANCEL, "secondary");
        return dialog.showAndWait().filter(confirm::equals).isPresent();
    }

    public static void error(AppContext ctx, String title, String message) {
        Dialog<ButtonType> dialog = ctx.prepare(new Dialog<>());
        dialog.setTitle(title);
        DialogPane pane = dialog.getDialogPane();
        pane.getButtonTypes().setAll(ButtonType.OK);
        pane.setContent(body(title, message));
        style(pane, ButtonType.OK, "primary");
        dialog.showAndWait();
    }

    /** Adds a style class (e.g. {@code primary}) to one of a dialog's buttons. */
    static void style(DialogPane pane, ButtonType type, String styleClass) {
        Button button = (Button) pane.lookupButton(type);
        if (button != null) {
            button.getStyleClass().add(styleClass);
        }
    }

    /** The bold title and subtitle at the top of a dialog. */
    static VBox heading(String title, String subtitle) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("dialog-title");
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.getStyleClass().add("dialog-subtitle");
        subtitleLabel.setWrapText(true);
        return new VBox(4, titleLabel, subtitleLabel);
    }

    private static VBox body(String title, String message) {
        VBox body = heading(title, message);
        body.setPrefWidth(400);
        return body;
    }
}
