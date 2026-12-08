package io.github.sumitdendage.expensetracker.ui.views;

import io.github.sumitdendage.expensetracker.model.Account;
import io.github.sumitdendage.expensetracker.model.Transaction;
import io.github.sumitdendage.expensetracker.service.Analytics;
import io.github.sumitdendage.expensetracker.service.Analytics.Summary;
import io.github.sumitdendage.expensetracker.ui.AppContext;
import io.github.sumitdendage.expensetracker.ui.MoneyFormat;
import io.github.sumitdendage.expensetracker.ui.Page;
import io.github.sumitdendage.expensetracker.ui.components.Card;
import io.github.sumitdendage.expensetracker.ui.components.Icon;
import io.github.sumitdendage.expensetracker.ui.components.Icons;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.YearMonth;
import java.util.List;

/** Accounts as payment-card style tiles with their balance; click one to focus the app on it. */
public final class AccountsView extends PageView {

    private static final int VARIANTS = 4;

    private final FlowPane tiles = new FlowPane(GAP, GAP);

    public AccountsView(AppContext ctx) {
        super(ctx, Page.ACCOUNTS);
        tiles.getStyleClass().add("account-tiles");
        VBox content = new VBox(GAP, tiles);
        content.setPadding(PAGE_PADDING);
        getChildren().setAll(scrollable(content));
    }

    @Override
    public String subtitle() {
        int count = ctx.ledger().accounts().size();
        if (count == 0) {
            return "Add the bank accounts and wallets you want to track";
        }
        return count + (count == 1 ? " account" : " accounts") + "  ·  total balance "
                + ctx.money().format(Analytics.balance(ctx.ledger().transactions()));
    }

    @Override
    public void refresh() {
        MoneyFormat money = ctx.money();
        List<Account> accounts = List.copyOf(ctx.ledger().accounts());
        tiles.getChildren().clear();
        for (int i = 0; i < accounts.size(); i++) {
            tiles.getChildren().add(accountTile(accounts.get(i), i, money));
        }
        tiles.getChildren().add(addTile());
    }

    private Node accountTile(Account account, int index, MoneyFormat money) {
        List<Transaction> txs = ctx.ledger().transactionsOf(account);
        YearMonth month = YearMonth.from(ctx.today());
        Summary thisMonth = Analytics.summarize(txs, d -> YearMonth.from(d).equals(month));

        StackPane chip = new StackPane(Icons.of(Icon.BANK, 20));
        chip.getStyleClass().add("bank-chip");
        Label owner = new Label(account.owner());
        owner.getStyleClass().add("bank-owner");
        Label count = new Label(txs.size() + (txs.size() == 1 ? " transaction" : " transactions"));
        count.getStyleClass().add("bank-count");
        Button delete = Icons.button(Icon.DELETE, "Delete account");
        delete.getStyleClass().add("bank-action");
        delete.setOnAction(e -> ctx.actions().deleteAccount(account));
        HBox top = new HBox(12, chip, new VBox(1, owner, count), Card.spacer(), delete);
        top.setAlignment(Pos.CENTER_LEFT);

        Label caption = new Label("BALANCE");
        caption.getStyleClass().add("bank-caption");
        Label balance = new Label(money.format(Analytics.balance(txs)));
        balance.getStyleClass().add("bank-balance");

        Label month1 = new Label("↑ " + money.format(thisMonth.income()));
        month1.getStyleClass().add("bank-pill");
        Label month2 = new Label("↓ " + money.format(thisMonth.expenses()));
        month2.getStyleClass().add("bank-pill");
        Label period = new Label("this month");
        period.getStyleClass().add("bank-count");
        HBox pills = new HBox(6, month1, month2, period);
        pills.setAlignment(Pos.CENTER_LEFT);

        Label number = new Label(account.groupedNumber());
        number.getStyleClass().add("bank-number");
        VBox.setMargin(number, new Insets(6, 0, 0, 0));

        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);
        VBox tile = new VBox(6, top, grow, caption, balance, pills, number);
        tile.getStyleClass().addAll("bank-card", "variant-" + index % VARIANTS);
        tile.setPrefSize(340, 210);
        tile.setMinSize(340, 210);
        tile.setOnMouseClicked(e -> {
            if (!isInside(e, delete)) {
                ctx.actions().openAccount(account);
            }
        });
        tile.setAccessibleText("Open " + account.owner() + "'s account");
        return tile;
    }

    private Node addTile() {
        StackPane plus = new StackPane(Icons.of(Icon.ADD, 26));
        plus.getStyleClass().add("add-icon");
        Label title = new Label("Add account");
        title.getStyleClass().add("add-title");
        Label hint = new Label("Track another bank account or wallet");
        hint.getStyleClass().add("muted");
        VBox tile = new VBox(10, plus, title, hint);
        tile.getStyleClass().add("add-card");
        tile.setAlignment(Pos.CENTER);
        tile.setPrefSize(340, 210);
        tile.setMinSize(340, 210);
        tile.setOnMouseClicked(e -> ctx.actions().newAccount());
        return tile;
    }

    private static boolean isInside(MouseEvent event, Node node) {
        Node target = event.getPickResult().getIntersectedNode();
        while (target != null) {
            if (target == node) {
                return true;
            }
            target = target.getParent();
        }
        return false;
    }
}
