package controller;

import config.ApiConfig;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;

public abstract class BaseController {

    @FXML protected Button btnDashboard;
    @FXML protected Button btnEtudiants;
    @FXML protected Button btnEnseignants;
    @FXML protected Button btnCours;
    @FXML protected Button btnNotes;
    @FXML protected Button btnSalles;
    @FXML protected Button btnContacts;
    @FXML protected Button btnSessions;
    @FXML protected Button btnFormations;
    @FXML protected Button btnClasses;
    @FXML protected Button btnUsers;

    protected void applyRoleVisibility() {
        String role = ApiConfig.userRole;
        if (role == null) return;
        switch (role) {
            case "etudiant":
                hide(btnEtudiants, btnEnseignants, btnCours, btnNotes,
                     btnSalles, btnContacts, btnUsers);
                break;
            case "enseignant":
                hide(btnEtudiants, btnSalles, btnContacts, btnUsers);
                break;
            case "administratif":
                hide(btnEtudiants, btnEnseignants, btnCours, btnNotes, btnSalles, btnUsers);
                break;
            case "admin":
                break;
        }
    }

    private void hide(Button... buttons) {
        for (Button b : buttons)
            if (b != null) { b.setVisible(false); b.setManaged(false); }
    }

    // ── Navigation ────────────────────────────────────────────────────────────
    @FXML protected void goDashboard()   { nav("Dashboard.fxml",   "Tableau de bord"); }
    @FXML protected void goEtudiants()   { ApiConfig.resetFiltres(); nav("Etudiants.fxml",   "Etudiants"); }
    @FXML protected void goEnseignants() { nav("Enseignants.fxml", "Enseignants"); }
    @FXML protected void goCours()       { nav("Cours.fxml",       "Cours"); }
    @FXML protected void goNotes()       { nav("Notes.fxml",       "Notes"); }
    @FXML protected void goSalles()      { nav("Salles.fxml",      "Salles"); }
    @FXML protected void goContacts()    { nav("Contacts.fxml",    "Contacts"); }
    @FXML protected void goSessions()    { nav("Sessions.fxml",    "Sessions"); }
    @FXML protected void goFormations()  { nav("Formations.fxml",  "Formations"); }
    @FXML protected void goClasses()     { nav("Classes.fxml",     "Classes"); }
    @FXML protected void goUsers()       { nav("Users.fxml",       "Utilisateurs"); }

    @FXML
    protected void handleLogout() {
        ApiConfig.token = null; ApiConfig.userRole = null;
        ApiConfig.userNom = null; ApiConfig.resetFiltres();
        try { app.mainFX.showLogin(); } catch (Exception e) { e.printStackTrace(); }
    }

    protected void nav(String fxml, String titre) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/" + fxml));
            Parent root = loader.load();
            
            // Garder la taille actuelle de la fenêtre
            double w = app.mainFX.primaryStage.getWidth();
            double h = app.mainFX.primaryStage.getHeight();
            
            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/view/style.css").toExternalForm());
            app.mainFX.primaryStage.setTitle("ISIG Paris – " + titre);
            app.mainFX.primaryStage.setScene(scene);
            
            // Restaurer la taille
            app.mainFX.primaryStage.setWidth(w);
            app.mainFX.primaryStage.setHeight(h);
        } catch (Exception e) { e.printStackTrace(); }
    }

    protected void setStatus(Label lbl, String msg, boolean erreur) {
        if (lbl == null) return;
        lbl.setText(msg);
        lbl.setStyle(erreur ? "-fx-text-fill:#ef4444;" : "-fx-text-fill:#16a34a;");
    }

    protected boolean isAdmin()      { return "admin".equals(ApiConfig.userRole); }
    protected boolean isEnseignant() { return "enseignant".equals(ApiConfig.userRole); }
    protected boolean isEtudiant()   { return "etudiant".equals(ApiConfig.userRole); }

    protected void confirm(String msg, Runnable action) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.YES, ButtonType.NO);
        alert.setTitle("Confirmation");
        alert.showAndWait().ifPresent(r -> { if (r == ButtonType.YES) action.run(); });
    }
}
