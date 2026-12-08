package io.github.sumitdendage.expensetracker.ui;

import io.github.sumitdendage.expensetracker.data.CsvExporter;
import io.github.sumitdendage.expensetracker.model.Account;
import io.github.sumitdendage.expensetracker.model.Transaction;
import io.github.sumitdendage.expensetracker.service.Ledger;
import io.github.sumitdendage.expensetracker.ui.components.Toaster.Kind;
import io.github.sumitdendage.expensetracker.ui.dialogs.AccountDialog;
import io.github.sumitdendage.expensetracker.ui.dialogs.Dialogs;
import io.github.sumitdendage.expensetracker.ui.dialogs.TransactionDialog;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;

/** User-level operations shared by several pages: they open dialogs, change the ledger and report back. */
public final class Actions {

    private final AppContext ctx;

    Actions(AppContext ctx) {
        this.ctx = ctx;
    }

    public void newTransaction() {
        Ledger ledger = ctx.ledger();
        if (ledger.accounts().isEmpty()) {
            ctx.toaster().show(Kind.INFO, "Add an account first — every transaction belongs to one.");
            newAccount();
            return;
        }
        new TransactionDialog(ctx, null).showAndWait().ifPresent(t -> guarded(() -> {
            ledger.add(t);
            ctx.toaster().show(Kind.SUCCESS, "Added “" + t.description() + "”  " + ctx.money().signed(t.amount()));
        }));
    }

    public void edit(Transaction transaction) {
        if (transaction == null) {
            return;
        }
        if (transaction.isReversal()) {
            ctx.toaster().show(Kind.INFO, "Reversal entries can't be edited. Delete it instead if it was a mistake.");
            return;
        }
        new TransactionDialog(ctx, transaction).showAndWait().ifPresent(t -> guarded(() -> {
            ctx.ledger().update(t);
            ctx.toaster().show(Kind.SUCCESS, "Saved changes to “" + t.description() + "”");
        }));
    }

    /** Deletes immediately and offers an undo, instead of asking "are you sure?". */
    public void delete(Transaction transaction) {
        if (transaction == null) {
            return;
        }
        Ledger ledger = ctx.ledger();
        int index = ledger.delete(transaction);
        if (index >= 0) {
            ctx.toaster().show(Kind.INFO, "Deleted “" + transaction.description() + "”", "Undo",
                    () -> ledger.restore(index, transaction));
        }
    }

    /** Adds a balancing "Canceled: …" entry dated today, as the original app did on right-click. */
    public void reverse(Transaction transaction) {
        if (transaction == null) {
            return;
        }
        Ledger ledger = ctx.ledger();
        if (transaction.isReversal() || ledger.isReversed(transaction)) {
            ctx.toaster().show(Kind.INFO, transaction.isReversal()
                    ? "This entry is itself a reversal."
                    : "This transaction was already reversed.");
            return;
        }
        String amount = ctx.money().signed(transaction.amount().negate());
        boolean confirmed = Dialogs.confirm(ctx, "Reverse this transaction?",
                "A balancing entry “" + Transaction.REVERSAL_PREFIX + transaction.description() + "” of "
                        + amount + " will be added today, cancelling it out.",
                "Reverse", false);
        if (confirmed) {
            guarded(() -> {
                ledger.reverse(transaction, ctx.today());
                ctx.toaster().show(Kind.SUCCESS, "Reversed “" + transaction.description() + "”");
            });
        }
    }

    public void newAccount() {
        new AccountDialog(ctx).showAndWait().ifPresent(draft -> guarded(() -> {
            Account account = ctx.ledger().addAccount(draft.number(), draft.owner());
            ctx.toaster().show(Kind.SUCCESS, "Added the account of " + account.owner());
        }));
    }

    public void deleteAccount(Account account) {
        int count = ctx.ledger().transactionsOf(account).size();
        String detail = count == 0
                ? "The account has no transactions."
                : "Its " + count + (count == 1 ? " transaction" : " transactions") + " will be deleted too. This can't be undone.";
        if (Dialogs.confirm(ctx, "Delete " + account.owner() + "'s account?", detail, "Delete account", true)) {
            ctx.ledger().removeAccount(account);
            ctx.toaster().show(Kind.INFO, "Deleted the account of " + account.owner());
        }
    }

    /** Focuses the app on one account and shows its dashboard. */
    public void openAccount(Account account) {
        ctx.ledger().scopeProperty().set(account);
        ctx.navigator().go(Page.DASHBOARD);
    }

    public void export(List<Transaction> rows) {
        if (rows.isEmpty()) {
            ctx.toaster().show(Kind.INFO, "There are no transactions to export.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export transactions");
        chooser.setInitialFileName("transactions-" + ctx.today() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File file = chooser.showSaveDialog(ctx.stage());
        if (file == null) {
            return;
        }
        try {
            CsvExporter.write(file.toPath(), rows,
                    number -> ctx.ledger().findAccount(number).map(Account::owner).orElse(""));
            ctx.toaster().show(Kind.SUCCESS, "Exported " + rows.size() + " transactions to " + file.getName());
        } catch (IOException e) {
            ctx.toaster().show(Kind.ERROR, "Export failed: " + e.getMessage());
        }
    }

    private void guarded(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException e) {
            ctx.toaster().show(Kind.ERROR, e.getMessage());
        }
    }
}
