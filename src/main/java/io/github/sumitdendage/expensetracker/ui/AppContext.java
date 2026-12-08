package io.github.sumitdendage.expensetracker.ui;

import io.github.sumitdendage.expensetracker.service.Ledger;
import io.github.sumitdendage.expensetracker.ui.components.Toaster;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.stage.Stage;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

/** Everything a page needs: the data, preferences, the window, notifications, navigation and actions. */
public final class AppContext {

    private final Ledger ledger;
    private final Settings settings;
    private final Stage stage;
    private final Clock clock;
    private final Actions actions;
    private Toaster toaster;
    private Navigator navigator;

    public AppContext(Ledger ledger, Settings settings, Stage stage, Clock clock) {
        this.ledger = Objects.requireNonNull(ledger);
        this.settings = Objects.requireNonNull(settings);
        this.stage = Objects.requireNonNull(stage);
        this.clock = Objects.requireNonNull(clock);
        this.actions = new Actions(this);
    }

    /** Called once by the main window when it has built its toast layer and navigation. */
    void attach(Toaster toaster, Navigator navigator) {
        this.toaster = toaster;
        this.navigator = navigator;
    }

    public Ledger ledger() {
        return ledger;
    }

    public Settings settings() {
        return settings;
    }

    public Stage stage() {
        return stage;
    }

    public Actions actions() {
        return actions;
    }

    public Toaster toaster() {
        return toaster;
    }

    public Navigator navigator() {
        return navigator;
    }

    /** The formatter for the currency chosen in Settings. */
    public MoneyFormat money() {
        return settings.currency().format();
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    /** Makes a dialog belong to the main window and use the current theme. */
    public <D extends Dialog<?>> D prepare(D dialog) {
        dialog.initOwner(stage);
        DialogPane pane = dialog.getDialogPane();
        pane.getStylesheets().setAll(settings.theme().stylesheets());
        pane.getStyleClass().add("app-dialog");
        return dialog;
    }
}
