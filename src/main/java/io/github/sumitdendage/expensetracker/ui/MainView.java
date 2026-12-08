package io.github.sumitdendage.expensetracker.ui;

import io.github.sumitdendage.expensetracker.model.Account;
import io.github.sumitdendage.expensetracker.service.Ledger;
import io.github.sumitdendage.expensetracker.ui.components.Card;
import io.github.sumitdendage.expensetracker.ui.components.Icon;
import io.github.sumitdendage.expensetracker.ui.components.Icons;
import io.github.sumitdendage.expensetracker.ui.components.Toaster;
import io.github.sumitdendage.expensetracker.ui.views.AccountsView;
import io.github.sumitdendage.expensetracker.ui.views.AnalyticsView;
import io.github.sumitdendage.expensetracker.ui.views.DashboardView;
import io.github.sumitdendage.expensetracker.ui.views.PageView;
import io.github.sumitdendage.expensetracker.ui.views.SettingsView;
import io.github.sumitdendage.expensetracker.ui.views.TransactionsView;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.collections.ObservableMap;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The window layout: sidebar navigation on the left, a header with the page title, account switcher and
 * "New transaction" button, the current page below it, and a toast layer on top.
 */
public final class MainView extends StackPane implements Navigator {

    private final AppContext ctx;
    private final StackPane content = new StackPane();
    private final Label title = new Label();
    private final Label subtitle = new Label();
    private final ComboBox<Choice<Account>> scopeBox = new ComboBox<>();
    private final ToggleGroup navGroup = new ToggleGroup();
    private final Map<Page, ToggleButton> navButtons = new EnumMap<>(Page.class);
    private final Map<Page, PageView> pages = new EnumMap<>(Page.class);
    private final Button themeButton = new Button();

    private Page current;
    private boolean refreshQueued;
    private boolean syncingScope;

    public MainView(AppContext ctx) {
        this.ctx = ctx;
        getStyleClass().add("app-root");

        Toaster toaster = new Toaster();
        ctx.attach(toaster, this);
        ctx.ledger().setOnSaveError(error ->
                toaster.show(Toaster.Kind.ERROR, "Couldn't save your changes: " + error.getMessage()));

        content.getStyleClass().add("content");
        VBox main = new VBox(header(), content);
        VBox.setVgrow(content, Priority.ALWAYS);
        BorderPane shell = new BorderPane(main);
        shell.setLeft(sidebar());
        getChildren().addAll(shell, toaster.node());

        Ledger ledger = ctx.ledger();
        InvalidationListener dataChanged = obs -> scheduleRefresh();
        ledger.transactions().addListener(dataChanged);
        ledger.accounts().addListener(dataChanged);
        ledger.accounts().addListener((InvalidationListener) obs -> rebuildScopeChoices());
        ledger.scopeProperty().addListener(obs -> {
            selectScopeChoice();
            scheduleRefresh();
        });
        ctx.settings().currencyProperty().addListener(dataChanged);
        ctx.settings().themeProperty().addListener(obs -> updateThemeButton());
        scopeBox.valueProperty().addListener((obs, old, choice) -> {
            if (!syncingScope && choice != null) {
                ledger.scopeProperty().set(choice.value());
            }
        });
        rebuildScopeChoices();
        updateThemeButton();

        sceneProperty().addListener((obs, old, scene) -> {
            if (scene != null) {
                installShortcuts(scene);
            }
        });
        go(Page.DASHBOARD);
    }

    public AppContext context() {
        return ctx;
    }

    // ------------------------------------------------------------------ navigation

    @Override
    public void go(Page page) {
        PageView view = pages.computeIfAbsent(page, this::createPage);
        view.refresh();
        navButtons.get(page).setSelected(true);
        title.setText(page.title());
        subtitle.setText(view.subtitle());
        if (page == current) {
            return;
        }
        current = page;
        content.getChildren().setAll(view);
        animateIn(view);
    }

    @Override
    public void searchTransactions() {
        go(Page.TRANSACTIONS);
        ((TransactionsView) pages.get(Page.TRANSACTIONS)).focusSearch();
    }

    private PageView createPage(Page page) {
        return switch (page) {
            case DASHBOARD -> new DashboardView(ctx);
            case TRANSACTIONS -> new TransactionsView(ctx);
            case ANALYTICS -> new AnalyticsView(ctx);
            case ACCOUNTS -> new AccountsView(ctx);
            case SETTINGS -> new SettingsView(ctx);
        };
    }

    private static void animateIn(Node view) {
        view.setOpacity(0);
        view.setTranslateY(12);
        FadeTransition fade = new FadeTransition(Duration.millis(220), view);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(280), view);
        slide.setToY(0);
        slide.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(fade, slide).play();
    }

    /** Coalesces many quick changes (e.g. a reload) into one redraw of the visible page. */
    private void scheduleRefresh() {
        if (refreshQueued) {
            return;
        }
        refreshQueued = true;
        Platform.runLater(() -> {
            refreshQueued = false;
            if (current != null) {
                PageView view = pages.get(current);
                view.refresh();
                subtitle.setText(view.subtitle());
            }
        });
    }

    // ------------------------------------------------------------------ layout

    private Node sidebar() {
        StackPane logo = new StackPane(Icons.of(Icon.WALLET, 22));
        logo.getStyleClass().add("brand-logo");
        Label name = new Label("Expense Tracker");
        name.getStyleClass().add("brand-title");
        Label tagline = new Label("Daily money manager");
        tagline.getStyleClass().add("brand-subtitle");
        HBox brand = new HBox(12, logo, new VBox(1, name, tagline));
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand");

        Label menu = new Label("MENU");
        menu.getStyleClass().add("nav-section");

        VBox nav = new VBox(4);
        for (Page page : Page.values()) {
            ToggleButton button = new ToggleButton(page.title(), Icons.of(page.icon(), 20));
            button.getStyleClass().add("nav-button");
            button.setToggleGroup(navGroup);
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(e -> go(page));
            button.setAccessibleHelp(Shortcuts.page(page).getDisplayText());
            navButtons.put(page, button);
            nav.getChildren().add(button);
        }

        themeButton.getStyleClass().addAll("nav-button", "theme-button");
        themeButton.setMaxWidth(Double.MAX_VALUE);
        themeButton.setOnAction(e -> toggleTheme());

        Label saved = new Label("Saved on this computer", Icons.of(Icon.CHECK_CIRCLE, 14));
        saved.getStyleClass().add("sidebar-footer");

        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);
        VBox sidebar = new VBox(4, brand, menu, nav, grow, themeButton, saved);
        sidebar.getStyleClass().add("sidebar");
        return sidebar;
    }

    private Node header() {
        title.getStyleClass().add("page-title");
        subtitle.getStyleClass().add("page-subtitle");
        VBox titles = new VBox(2, title, subtitle);

        scopeBox.getStyleClass().add("scope-box");
        scopeBox.setButtonCell(scopeCell(true));
        scopeBox.setCellFactory(list -> scopeCell(false));
        scopeBox.setPrefWidth(250);

        Button add = new Button("New transaction", Icons.of(Icon.ADD, 18));
        add.getStyleClass().add("primary");
        add.setOnAction(e -> ctx.actions().newTransaction());
        add.setAccessibleHelp(Shortcuts.NEW_TRANSACTION.getDisplayText());

        HBox header = new HBox(14, titles, Card.spacer(), scopeBox, add);
        header.getStyleClass().add("header");
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private static ListCell<Choice<Account>> scopeCell(boolean button) {
        return new ListCell<>() {
            @Override
            protected void updateItem(Choice<Account> item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                setText(item.label());
                setGraphic(button ? Icons.of(item.isAll() ? Icon.WALLET : Icon.BANK, 18) : null);
            }
        };
    }

    private void rebuildScopeChoices() {
        List<Choice<Account>> choices = new ArrayList<>();
        choices.add(Choice.all("All accounts"));
        for (Account account : ctx.ledger().accounts()) {
            choices.add(new Choice<>(account, account.owner() + "  ·  " + account.maskedNumber()));
        }
        syncingScope = true;
        scopeBox.getItems().setAll(choices);
        syncingScope = false;
        selectScopeChoice();
    }

    private void selectScopeChoice() {
        Account scope = ctx.ledger().scopeProperty().get();
        syncingScope = true;
        scopeBox.getItems().stream()
                .filter(choice -> Objects.equals(choice.value(), scope))
                .findFirst()
                .ifPresentOrElse(scopeBox::setValue, () -> scopeBox.getSelectionModel().selectFirst());
        syncingScope = false;
    }

    // ------------------------------------------------------------------ theme and shortcuts

    private void toggleTheme() {
        ctx.settings().themeProperty().set(ctx.settings().theme().toggled());
    }

    private void updateThemeButton() {
        boolean dark = ctx.settings().theme() == Theme.DARK;
        themeButton.setText(dark ? "Light mode" : "Dark mode");
        themeButton.setGraphic(Icons.of(dark ? Icon.SUN : Icon.MOON, 20));
    }

    private void installShortcuts(Scene scene) {
        ObservableMap<KeyCombination, Runnable> keys = scene.getAccelerators();
        keys.put(Shortcuts.NEW_TRANSACTION, ctx.actions()::newTransaction);
        keys.put(Shortcuts.SEARCH, this::searchTransactions);
        keys.put(Shortcuts.TOGGLE_THEME, this::toggleTheme);
        keys.put(Shortcuts.EXPORT, () -> {
            go(Page.TRANSACTIONS);
            ((TransactionsView) pages.get(Page.TRANSACTIONS)).export();
        });
        for (Page page : Page.values()) {
            keys.put(Shortcuts.page(page), () -> go(page));
        }
    }
}
