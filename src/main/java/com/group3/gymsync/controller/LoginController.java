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
            // Show the label whenever it has text, hide it when empty.
            // This works with your existing setLabel/showError in BaseController.
            errorLabel.textProperty().addListener((obs, oldText, newText) -> {
                boolean hasText = newText != null && !newText.isBlank();
                errorLabel.setVisible(hasText);
                errorLabel.setManaged(hasText);
            });

            setLabel(errorLabel, "");
            loginButton.setDefaultButton(true);
        }

        public Optional<Admin> authenticate(String username, String password) throws SQLException {
            Optional<Admin> admin = appContext.getAuthenticationService().login(username, password);
            admin.ifPresent(appContext::setCurrentAdmin);
            return admin;
        }

        @FXML
        public void handleLogin() {
            System.out.println("handleLogin clicked");
            try {
                String username = readText(usernameField);
                String password = passwordField.getText();
                System.out.println("username = '" + username + "'");

                Optional<Admin> admin = authenticate(username, password);
                System.out.println("admin present = " + admin.isPresent());

                if (admin.isPresent()) {
                    setLabel(errorLabel, "");
                    navigate(ViewRoute.DASHBOARD);
                } else {
                    showError(errorLabel, new IllegalArgumentException("Invalid username or password."));
                }
            } catch (Exception e) {              // was: IllegalArgumentException | SQLException
                e.printStackTrace();             // full details in the console
                showError(errorLabel, e);
            }
        }}