package io.github.sumitdendage.expensetracker.ui;

import io.github.sumitdendage.expensetracker.ui.components.Icon;

/** The pages listed in the sidebar, in order. */
public enum Page {
    DASHBOARD("Dashboard", "Your money at a glance", Icon.DASHBOARD),
    TRANSACTIONS("Transactions", "Search, filter and manage every entry", Icon.RECEIPT),
    ANALYTICS("Analytics", "Where your money comes from and where it goes", Icon.PIE),
    ACCOUNTS("Accounts", "The accounts and wallets you track", Icon.CARD),
    SETTINGS("Settings", "Appearance, currency and data", Icon.SETTINGS);

    private final String title;
    private final String subtitle;
    private final Icon icon;

    Page(String title, String subtitle, Icon icon) {
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
    }

    public String title() {
        return title;
    }

    public String subtitle() {
        return subtitle;
    }

    public Icon icon() {
        return icon;
    }
}
