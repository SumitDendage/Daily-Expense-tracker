package io.github.sumitdendage.expensetracker.ui.components;

import javafx.geometry.Pos;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.function.DoubleFunction;

/** A KPI tile: icon, caption, a large animated value and a footnote such as "▲ 12% vs last month". */
public final class StatCard extends VBox {

    /** Colours a footnote: good news green, bad news red. */
    public enum Mood { GOOD, BAD, NEUTRAL }

    private final Label value = new Label("—");
    private final Label foot = new Label();
    private final CountUp countUp = new CountUp(value);

    /**
     * @param tone colour of the icon tile: {@code primary}, {@code success}, {@code danger} or {@code warning}
     */
    public StatCard(String caption, Icon icon, String tone) {
        getStyleClass().addAll("card", "stat-card");
        setSpacing(10);

        StackPane iconTile = new StackPane(Icons.of(icon, 18));
        iconTile.getStyleClass().addAll("stat-icon", tone);
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("stat-caption");
        HBox header = new HBox(10, iconTile, captionLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        value.getStyleClass().add("stat-value");
        foot.getStyleClass().add("stat-foot");
        foot.setContentDisplay(ContentDisplay.LEFT);
        foot.setGraphicTextGap(2);
        foot.setWrapText(true);

        getChildren().addAll(header, value, foot);
    }

    public void animate(double target, DoubleFunction<String> format, String finalText) {
        countUp.animateTo(target, format, finalText);
    }

    public void setValueText(String text) {
        countUp.set(text);
    }

    public void setFoot(String text, Icon arrow, Mood mood) {
        foot.setText(text);
        foot.setGraphic(arrow == null ? null : Icons.of(arrow, 16));
        foot.getStyleClass().removeAll("good", "bad");
        if (mood == Mood.GOOD) {
            foot.getStyleClass().add("good");
        } else if (mood == Mood.BAD) {
            foot.getStyleClass().add("bad");
        }
    }
}
