package io.github.sumitdendage.expensetracker.ui.components;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** A pill-shaped row of mutually exclusive options (like iOS's segmented control); one is always selected. */
public final class SegmentedControl<T> extends HBox {

    private final ToggleGroup group = new ToggleGroup();
    private final ObjectProperty<T> value = new SimpleObjectProperty<>(this, "value");

    public SegmentedControl(List<T> options, Function<T, String> label) {
        getStyleClass().add("segmented");
        setSpacing(2);
        setMaxWidth(USE_PREF_SIZE);
        for (T option : options) {
            ToggleButton button = new ToggleButton(label.apply(option));
            button.setUserData(option);
            button.setToggleGroup(group);
            getChildren().add(button);
        }
        group.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null) {
                // Clicking the selected option would clear the group; keep it selected instead.
                if (old != null) {
                    old.setSelected(true);
                }
                return;
            }
            @SuppressWarnings("unchecked")
            T option = (T) selected.getUserData();
            value.set(option);
        });
        value.addListener((obs, old, option) -> select(option));
        if (!options.isEmpty()) {
            value.set(options.get(0));
        }
    }

    /** Makes the control fill its container, with options sharing the width equally. */
    public SegmentedControl<T> stretch() {
        getStyleClass().add("stretch");
        setMaxWidth(Double.MAX_VALUE);
        getChildren().forEach(child -> {
            ((ToggleButton) child).setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(child, Priority.ALWAYS);
        });
        return this;
    }

    public ObjectProperty<T> valueProperty() {
        return value;
    }

    public T getValue() {
        return value.get();
    }

    public void setValue(T option) {
        value.set(option);
    }

    private void select(T option) {
        for (Toggle toggle : group.getToggles()) {
            if (Objects.equals(toggle.getUserData(), option)) {
                group.selectToggle(toggle);
                return;
            }
        }
    }
}
