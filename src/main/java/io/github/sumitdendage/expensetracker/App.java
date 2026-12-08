package io.github.sumitdendage.expensetracker;

import io.github.sumitdendage.expensetracker.data.TextFileStore;
import io.github.sumitdendage.expensetracker.service.Ledger;
import io.github.sumitdendage.expensetracker.ui.AppContext;
import io.github.sumitdendage.expensetracker.ui.MainView;
import io.github.sumitdendage.expensetracker.ui.Settings;
import io.github.sumitdendage.expensetracker.ui.components.Icon;
import io.github.sumitdendage.expensetracker.ui.dialogs.Dialogs;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Entry point. Data is read from and saved to the working directory, like the original app;
 * start with {@code -Dexpensetracker.dataDir=/some/folder} to keep it somewhere else.
 */
public final class App extends Application {

    public static final String TITLE = "Daily Expense Tracker";
    public static final String DATA_DIR_PROPERTY = "expensetracker.dataDir";

    private static final Logger LOG = Logger.getLogger(App.class.getName());

    private Ledger ledger;

    /** Called by the JavaFX launcher. */
    public App() {
        // nothing to set up before start()
    }

    @Override
    public void start(Stage stage) {
        Settings settings = Settings.load();
        Path dataDir = Path.of(System.getProperty(DATA_DIR_PROPERTY, System.getProperty("user.dir")));
        ledger = new Ledger(new TextFileStore(dataDir));
        IOException loadError = null;
        try {
            ledger.load();
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Could not load data from " + dataDir, e);
            loadError = e;
        }

        AppContext ctx = new AppContext(ledger, settings, stage, Clock.systemDefaultZone());
        MainView root = new MainView(ctx);

        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        Scene scene = new Scene(root, Math.min(1360, screen.getWidth() * 0.92), Math.min(880, screen.getHeight() * 0.92));
        settings.theme().applyTo(scene);
        settings.themeProperty().addListener((obs, old, theme) -> theme.applyTo(scene));

        stage.setTitle(TITLE);
        stage.getIcons().setAll(appIcons());
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();

        if (loadError != null) {
            String message = "Your data in " + dataDir + " could not be read: " + loadError.getMessage();
            Platform.runLater(() -> Dialogs.error(ctx, "Couldn't open your data", message));
        }
    }

    @Override
    public void stop() {
        if (ledger != null) {
            ledger.shutdown();
        }
    }

    /** The wallet logo on a violet gradient, rendered at the sizes operating systems ask for. */
    private static List<Image> appIcons() {
        return List.of(16, 32, 48, 64, 128, 256).stream().map(App::renderIcon).toList();
    }

    private static Image renderIcon(int size) {
        Rectangle background = new Rectangle(size, size);
        background.setArcWidth(size * 0.45);
        background.setArcHeight(size * 0.45);
        background.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#6366F1")), new Stop(1, Color.web("#A855F7"))));
        SVGPath wallet = new SVGPath();
        wallet.setContent(Icon.WALLET.path());
        wallet.setFill(Color.WHITE);
        wallet.setScaleX(size * 0.6 / 24);
        wallet.setScaleY(size * 0.6 / 24);
        StackPane pane = new StackPane(background, new Group(wallet));
        new Scene(pane, Color.TRANSPARENT);
        pane.applyCss();
        pane.layout();
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        return pane.snapshot(params, null);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
