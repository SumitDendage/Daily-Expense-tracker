package io.github.sumitdendage.expensetracker.ui.views;

import io.github.sumitdendage.expensetracker.ui.MoneyFormat;
import io.github.sumitdendage.expensetracker.ui.components.CountUp;
import io.github.sumitdendage.expensetracker.ui.components.Icon;
import io.github.sumitdendage.expensetracker.ui.components.Icons;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import java.math.BigDecimal;

/** The gradient "total balance" card at the top of the dashboard. */
final class HeroCard extends StackPane {

    private final Label amount = new Label();
    private final Label detail = new Label();
    private final Label inflow = new Label();
    private final Label outflow = new Label();
    private final CountUp countUp = new CountUp(amount);

    HeroCard() {
        getStyleClass().add("hero-card");

        // Decorative translucent circles, clipped to the rounded card.
        Circle big = new Circle(110);
        big.getStyleClass().add("hero-bubble");
        big.setManaged(false);
        Circle small = new Circle(60);
        small.getStyleClass().add("hero-bubble");
        small.setManaged(false);
        widthProperty().addListener((obs, old, width) -> {
            big.setCenterX(width.doubleValue() - 30);
            small.setCenterX(width.doubleValue() - 150);
        });
        big.setCenterY(-20);
        small.setCenterY(150);
        Rectangle clip = new Rectangle();
        clip.setArcWidth(32);
        clip.setArcHeight(32);
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);

        StackPane icon = new StackPane(Icons.of(Icon.WALLET, 18));
        icon.getStyleClass().add("hero-icon");
        Label caption = new Label("Total balance");
        caption.getStyleClass().add("hero-caption");
        HBox header = new HBox(10, icon, caption);
        header.setAlignment(Pos.CENTER_LEFT);

        amount.getStyleClass().add("hero-amount");
        detail.getStyleClass().add("hero-detail");
        inflow.getStyleClass().add("hero-pill");
        inflow.setGraphic(Icons.of(Icon.ARROW_UP, 16));
        outflow.getStyleClass().add("hero-pill");
        outflow.setGraphic(Icons.of(Icon.ARROW_DOWN, 16));
        HBox pills = new HBox(8, inflow, outflow);

        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);
        VBox content = new VBox(8, header, amount, detail, grow, pills);
        content.setAlignment(Pos.TOP_LEFT);

        getChildren().addAll(big, small, content);
    }

    void update(BigDecimal balance, String scope, BigDecimal monthIncome, BigDecimal monthExpenses, MoneyFormat money) {
        countUp.animateTo(balance.doubleValue(), money::format, money.format(balance));
        detail.setText(scope);
        inflow.setText(money.format(monthIncome) + " in");
        outflow.setText(money.format(monthExpenses) + " out");
    }
}
