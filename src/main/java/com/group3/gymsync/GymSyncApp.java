package com.group3.gymsync;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.controller.BaseController;
import com.group3.gymsync.controller.ViewRoute;
import com.group3.gymsync.model.Admin;
import com.group3.gymsync.model.ReportData;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.Optional;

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
            BaseController.styleDialog(alert);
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
            Object welcomeNode = loader.getNamespace().get("welcomeLabel");
            Label welcomeLabel = welcomeNode instanceof Label label ? label : null;

            applySceneRoot(root, route, welcomeLabel);
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("View Load Error");
            alert.setHeaderText("Unable to load " + route.getFxmlPath());
            alert.setContentText(e.getMessage());
            BaseController.styleDialog(alert);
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

        HBox header = new HBox(12, welcomeLabel);
        VBox root = new VBox(12, header, pendingLabel, dbLabel, summaryLabel, logoutButton);
        root.setPadding(new Insets(24));
        root.setAlignment(Pos.CENTER_LEFT);

        applySceneRoot(root, route, welcomeLabel);
    }

    /**
     * Reuses the primary scene and custom window chrome when navigating so window dimensions stay consistent across screens.
     */
    private void applySceneRoot(Parent root, ViewRoute route, Label welcomeLabel) {
        if (appContext.getCurrentAdmin() != null) {
            addSettingsButton(welcomeLabel);
        }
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

    private void addSettingsButton(Label welcomeLabel) {
        if (welcomeLabel == null
                || !(welcomeLabel.getParent() instanceof VBox userChip)
                || !(userChip.getParent() instanceof HBox topbar)) {
            return;
        }

        Button settingsButton = new Button("⚙ Settings");
        settingsButton.setId("settingsButton");
        settingsButton.setAccessibleText("Settings");
        settingsButton.setTooltip(new Tooltip("Change administrator password"));
        settingsButton.getStyleClass().addAll("btn-ghost", "settings-button");
        settingsButton.setOnAction(event -> showPasswordSettings());
        topbar.getChildren().add(topbar.getChildren().indexOf(userChip) + 1, settingsButton);
    }

    private void showPasswordSettings() {
        Admin admin = appContext.getCurrentAdmin();
        if (admin == null) {
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Settings");
        dialog.setHeaderText("Change administrator password");
        dialog.initOwner(primaryStage);

        ButtonType saveButtonType = new ButtonType("Save Password", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        PasswordField currentPasswordField = new PasswordField();
        currentPasswordField.setPromptText("Current password");
        PasswordField newPasswordField = new PasswordField();
        newPasswordField.setPromptText("New password");
        PasswordField confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Confirm new password");

        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(12);
        form.setPadding(new Insets(16, 22, 16, 22));
        form.add(passwordFieldLabel("Current password:"), 0, 0);
        form.add(currentPasswordField, 1, 0);
        form.add(passwordFieldLabel("New password:"), 0, 1);
        form.add(newPasswordField, 1, 1);
        form.add(passwordFieldLabel("Confirm password:"), 0, 2);
        form.add(confirmPasswordField, 1, 2);

        Label feedbackLabel = new Label();
        feedbackLabel.setWrapText(true);
        feedbackLabel.setStyle("-fx-text-fill: #ef5350;");
        form.add(feedbackLabel, 0, 3, 2, 1);

        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(480);
        BaseController.styleDialog(dialog);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            if (!newPasswordField.getText().equals(confirmPasswordField.getText())) {
                feedbackLabel.setText("New password and confirmation do not match.");
                event.consume();
                return;
            }
            try {
                appContext.getAuthenticationService().changePassword(
                        admin.getAdminId(), currentPasswordField.getText(), newPasswordField.getText());
            } catch (IllegalArgumentException | SQLException e) {
                feedbackLabel.setText(e.getMessage() != null ? e.getMessage() : "Unable to change password.");
                event.consume();
            }
        });

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == saveButtonType) {
            Alert confirmation = new Alert(Alert.AlertType.INFORMATION);
            confirmation.setTitle("Password Updated");
            confirmation.setHeaderText("Administrator password changed");
            confirmation.setContentText("Your new password is now active.");
            confirmation.initOwner(primaryStage);
            BaseController.styleDialog(confirmation);
            confirmation.showAndWait();
        }
    }

    private static Label passwordFieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("dialog-field-label");
        return label;
    }
}
