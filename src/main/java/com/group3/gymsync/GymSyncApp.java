package com.group3.gymsync;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.controller.BaseController;
import com.group3.gymsync.controller.ViewRoute;
import com.group3.gymsync.model.Admin;
import com.group3.gymsync.model.ReportData;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;

/**
 * JavaFX application entry point wired to {@link AppContext} and FXML views.
 */
public class GymSyncApp extends Application {
    public static final double DEFAULT_WINDOW_WIDTH = 1280;
    public static final double DEFAULT_WINDOW_HEIGHT = 760;
    private static final double MIN_WINDOW_WIDTH = 800;
    private static final double MIN_WINDOW_HEIGHT = 600;

    private AppContext appContext;
    private SQLException initializationError;
    private Stage primaryStage;
    private WindowChrome windowChrome;


    @Override
    public void init() {
        try {
            this.appContext = AppContext.initialize();
        } catch (SQLException e) {
            this.initializationError = e;
        }
    }

    @Override
    public void start(Stage primaryStage) {
        if (initializationError != null) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("GymSync Startup Error");
            alert.setHeaderText("Failed to initialize database");
            alert.setContentText(initializationError.getMessage());
            alert.showAndWait();
            Platform.exit();
            return;
        }
        configurePrimaryStage(primaryStage, appContext);
        navigateTo(ViewRoute.LOGIN);
        primaryStage.show();
    }

    /**
     * Configures an undecorated primary stage with custom window controls, edge/corner resizing, and minimum dimensions.
     */
    public void configurePrimaryStage(Stage stage, AppContext context) {
        this.primaryStage = stage;
        this.appContext = context;
        if (!stage.isShowing() && stage.getStyle() != StageStyle.UNDECORATED) {
            stage.initStyle(StageStyle.UNDECORATED);
        }
        Rectangle2D visualBounds = Screen.getPrimary().getVisualBounds();
        double minWidth = Math.min(MIN_WINDOW_WIDTH, Math.max(420, visualBounds.getWidth() - 40));
        double minHeight = Math.min(MIN_WINDOW_HEIGHT, Math.max(340, visualBounds.getHeight() - 60));
        stage.setResizable(true);
        stage.setMinWidth(minWidth);
        stage.setMinHeight(minHeight);
        this.windowChrome = new WindowChrome(stage);
    }

    public void navigateTo(ViewRoute route) {
        URL fxmlResource = getClass().getResource(route.getFxmlPath());
        if (fxmlResource == null) {
            showPendingViewShell(route);
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(fxmlResource);
            loader.setControllerFactory(this::createController);
            Parent root = loader.load();

            applySceneRoot(root, route);
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("View Load Error");
            alert.setHeaderText("Unable to load " + route.getFxmlPath());
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private Object createController(Class<?> controllerType) {
        try {
            Object instance = controllerType.getConstructor(AppContext.class).newInstance(appContext);
            if (instance instanceof BaseController baseController) {
                baseController.setNavigator(this::navigateTo);
            }
            return instance;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to instantiate controller: " + controllerType.getName(), e);
        }
    }

    private void showPendingViewShell(ViewRoute route) {
        Admin admin = appContext.getCurrentAdmin();
        Label welcomeLabel = new Label(admin != null ? "Welcome, " + admin.getUsername() : "GymSync");
        welcomeLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        Label pendingLabel = new Label("FXML view not created yet: " + route.getFxmlPath());
        Label dbLabel = new Label("Database: " + appContext.getDatabaseConnection().getDatabasePath());

        Label summaryLabel = new Label();
        try {
            ReportData report = appContext.getReportService().generateReport();
            summaryLabel.setText(report.generateSummary());
        } catch (SQLException e) {
            summaryLabel.setText("Unable to load summary: " + e.getMessage());
        }
        summaryLabel.setWrapText(true);

        Button logoutButton = new Button("Sign Out");
        logoutButton.setOnAction(event -> {
            appContext.clearSession();
            navigateTo(ViewRoute.LOGIN);
        });

        VBox root = new VBox(12, welcomeLabel, pendingLabel, dbLabel, summaryLabel, logoutButton);
        root.setPadding(new Insets(24));
        root.setAlignment(Pos.CENTER_LEFT);

        applySceneRoot(root, route);
    }

    /**
     * Reuses the primary scene and custom window chrome when navigating so window dimensions stay consistent across screens.
     */
    private void applySceneRoot(Parent root, ViewRoute route) {
        primaryStage.setTitle(route.getWindowTitle());
        windowChrome.setContent(root, route.getWindowTitle());
        if (primaryStage.getScene() == null) {
            Rectangle2D visualBounds = Screen.getPrimary().getVisualBounds();
            double initialWidth = Math.min(DEFAULT_WINDOW_WIDTH, Math.max(primaryStage.getMinWidth(), visualBounds.getWidth() - 40));
            double initialHeight = Math.min(
                    DEFAULT_WINDOW_HEIGHT + WindowChrome.TITLE_BAR_HEIGHT,
                    Math.max(primaryStage.getMinHeight(), visualBounds.getHeight() - 20));
            Scene scene = new Scene(windowChrome, initialWidth, initialHeight);
            windowChrome.attachResizeHandlers(scene);
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
        }
    }
}
