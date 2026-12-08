package io.github.sumitdendage.expensetracker.ui.components;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.Locale;

/**
 * Non-blocking notifications that slide in at the bottom right and fade away by themselves,
 * optionally with an action such as "Undo". Replaces the modal "Successful!" pop-ups of the old UI.
 */
public final class Toaster {

    public enum Kind { SUCCESS, ERROR, INFO }

    private static final int MAX_VISIBLE = 3;

    private final VBox host = new VBox(10);

    public Toaster() {
        host.getStyleClass().add("toast-host");
        host.setAlignment(Pos.BOTTOM_RIGHT);
        host.setFillWidth(false);
        host.setPadding(new Insets(24));
        host.setPickOnBounds(false);
    }

    /** The layer to put on top of the window content. */
    public Node node() {
        return host;
    }

    public void show(Kind kind, String message) {
        show(kind, message, null, null);
    }

    public void show(Kind kind, String message, String actionText, Runnable action) {
        Icon icon = switch (kind) {
            case SUCCESS -> Icon.CHECK_CIRCLE;
            case ERROR -> Icon.ERROR;
            case INFO -> Icon.INFO;
        };
        Node iconNode = Icons.of(icon, 20);
        iconNode.getStyleClass().add("toast-icon");

        Label text = new Label(message);
        text.setWrapText(true);
        text.setMaxWidth(340);

        HBox toast = new HBox(12, iconNode, text);
        toast.getStyleClass().addAll("toast", kind.name().toLowerCase(Locale.ROOT));
        toast.setAlignment(Pos.CENTER_LEFT);
        toast.setMaxWidth(Region.USE_PREF_SIZE);

        if (actionText != null && action != null) {
            Button actionButton = new Button(actionText);
            actionButton.getStyleClass().add("toast-action");
            actionButton.setOnAction(e -> {
                action.run();
                dismiss(toast);
            });
            toast.getChildren().add(actionButton);
        }
        Button close = Icons.button(Icon.CLOSE, "Dismiss");
        close.getStyleClass().add("toast-close");
        close.setOnAction(e -> dismiss(toast));
        toast.getChildren().add(close);

        host.getChildren().add(toast);
        while (host.getChildren().size() > MAX_VISIBLE) {
            host.getChildren().remove(0);
        }

        toast.setOpacity(0);
        toast.setTranslateY(18);
        FadeTransition fade = new FadeTransition(Duration.millis(180), toast);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(240), toast);
        slide.setToY(0);
        new ParallelTransition(fade, slide).play();

        PauseTransition wait = new PauseTransition(Duration.seconds(action == null ? 3.5 : 6));
        wait.setOnFinished(e -> dismiss(toast));
        toast.setOnMouseEntered(e -> wait.pause());
        toast.setOnMouseExited(e -> wait.playFromStart());
        wait.play();
    }

    private void dismiss(Node toast) {
        if (!host.getChildren().contains(toast) || toast.getProperties().containsKey("closing")) {
            return;
        }
        toast.getProperties().put("closing", true);
        FadeTransition fade = new FadeTransition(Duration.millis(160), toast);
        fade.setToValue(0);
        fade.setOnFinished(e -> host.getChildren().remove(toast));
        fade.play();
    }
}
