package io.github.sumitdendage.expensetracker.ui.components;

import io.github.sumitdendage.expensetracker.model.Category;
import javafx.geometry.Insets;
import javafx.scene.control.ListCell;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.util.Locale;

/** Icons, colours and list cells for categories. */
public final class CategoryVisuals {

    private CategoryVisuals() {
    }

    public static Icon icon(Category category) {
        return switch (category) {
            case SALARY -> Icon.WORK;
            case FREELANCE -> Icon.LAPTOP;
            case INVESTMENTS -> Icon.SHOW_CHART;
            case GIFTS_REFUNDS -> Icon.GIFT;
            case OTHER_INCOME -> Icon.WALLET;
            case FOOD -> Icon.RESTAURANT;
            case TRANSPORT -> Icon.CAR;
            case HOUSING -> Icon.HOME;
            case BILLS -> Icon.BOLT;
            case SHOPPING -> Icon.CART;
            case HEALTH -> Icon.HEART;
            case ENTERTAINMENT -> Icon.MOVIE;
            case EDUCATION -> Icon.SCHOOL;
            case TRAVEL -> Icon.FLIGHT;
            case OTHER_EXPENSE -> Icon.MORE;
        };
    }

    /** The category colour with the given opacity, as a CSS colour. */
    public static String rgba(Category category, double alpha) {
        Color c = Color.web(category.color());
        return String.format(Locale.ROOT, "rgba(%d,%d,%d,%.2f)",
                Math.round(c.getRed() * 255), Math.round(c.getGreen() * 255), Math.round(c.getBlue() * 255), alpha);
    }

    /** A rounded tile with the category icon on a tint of its colour. */
    public static StackPane badge(Category category, double size) {
        StackPane badge = new StackPane(Icons.of(icon(category), Math.round(size * 0.52), category.color()));
        Color tint = Color.web(category.color(), 0.15);
        badge.setBackground(new Background(new BackgroundFill(tint, new CornerRadii(size * 0.3), Insets.EMPTY)));
        badge.setMinSize(size, size);
        badge.setPrefSize(size, size);
        badge.setMaxSize(size, size);
        badge.getStyleClass().add("category-badge");
        return badge;
    }

    /** A list cell showing a category with its badge, for combo boxes. */
    public static ListCell<Category> cell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Category item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.label());
                setGraphic(empty || item == null ? null : badge(item, 22));
            }
        };
    }
}
