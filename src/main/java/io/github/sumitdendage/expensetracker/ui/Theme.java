package io.github.sumitdendage.expensetracker.ui;

import javafx.scene.Scene;

import java.net.URL;
import java.util.Objects;

/**
 * Light and dark colour themes. {@code app.css} holds every rule and refers to colour variables
 * (looked-up colours such as {@code -c-surface}); each theme's stylesheet only defines those variables.
 * Popups, menus and dialogs share the same stylesheets, so they follow the theme too.
 */
public enum Theme {
    LIGHT("Light", "theme-light.css"),
    DARK("Dark", "theme-dark.css");

    private final String label;
    private final String file;

    Theme(String label, String file) {
        this.label = label;
        this.file = file;
    }

    public String label() {
        return label;
    }

    public Theme toggled() {
        return this == LIGHT ? DARK : LIGHT;
    }

    /** Base stylesheet followed by this theme's colour variables. */
    public String[] stylesheets() {
        return new String[]{resource("app.css"), resource(file)};
    }

    public void applyTo(Scene scene) {
        scene.getStylesheets().setAll(stylesheets());
    }

    private static String resource(String name) {
        URL url = Theme.class.getResource(name);
        return Objects.requireNonNull(url, "Missing stylesheet " + name).toExternalForm();
    }

    @Override
    public String toString() {
        return label;
    }
}
