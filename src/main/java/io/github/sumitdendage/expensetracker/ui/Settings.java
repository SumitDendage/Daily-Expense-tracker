package io.github.sumitdendage.expensetracker.ui;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** User preferences (theme and currency), remembered between runs with {@link Preferences}. */
public final class Settings {

    private static final Logger LOG = Logger.getLogger(Settings.class.getName());
    private static final String NODE = "io/github/sumitdendage/expensetracker";
    private static final String THEME = "theme";
    private static final String CURRENCY = "currency";

    private final Preferences prefs;
    private final ObjectProperty<Theme> theme = new SimpleObjectProperty<>(this, "theme");
    private final ObjectProperty<CurrencyOption> currency = new SimpleObjectProperty<>(this, "currency");

    private Settings(Preferences prefs) {
        this.prefs = prefs;
        theme.set(parseTheme(read(THEME)));
        currency.set(CurrencyOption.fromCode(read(CURRENCY), CurrencyOption.systemDefault()));
        theme.addListener((obs, old, value) -> write(THEME, value.name()));
        currency.addListener((obs, old, value) -> write(CURRENCY, value.name()));
    }

    /** Loads saved preferences; falls back to defaults if the preference store is unavailable. */
    public static Settings load() {
        Preferences prefs = null;
        try {
            prefs = Preferences.userRoot().node(NODE);
        } catch (SecurityException | IllegalStateException e) {
            LOG.log(Level.WARNING, "Preferences are unavailable; settings will not be remembered", e);
        }
        return new Settings(prefs);
    }

    public ObjectProperty<Theme> themeProperty() {
        return theme;
    }

    public Theme theme() {
        return theme.get();
    }

    public ObjectProperty<CurrencyOption> currencyProperty() {
        return currency;
    }

    public CurrencyOption currency() {
        return currency.get();
    }

    private static Theme parseTheme(String value) {
        try {
            return value == null ? Theme.LIGHT : Theme.valueOf(value);
        } catch (IllegalArgumentException e) {
            return Theme.LIGHT;
        }
    }

    private String read(String key) {
        return prefs == null ? null : prefs.get(key, null);
    }

    private void write(String key, String value) {
        if (prefs == null) {
            return;
        }
        try {
            prefs.put(key, value);
            prefs.flush();
        } catch (BackingStoreException | IllegalStateException e) {
            LOG.log(Level.WARNING, "Could not save preference " + key, e);
        }
    }
}
