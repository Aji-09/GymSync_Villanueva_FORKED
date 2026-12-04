package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Admin;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;

import java.sql.SQLException;
import java.util.Optional;

/**
 * FXML-ready controller for admin authentication.
 */
public class LoginController extends BaseController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField visiblePasswordField;
    @FXML
    private Button togglePasswordBtn;
    @FXML
    private CheckBox rememberMeCheckBox;
    @FXML
    private Hyperlink createAccountLink;
    @FXML
    private Hyperlink forgotPasswordLink;
    @FXML
    private Hyperlink privacyPolicyLink;
    @FXML
    private Hyperlink termsLink;
    @FXML
    private Label errorLabel;
    @FXML
    private Button loginButton;
    @FXML
    private ImageView heroImageView;

    public LoginController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        if (errorLabel != null) {
            errorLabel.textProperty().addListener((obs, oldText, newText) -> {
                boolean hasText = newText != null && !newText.isBlank();
                errorLabel.setVisible(hasText);
                errorLabel.setManaged(hasText);
            });
            setLabel(errorLabel, "");
        }

        if (passwordField != null && visiblePasswordField != null) {
            visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        }

        if (togglePasswordBtn != null) {
            togglePasswordBtn.setOnAction(event -> togglePasswordVisibility());
        }

        if (createAccountLink != null) {
            createAccountLink.setOnAction(event -> handleCreateAccount());
        }

        if (forgotPasswordLink != null) {
            forgotPasswordLink.setOnAction(event -> showAlert(
                    Alert.AlertType.INFORMATION,
                    "Password Assistance",
                    "Contact an existing administrator",
                    "Ask a GymSync administrator to create a new admin account or reset credentials."
            ));
        }

        if (privacyPolicyLink != null) {
            privacyPolicyLink.setOnAction(event -> showAlert(
                    Alert.AlertType.INFORMATION,
                    "Privacy Policy",
                    "GymSync Local Data Policy",
                    "All member, membership, payment, and attendance records are stored locally in the active SQLite database."
            ));
        }

        if (termsLink != null) {
            termsLink.setOnAction(event -> showAlert(
                    Alert.AlertType.INFORMATION,
                    "Terms of Use",
                    "GymSync Operations Terms",
                    "Authorized administrators are responsible for verifying member access and safeguarding operational records."
            ));
        }

        if (usernameField != null && appContext.getRememberedUsername() != null) {
            usernameField.setText(appContext.getRememberedUsername());
            if (rememberMeCheckBox != null) {
                rememberMeCheckBox.setSelected(true);
            }
        }

        if (loginButton != null) {
            loginButton.setDefaultButton(true);
        }

    }

    public Optional<Admin> authenticate(String username, String password) throws SQLException {
        Optional<Admin> admin = appContext.getAuthenticationService().login(username, password);
        admin.ifPresent(appContext::setCurrentAdmin);
        return admin;

    }

    @FXML
    public void handleLogin() {
        try {
            String username = readText(usernameField);
            String password = passwordField != null ? passwordField.getText() : readText(visiblePasswordField);

            Optional<Admin> admin = authenticate(username, password);

            if (admin.isPresent()) {
                if (rememberMeCheckBox != null && rememberMeCheckBox.isSelected()) {
                    appContext.setRememberedUsername(admin.get().getUsername());
                } else {
                    appContext.setRememberedUsername(null);
                }
                setLabel(errorLabel, "");
                navigate(ViewRoute.DASHBOARD);
            } else {
                showError(errorLabel, new IllegalArgumentException("Invalid username or password."));
            }
        } catch (IllegalArgumentException | SQLException e) {
            showError(errorLabel, e);
        }
    }

    private void togglePasswordVisibility() {
        if (passwordField == null || visiblePasswordField == null) {
            return;
        }
        boolean showPlain = !visiblePasswordField.isVisible();
        visiblePasswordField.setVisible(showPlain);
        visiblePasswordField.setManaged(showPlain);
        passwordField.setVisible(!showPlain);
        passwordField.setManaged(!showPlain);
        if (showPlain) {
            visiblePasswordField.requestFocus();
            visiblePasswordField.positionCaret(visiblePasswordField.getText().length());
        } else {
            passwordField.requestFocus();
            passwordField.positionCaret(passwordField.getText().length());
        }
    }

    private void handleCreateAccount() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Create Admin Account");
        dialog.setHeaderText("Register a new GymSync administrator");

        ButtonType createBtn = new ButtonType("Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createBtn, ButtonType.CANCEL);

        TextField newUsernameField = new TextField();
        newUsernameField.setPromptText("Username");
        PasswordField newPasswordField = new PasswordField();
        newPasswordField.setPromptText("Password");

        GridPane grid = createDialogGrid(96);
        grid.add(dialogFieldLabel("Username:"), 0, 0);
        grid.add(newUsernameField, 1, 0);
        grid.add(dialogFieldLabel("Password:"), 0, 1);
        grid.add(newPasswordField, 1, 1);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().setPrefWidth(400);
        styleDialog(dialog);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == createBtn) {
            try {
                Admin created = appContext.getAuthenticationService().createAdmin(
                        newUsernameField.getText(),
                        newPasswordField.getText()
                );
                setText(usernameField, created.getUsername());
                setText(passwordField, "");
                showInfo(errorLabel, "Created account '" + created.getUsername() + "'. You can log in now.");
            } catch (IllegalArgumentException | SQLException e) {
                showError(errorLabel, e);
            }
        }
    }
}
