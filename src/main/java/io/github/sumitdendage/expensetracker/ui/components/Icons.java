package io.github.sumitdendage.expensetracker.ui.components;

import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

/** Creates icon nodes. Their colour comes from CSS ({@code .icon-shape}) unless one is passed in. */
public final class Icons {

    private Icons() {
    }

    /** An icon of {@code size}×{@code size} pixels, coloured by the stylesheet. */
    public static StackPane of(Icon icon, double size) {
        return create(icon, size, null);
    }

    /** An icon in a fixed colour, e.g. a category colour. */
    public static StackPane of(Icon icon, double size, String color) {
        return create(icon, size, color);
    }

    private static StackPane create(Icon icon, double size, String color) {
        SVGPath path = new SVGPath();
        path.setContent(icon.path());
        path.getStyleClass().add("icon-shape");
        if (color != null) {
            path.setStyle("-fx-fill: " + color + ";");
        }
        double scale = size / 24.0;
        path.setScaleX(scale);
        path.setScaleY(scale);

        StackPane box = new StackPane(new Group(path));
        box.getStyleClass().add("icon");
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.setMouseTransparent(true);
        return box;
    }

    /** A borderless square button showing only an icon, with a tooltip that doubles as its accessible name. */
    public static Button button(Icon icon, String tooltip) {
        Button button = new Button();
        button.setGraphic(of(icon, 18));
        button.getStyleClass().add("icon-button");
        button.setAccessibleText(tooltip);
        Tooltip tip = new Tooltip(tooltip);
        tip.setShowDelay(Duration.millis(300));
        button.setTooltip(tip);
        return button;
    }
}
