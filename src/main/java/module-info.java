/**
 * Daily Expense Tracker: a JavaFX desktop app for tracking income and expenses across accounts.
 */
module io.github.sumitdendage.expensetracker {
    // transitive: the exported App class is a javafx.application.Application
    requires transitive javafx.controls;
    requires java.logging;
    requires java.prefs;

    exports io.github.sumitdendage.expensetracker;
}
