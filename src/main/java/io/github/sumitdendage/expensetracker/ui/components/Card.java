package io.github.sumitdendage.expensetracker.ui.components;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** A rounded panel with a title, an optional subtitle and header action, and a body that fills the rest. */
public class Card extends VBox {

    private final Label subtitle = new Label();

    public Card(String title, String subtitleText, Node headerRight, Node body) {
        getStyleClass().add("card");
        setSpacing(16);

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("card-title");
        subtitle.getStyleClass().add("card-subtitle");
        setSubtitle(subtitleText);

        VBox titles = new VBox(2, titleLabel, subtitle);
        HBox header = new HBox(12, titles);
        header.setAlignment(Pos.CENTER_LEFT);
        if (headerRight != null) {
            header.getChildren().addAll(spacer(), headerRight);
        }
        getChildren().addAll(header, body);
        VBox.setVgrow(body, Priority.ALWAYS);
    }

    public final void setSubtitle(String text) {
        subtitle.setText(text);
        subtitle.setVisible(text != null && !text.isEmpty());
        subtitle.setManaged(subtitle.isVisible());
    }

    /** A region that soaks up extra horizontal space in an {@link HBox}. */
    public static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }
}
