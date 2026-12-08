package io.github.sumitdendage.expensetracker.ui;

import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;

import java.util.ArrayList;
import java.util.List;

/** Keyboard shortcuts. "Shortcut" is Ctrl on Windows and Linux and Cmd on macOS. */
public final class Shortcuts {

    public static final KeyCombination NEW_TRANSACTION = shortcut(KeyCode.N);
    public static final KeyCombination SEARCH = shortcut(KeyCode.F);
    public static final KeyCombination EXPORT = shortcut(KeyCode.E);
    public static final KeyCombination TOGGLE_THEME = shortcut(KeyCode.D);

    /** A key and what it does, for the list on the Settings page. */
    public record Entry(String keys, String action) {
    }

    private Shortcuts() {
    }

    /** Shortcut+1 for the first page, Shortcut+2 for the second, and so on. */
    public static KeyCombination page(Page page) {
        return shortcut(KeyCode.valueOf("DIGIT" + (page.ordinal() + 1)));
    }

    public static List<Entry> all() {
        List<Entry> entries = new ArrayList<>(List.of(
                new Entry(NEW_TRANSACTION.getDisplayText(), "New transaction"),
                new Entry(SEARCH.getDisplayText(), "Search transactions"),
                new Entry(EXPORT.getDisplayText(), "Export to CSV"),
                new Entry(TOGGLE_THEME.getDisplayText(), "Toggle dark mode")));
        for (Page page : Page.values()) {
            entries.add(new Entry(page(page).getDisplayText(), "Go to " + page.title()));
        }
        entries.add(new Entry("Enter", "Edit selected transaction"));
        entries.add(new Entry("Delete", "Delete selected (with undo)"));
        return entries;
    }

    private static KeyCombination shortcut(KeyCode code) {
        return new KeyCodeCombination(code, KeyCombination.SHORTCUT_DOWN);
    }
}
