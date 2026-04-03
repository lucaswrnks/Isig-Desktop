package controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import service.ApiService;

public class LoginController {

    @FXML private TextField     emailField;
    @FXML private PasswordField passwordField;
    @FXML private Button        loginBtn;
    @FXML private Label         errorLabel;
    @FXML private VBox          loadingBox;

    @FXML
    public void initialize() {
        errorLabel.setVisible(false);
        loadingBox.setVisible(false);
        passwordField.setOnAction(e -> handleLogin());
        emailField.setOnAction(e -> passwordField.requestFocus());
    }

    @FXML
    private void handleLogin() {
        String email    = emailField.getText().trim();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            showError("Veuillez remplir tous les champs."); return;
        }

        loginBtn.setDisable(true);
        loadingBox.setVisible(true);
        errorLabel.setVisible(false);

        new Thread(() -> {
            boolean ok = ApiService.login(email, password);
            Platform.runLater(() -> {
                loginBtn.setDisable(false);
                loadingBox.setVisible(false);
                if (ok) {
                    try { app.mainFX.showDashboard(); }
                    catch (Exception ex) {
                        showError("Erreur chargement tableau de bord.");
                        ex.printStackTrace();
                    }
                } else {
                    showError("Email ou mot de passe incorrect.");
                    passwordField.clear();
                }
            });
        }).start();
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        errorLabel.setVisible(true);
    }
}
