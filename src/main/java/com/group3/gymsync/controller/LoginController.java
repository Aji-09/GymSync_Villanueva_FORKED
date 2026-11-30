package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Admin;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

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
    private Label errorLabel;
    @FXML
    private Button loginButton;

    public LoginController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        setLabel(errorLabel, "");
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
            Optional<Admin> admin = authenticate(readText(usernameField),
                    passwordField != null ? passwordField.getText() : "");
            if (admin.isPresent()) {
                setLabel(errorLabel, "");
                navigate(ViewRoute.DASHBOARD);
            } else {
                showError(errorLabel, new IllegalArgumentException("Invalid username or password."));
            }
        } catch (IllegalArgumentException | SQLException e) {
            showError(errorLabel, e);
        }
    }
}
