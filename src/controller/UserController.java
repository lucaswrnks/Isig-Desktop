package controller;

import javafx.application.Platform;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.User;
import service.ApiService;

/**
 * MODIFICATIONS UserController :
 * 1. Formulaire de création d'utilisateur (admin uniquement)
 *    → champs username, email, password, nom, prenom, role (ComboBox)
 *    → appel POST /api/auth/register
 * 2. Badge couleur selon rôle dans la colonne Role
 * 3. Fix : applyRoleVisibility() pour masquer menus selon rôle
 */
public class UserController extends BaseController {

    @FXML private TableView<User>            table;
    @FXML private TableColumn<User,Integer>  colId;
    @FXML private TableColumn<User,String>   colUsername, colEmail, colNom, colPrenom, colRole, colStatus;
    @FXML private TextField  searchField;

    // Formulaire création (admin uniquement)
    @FXML private TextField          newUsernameField;
    @FXML private TextField          newEmailField;
    @FXML private PasswordField      newPasswordField;
    @FXML private TextField          newNomField;
    @FXML private TextField          newPrenomField;
    @FXML private ComboBox<String>   newRoleCombo;
    @FXML private Button             createUserBtn;

    // Détail sélection
    @FXML private Label detailUsername, detailEmail, detailNom, detailPrenom;
    @FXML private Label detailRole, detailStatus, detailPhone;
    @FXML private Label statusLabel;
    @FXML private Button deleteBtn;

    private final ObservableList<User> data    = FXCollections.observableArrayList();
    private FilteredList<User>         filtered;
    private User                       selection;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colPrenom.setCellValueFactory(new PropertyValueFactory<>("prenom"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        // MODIFICATION : Badge couleur selon rôle
        colRole.setCellFactory(col -> new TableCell<User, String>() {
            @Override protected void updateItem(String role, boolean empty) {
                super.updateItem(role, empty);
                if (role == null || empty) { setText(null); setStyle(""); return; }
                setText(role);
                switch (role) {
                    case "admin":         setStyle("-fx-text-fill:#7c3aed;-fx-font-weight:bold;"); break;
                    case "enseignant":    setStyle("-fx-text-fill:#0369a1;-fx-font-weight:bold;"); break;
                    case "etudiant":      setStyle("-fx-text-fill:#16a34a;-fx-font-weight:bold;"); break;
                    case "administratif": setStyle("-fx-text-fill:#d97706;-fx-font-weight:bold;"); break;
                    default:              setStyle(""); break;
                }
            }
        });

        // Couleur ligne selon statut
        table.setRowFactory(tv -> new TableRow<User>() {
            @Override protected void updateItem(User u, boolean empty) {
                super.updateItem(u, empty);
                if (u == null || empty) { setStyle(""); return; }
                if ("banned".equals(u.getStatus()))        setStyle("-fx-background-color:#fef2f2;");
                else if ("inactive".equals(u.getStatus())) setStyle("-fx-opacity:0.6;");
                else                                       setStyle("");
            }
        });

        filtered = new FilteredList<>(data, p -> true);
        table.setItems(filtered);

        searchField.textProperty().addListener((obs, o, n) -> {
            String q = n.toLowerCase();
            filtered.setPredicate(u ->
                (u.getUsername() != null && u.getUsername().toLowerCase().contains(q)) ||
                (u.getEmail()    != null && u.getEmail().toLowerCase().contains(q)) ||
                (u.getNom()      != null && u.getNom().toLowerCase().contains(q)) ||
                (u.getRole()     != null && u.getRole().toLowerCase().contains(q))
            );
        });

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, u) -> {
            selection = u;
            if (u != null) afficherDetail(u);
            if (deleteBtn != null) deleteBtn.setDisable(u == null);
        });

        if (deleteBtn != null) deleteBtn.setDisable(true);

        // MODIFICATION : remplir le ComboBox des rôles
        if (newRoleCombo != null) {
            newRoleCombo.setItems(FXCollections.observableArrayList(
                "etudiant", "enseignant", "administratif", "admin"
            ));
            newRoleCombo.setValue("etudiant");
        }

        applyRoleVisibility();
        charger();
    }

    private void charger() {
        setStatus(statusLabel, "Chargement...", false);
        new Thread(() -> {
            var liste = ApiService.getUsers();
            Platform.runLater(() -> {
                data.setAll(liste);
                setStatus(statusLabel, liste.size() + " utilisateur(s)", false);
            });
        }).start();
    }

    private void afficherDetail(User u) {
        if (detailUsername != null) detailUsername.setText(u.getUsername() != null ? u.getUsername() : "–");
        if (detailEmail    != null) detailEmail.setText(u.getEmail()       != null ? u.getEmail()    : "–");
        if (detailNom      != null) detailNom.setText(u.getNom()           != null ? u.getNom()      : "–");
        if (detailPrenom   != null) detailPrenom.setText(u.getPrenom()     != null ? u.getPrenom()   : "–");
        if (detailRole     != null) detailRole.setText(u.getRole()         != null ? u.getRole()     : "–");
        if (detailStatus   != null) detailStatus.setText(u.getStatus()     != null ? u.getStatus()   : "–");
        if (detailPhone    != null) detailPhone.setText(u.getPhone()       != null ? u.getPhone()    : "–");
    }

    /**
     * MODIFICATION : Créer un nouvel utilisateur (admin uniquement)
     */
    @FXML
    private void handleCreateUser() {
        if (!isAdmin()) return;

        String username = newUsernameField != null ? newUsernameField.getText().trim() : "";
        String email    = newEmailField    != null ? newEmailField.getText().trim()    : "";
        String password = newPasswordField != null ? newPasswordField.getText()        : "";
        String nom      = newNomField      != null ? newNomField.getText().trim()      : "";
        String prenom   = newPrenomField   != null ? newPrenomField.getText().trim()   : "";
        String role     = newRoleCombo     != null ? newRoleCombo.getValue()           : "etudiant";

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            setStatus(statusLabel, "Username, email et mot de passe obligatoires.", true); return;
        }

        if (createUserBtn != null) createUserBtn.setDisable(true);
        new Thread(() -> {
            boolean ok = ApiService.createUser(username, email, password, nom, prenom, role);
            Platform.runLater(() -> {
                if (createUserBtn != null) createUserBtn.setDisable(false);
                if (ok) {
                    setStatus(statusLabel, "Utilisateur '" + username + "' cree !", false);
                    viderFormCreation();
                    charger();
                } else {
                    setStatus(statusLabel, "Erreur creation (email ou username deja utilise ?).", true);
                }
            });
        }).start();
    }

    @FXML
    private void handleDelete() {
        if (!isAdmin() || selection == null) return;
        confirm("Supprimer l'utilisateur " + selection.getUsername() + " ?", () -> {
            int id = selection.getId();
            new Thread(() -> {
                boolean ok = ApiService.deleteUser(id);
                Platform.runLater(() -> {
                    if (ok) { setStatus(statusLabel, "Utilisateur supprime.", false); charger(); }
                    else      setStatus(statusLabel, "Erreur suppression.", true);
                });
            }).start();
        });
    }

    @FXML private void handleRefresh() { charger(); }

    private void viderFormCreation() {
        if (newUsernameField != null) newUsernameField.clear();
        if (newEmailField    != null) newEmailField.clear();
        if (newPasswordField != null) newPasswordField.clear();
        if (newNomField      != null) newNomField.clear();
        if (newPrenomField   != null) newPrenomField.clear();
        if (newRoleCombo     != null) newRoleCombo.setValue("etudiant");
    }
}
