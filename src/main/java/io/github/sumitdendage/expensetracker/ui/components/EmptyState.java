package io.github.sumitdendage.expensetracker.ui.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

/** A friendly placeholder for when there is nothing to show yet, with an optional call to action. */
public final class EmptyState extends VBox {

    public EmptyState(Icon icon, String title, String message, String actionText, Runnable action) {
        getStyleClass().add("empty-state");
        setAlignment(Pos.CENTER);
        setSpacing(10);

        StackPane bubble = new StackPane(Icons.of(icon, 30));
        bubble.getStyleClass().add("empty-icon");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("empty-title");
        titleLabel.setWrapText(true);
        titleLabel.setTextAlignment(TextAlignment.CENTER);

        Label messageLabel = new Label(message);
        messageLabel.getStyleClass().add("empty-message");
        messageLabel.setWrapText(true);
        messageLabel.setTextAlignment(TextAlignment.CENTER);
        messageLabel.setMaxWidth(380);

        getChildren().addAll(bubble, titleLabel, messageLabel);
        if (actionText != null && action != null) {
            Button button = new Button(actionText, Icons.of(Icon.ADD, 18));
            button.getStyleClass().add("primary");
            button.setOnAction(e -> action.run());
            VBox.setMargin(button, new Insets(8, 0, 0, 0));
            getChildren().add(button);
        }
    }
}
