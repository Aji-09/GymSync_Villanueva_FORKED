package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Admin;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Base class for JavaFX controllers providing shared {@link AppContext} access,
 * view navigation, and null-safe FXML UI helper methods.
 */
public abstract class BaseController {
    private static final DateTimeFormatter TOPBAR_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    protected final AppContext appContext;
    protected ViewNavigator navigator;

    @FXML
    protected Label welcomeLabel;
    @FXML
    protected Label topbarDateLabel;

    protected BaseController(AppContext appContext) {
        this.appContext = Objects.requireNonNull(appContext, "appContext");
    }

    public AppContext getAppContext() {
        return appContext;
    }

    public void setNavigator(ViewNavigator navigator) {
        this.navigator = navigator;
    }

    protected void navigate(ViewRoute route) {
        if (navigator != null && route != null) {
            navigator.navigateTo(route);
        }
    }

    @FXML
    public void handleNavDashboard() {
        navigate(ViewRoute.DASHBOARD);
    }

    @FXML
    public void handleNavMembers() {
        navigate(ViewRoute.MEMBERS);
    }

    @FXML
    public void handleNavMemberships() {
        navigate(ViewRoute.MEMBERSHIPS);
    }

    @FXML
    public void handleNavPayments() {
        navigate(ViewRoute.PAYMENTS);
    }

    @FXML
    public void handleNavAttendance() {
        navigate(ViewRoute.ATTENDANCE);
    }

    @FXML
    public void handleNavReports() {
        navigate(ViewRoute.REPORTS);
    }

    @FXML
    public void handleNavRecordList() {
        navigate(ViewRoute.RECORD_LIST);
    }

    protected void populateTopBarContext() {
        Admin currentAdmin = appContext.getCurrentAdmin();
        setLabel(welcomeLabel, currentAdmin != null
                ? "Welcome, " + currentAdmin.getUsername()
                : "Welcome");
        setLabel(topbarDateLabel, LocalDate.now().format(TOPBAR_DATE_FORMAT));
    }

    @FXML
    public void handleQuickCheckIn() {
        navigate(ViewRoute.ATTENDANCE);
    }

    @FXML
    public void handleMainMenu() {
        navigate(ViewRoute.DASHBOARD);
    }

    @FXML
    public void handleLogout() {
        appContext.clearSession();
        navigate(ViewRoute.LOGIN);
    }

    protected static String readText(TextInputControl control) {
        return control != null && control.getText() != null ? control.getText().trim() : "";
    }

    protected static void setText(TextInputControl control, String value) {
        if (control != null) {
            control.setText(value != null ? value : "");
        }
    }

    protected static void setLabel(Label label, String text) {
        if (label != null) {
            label.setText(text != null ? text : "");
        }
    }

    protected static void showError(Label feedbackLabel, Exception error) {
        if (feedbackLabel != null) {
            feedbackLabel.setStyle("-fx-text-fill: #ef5350;");
            feedbackLabel.setText(error.getMessage() != null ? error.getMessage() : "An unexpected error occurred.");
        }
    }

    protected static void showInfo(Label feedbackLabel, String message) {
        if (feedbackLabel != null) {
            feedbackLabel.setStyle("-fx-text-fill: #66bb6a;");
            feedbackLabel.setText(message != null ? message : "");
        }
    }

    /**
     * Applies GymSync's dark-theme dialog stylesheet, custom close-only title bar, and button styling
     * to a {@link Dialog} or {@link Alert}.
     */
    public static <T extends Dialog<?>> T styleDialog(T dialog) {
        if (dialog == null) {
            return null;
        }
        if (!dialog.isShowing()) {
            try {
                dialog.initStyle(StageStyle.UNDECORATED);
            } catch (IllegalStateException ignored) {
            }
        }
        DialogPane pane = dialog.getDialogPane();
        if (!pane.getStyleClass().contains("gymsync-dialog")) {
            pane.getStyleClass().add("gymsync-dialog");
        }
        addStylesheetIfMissing(pane, "/css/window-chrome.css");
        addStylesheetIfMissing(pane, "/css/dialogs.css");

        if (pane.lookup("#dialogCloseButton") == null) {
            pane.setHeader(buildDialogHeader(dialog, pane));
        }

        for (ButtonType buttonType : pane.getButtonTypes()) {
            ButtonBar.ButtonData data = buttonType.getButtonData();
            if (data == ButtonBar.ButtonData.OK_DONE
                    || data == ButtonBar.ButtonData.YES
                    || data == ButtonBar.ButtonData.APPLY
                    || data == ButtonBar.ButtonData.FINISH) {
                Node button = pane.lookupButton(buttonType);
                if (button != null && !button.getStyleClass().contains("dialog-btn-primary")) {
                    button.getStyleClass().add("dialog-btn-primary");
                }
            }
        }
        return dialog;
    }

    private static void addStylesheetIfMissing(DialogPane pane, String resourcePath) {
        URL cssUrl = BaseController.class.getResource(resourcePath);
        if (cssUrl != null) {
            String css = cssUrl.toExternalForm();
            if (!pane.getStylesheets().contains(css)) {
                pane.getStylesheets().add(css);
            }
        }
    }

    private static VBox buildDialogHeader(Dialog<?> dialog, DialogPane pane) {
        Label brandLabel = new Label("prism fit");
        brandLabel.getStyleClass().add("window-brand");

        Label separatorLabel = new Label("·");
        separatorLabel.getStyleClass().add("window-separator");

        String initialTitle = dialog.getTitle();
        Label titleLabel = new Label(initialTitle != null && !initialTitle.isBlank() ? initialTitle : "GymSync");
        titleLabel.getStyleClass().add("window-title");
        dialog.titleProperty().addListener((obs, oldVal, newVal) ->
                titleLabel.setText(newVal != null && !newVal.isBlank() ? newVal : "GymSync"));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeButton = new Button("✕");
        closeButton.setId("dialogCloseButton");
        closeButton.setFocusTraversable(false);
        closeButton.getStyleClass().addAll("window-btn", "window-btn-close");
        closeButton.setTooltip(new Tooltip("Close"));
        closeButton.setOnAction(event -> closeDialogFromTitleBar(dialog, pane));

        HBox titleBar = new HBox(8, brandLabel, separatorLabel, titleLabel, spacer, closeButton);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.setMaxWidth(Double.MAX_VALUE);
        titleBar.getStyleClass().addAll("window-titlebar", "dialog-titlebar");
        configureDialogTitleBarDrag(titleBar, pane);

        VBox headerWrapper = new VBox(titleBar);
        headerWrapper.setMaxWidth(Double.MAX_VALUE);

        String headerText = pane.getHeaderText();
        Node graphic = pane.getGraphic();
        if (graphic != null) {
            pane.setGraphic(null);
        }
        if ((headerText != null && !headerText.isBlank()) || graphic != null) {
            HBox banner = new HBox(12);
            banner.setAlignment(Pos.CENTER_LEFT);
            banner.getStyleClass().add("dialog-header-banner");
            if (headerText != null && !headerText.isBlank()) {
                Label headerLabel = new Label(headerText);
                headerLabel.setWrapText(true);
                headerLabel.getStyleClass().add("dialog-header-title");
                HBox.setHgrow(headerLabel, Priority.ALWAYS);
                banner.getChildren().add(headerLabel);
            } else {
                Region bannerSpacer = new Region();
                HBox.setHgrow(bannerSpacer, Priority.ALWAYS);
                banner.getChildren().add(bannerSpacer);
            }
            if (graphic != null) {
                banner.getChildren().add(graphic);
            }
            headerWrapper.getChildren().add(banner);
        }

        return headerWrapper;
    }

    private static void closeDialogFromTitleBar(Dialog<?> dialog, DialogPane pane) {
        ButtonType cancelType = pane.getButtonTypes().stream()
                .filter(bt -> bt.getButtonData().isCancelButton())
                .findFirst()
                .orElse(pane.getButtonTypes().size() == 1 ? pane.getButtonTypes().getFirst() : null);
        if (cancelType != null) {
            @SuppressWarnings("unchecked")
            Dialog<Object> rawDialog = (Dialog<Object>) dialog;
            rawDialog.setResult(cancelType);
        }
        dialog.close();
        if (pane.getScene() != null && pane.getScene().getWindow() != null) {
            pane.getScene().getWindow().hide();
        }
    }

    private static void configureDialogTitleBarDrag(HBox titleBar, DialogPane pane) {
        final double[] dragOffset = new double[2];
        titleBar.setOnMousePressed(event -> {
            Window window = pane.getScene() != null ? pane.getScene().getWindow() : null;
            if (window != null && event.getButton() == MouseButton.PRIMARY) {
                dragOffset[0] = event.getScreenX() - window.getX();
                dragOffset[1] = event.getScreenY() - window.getY();
            }
        });
        titleBar.setOnMouseDragged(event -> {
            Window window = pane.getScene() != null ? pane.getScene().getWindow() : null;
            if (window != null && event.getButton() == MouseButton.PRIMARY) {
                window.setX(event.getScreenX() - dragOffset[0]);
                window.setY(event.getScreenY() - dragOffset[1]);
            }
        });
    }

    protected static GridPane createDialogGrid(double labelColWidth) {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);
        grid.setPadding(new Insets(4, 0, 8, 0));

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(labelColWidth);
        labelCol.setPrefWidth(labelColWidth);

        ColumnConstraints inputCol = new ColumnConstraints();
        inputCol.setHgrow(Priority.ALWAYS);
        inputCol.setFillWidth(true);

        grid.getColumnConstraints().addAll(labelCol, inputCol);
        return grid;
    }

    protected static Label dialogFieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("dialog-field-label");
        return label;
    }

    protected static void showAlert(Alert.AlertType type, String title, String header, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        styleDialog(alert);
        alert.showAndWait();
    }

    protected static boolean confirmAction(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        styleDialog(alert);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    protected static int parseRequiredInt(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.", e);
        }
    }

    protected static int parseOptionalIntOrZero(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        return parseRequiredInt(text, fieldName);
    }
}
