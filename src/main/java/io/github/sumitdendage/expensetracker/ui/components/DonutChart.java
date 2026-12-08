package io.github.sumitdendage.expensetracker.ui.components;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.util.List;

/**
 * A ring chart with a total in the middle and a legend beside it. Built on {@link PieChart} with a
 * hole on top; slices take their own colours (e.g. category colours) instead of the chart palette.
 */
public final class DonutChart extends HBox {

    /** One slice. {@code color} is any CSS colour. */
    public record Slice(String label, double value, String color, String valueText, String shareText) {
    }

    private final PieChart pie = new PieChart();
    private final Label centerValue = new Label();
    private final Label centerCaption = new Label();
    private final VBox legend = new VBox(10);

    public DonutChart(double size) {
        getStyleClass().add("donut");
        setSpacing(22);
        setAlignment(Pos.CENTER_LEFT);

        pie.setLabelsVisible(false);
        pie.setLegendVisible(false);
        pie.setAnimated(false);
        pie.setStartAngle(90);
        pie.setClockwise(true);
        pie.setMinSize(size, size);
        pie.setPrefSize(size, size);
        pie.setMaxSize(size, size);

        Circle hole = new Circle(size / 2 * 0.66);
        hole.getStyleClass().add("donut-hole");
        hole.setMouseTransparent(true);

        centerValue.getStyleClass().add("donut-value");
        centerCaption.getStyleClass().add("donut-caption");
        VBox center = new VBox(0, centerValue, centerCaption);
        center.setAlignment(Pos.CENTER);
        center.setMouseTransparent(true);
        center.setMaxSize(size * 0.6, size * 0.6);

        StackPane ring = new StackPane(pie, hole, center);
        ring.setMinSize(size, size);
        ring.setMaxSize(size, size);

        legend.setAlignment(Pos.CENTER_LEFT);
        legend.setMinWidth(0);
        HBox.setHgrow(legend, Priority.ALWAYS);
        getChildren().addAll(ring, legend);
    }

    public void setData(List<Slice> slices, String value, String caption, String emptyMessage) {
        centerValue.setText(value);
        centerCaption.setText(caption);

        ObservableList<PieChart.Data> data = FXCollections.observableArrayList();
        if (slices.isEmpty()) {
            data.add(new PieChart.Data("", 1));
        } else {
            slices.forEach(s -> data.add(new PieChart.Data(s.label(), s.value())));
        }
        pie.setData(data);

        for (int i = 0; i < data.size(); i++) {
            Node node = data.get(i).getNode();
            if (node == null) {
                continue;
            }
            if (slices.isEmpty()) {
                node.setStyle("-fx-pie-color: -c-track;");
            } else {
                Slice slice = slices.get(i);
                node.setStyle("-fx-pie-color: " + slice.color() + ";");
                Tooltip tip = new Tooltip(slice.label() + "\n" + slice.valueText() + "  ·  " + slice.shareText());
                tip.setShowDelay(Duration.millis(100));
                Tooltip.install(node, tip);
            }
        }

        legend.getChildren().clear();
        if (slices.isEmpty()) {
            Label empty = new Label(emptyMessage);
            empty.getStyleClass().add("muted");
            empty.setWrapText(true);
            legend.getChildren().add(empty);
        } else {
            slices.forEach(s -> legend.getChildren().add(legendRow(s)));
        }
    }

    private static Node legendRow(Slice slice) {
        Circle dot = new Circle(5);
        dot.setStyle("-fx-fill: " + slice.color() + ";");
        Label name = new Label(slice.label());
        name.getStyleClass().add("legend-name");
        name.setTextOverrun(OverrunStyle.ELLIPSIS);
        name.setMinWidth(40);
        Label share = new Label(slice.shareText());
        share.getStyleClass().add("legend-share");
        share.setMinWidth(USE_PREF_SIZE);
        Label value = new Label(slice.valueText());
        value.getStyleClass().add("legend-value");
        value.setMinWidth(USE_PREF_SIZE);
        HBox row = new HBox(10, dot, name, Card.spacer(), share, value);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
