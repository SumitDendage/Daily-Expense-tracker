package io.github.sumitdendage.expensetracker.ui.components;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.control.Label;
import javafx.util.Duration;

import java.util.function.DoubleFunction;

/** Animates a number in a label from its previous value to a new one. */
public final class CountUp {

    private static final Duration DURATION = Duration.millis(700);

    private final Label label;
    private final DoubleProperty value = new SimpleDoubleProperty();
    private DoubleFunction<String> format = Double::toString;
    private Timeline timeline;
    private boolean shown;

    public CountUp(Label label) {
        this.label = label;
        value.addListener((obs, old, now) -> label.setText(format.apply(now.doubleValue())));
    }

    /**
     * @param finalText exact text to show when the animation ends (avoids rounding drift)
     */
    public void animateTo(double target, DoubleFunction<String> format, String finalText) {
        this.format = format;
        if (timeline != null) {
            timeline.stop();
        }
        double start = shown ? value.get() : 0;
        shown = true;
        if (Math.abs(start - target) < 0.005) {
            value.set(target);
            label.setText(finalText);
            return;
        }
        value.set(start);
        timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(value, start)),
                new KeyFrame(DURATION, new KeyValue(value, target, Interpolator.EASE_OUT)));
        timeline.setOnFinished(e -> label.setText(finalText));
        timeline.play();
    }

    /** Shows text without animating, e.g. a dash when there is no value. */
    public void set(String text) {
        if (timeline != null) {
            timeline.stop();
        }
        shown = false;
        value.set(0);
        label.setText(text);
    }
}
