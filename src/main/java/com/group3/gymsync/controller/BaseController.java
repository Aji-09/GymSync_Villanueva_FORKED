package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Admin;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;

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

    protected static void showAlert(Alert.AlertType type, String title, String header, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    protected static boolean confirmAction(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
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
