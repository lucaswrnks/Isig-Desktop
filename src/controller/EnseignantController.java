package controller;

import javafx.application.Platform;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.Enseignant;
import service.ApiService;

/**
 * MODIFICATIONS EnseignantController :
 * 1. applyRoleVisibility() : masque menus selon rôle
 * 2. Droits CRUD : boutons masqués si pas admin
 * 3. Fix PUT : id conservé dans selection avant envoi
 */
public class EnseignantController extends BaseController {

    @FXML private TableView<Enseignant>              table;
    @FXML private TableColumn<Enseignant,Integer>    colId;
    @FXML private TableColumn<Enseignant,String>     colNom, colPrenom, colEmail, colPhone, colAdresse;
    @FXML private TextField  searchField;
    @FXML private TextField  nomField, prenomField, emailField, phoneField, adresseField, dobField;
    @FXML private Label      statusLabel;
    @FXML private Button     saveBtn, deleteBtn, newBtn;

    private final ObservableList<Enseignant> data    = FXCollections.observableArrayList();
    private FilteredList<Enseignant>         filtered;
    private Enseignant                       selection;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colPrenom.setCellValueFactory(new PropertyValueFactory<>("prenom"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colAdresse.setCellValueFactory(new PropertyValueFactory<>("adresse"));

        filtered = new FilteredList<>(data, p -> true);
        table.setItems(filtered);

        searchField.textProperty().addListener((obs, o, n) -> {
            String q = n.toLowerCase();
            filtered.setPredicate(e ->
                (e.getNom()    != null && e.getNom().toLowerCase().contains(q)) ||
                (e.getPrenom() != null && e.getPrenom().toLowerCase().contains(q)) ||
                (e.getEmail()  != null && e.getEmail().toLowerCase().contains(q))
            );
        });

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, e) -> {
            selection = e;
            if (e != null) remplir(e);
            if (deleteBtn != null) deleteBtn.setDisable(e == null || !isAdmin());
        });

        if (deleteBtn != null) deleteBtn.setDisable(true);

        if (!isAdmin()) {
            if (saveBtn  != null) { saveBtn.setVisible(false);  saveBtn.setManaged(false); }
            if (newBtn   != null) { newBtn.setVisible(false);   newBtn.setManaged(false); }
            if (deleteBtn != null) { deleteBtn.setVisible(false); deleteBtn.setManaged(false); }
            nomField.setEditable(false); prenomField.setEditable(false);
            emailField.setEditable(false); phoneField.setEditable(false);
            adresseField.setEditable(false); dobField.setEditable(false);
        }

        applyRoleVisibility();
        charger();
    }

    private void charger() {
        setStatus(statusLabel, "Chargement...", false);
        new Thread(() -> {
            var liste = ApiService.getEnseignants();
            Platform.runLater(() -> {
                data.setAll(liste);
                setStatus(statusLabel, liste.size() + " enseignant(s)", false);
            });
        }).start();
    }

    private void remplir(Enseignant e) {
        nomField.setText(e.getNom()     != null ? e.getNom()     : "");
        prenomField.setText(e.getPrenom() != null ? e.getPrenom() : "");
        emailField.setText(e.getEmail()   != null ? e.getEmail()   : "");
        phoneField.setText(e.getPhone()   != null ? e.getPhone()   : "");
        adresseField.setText(e.getAdresse() != null ? e.getAdresse() : "");
        String dob = e.getDob();
        if (dob != null && dob.length() > 10) dob = dob.substring(0, 10);
        dobField.setText(dob != null ? dob : "");
    }

    @FXML
    private void handleSave() {
        if (!isAdmin()) return;
        String nom    = nomField.getText().trim();
        String prenom = prenomField.getText().trim();
        if (nom.isEmpty() || prenom.isEmpty()) {
            setStatus(statusLabel, "Nom et prenom obligatoires.", true); return;
        }

        boolean isNew = (selection == null);
        Enseignant e = isNew ? new Enseignant() : selection;
        e.setNom(nom); e.setPrenom(prenom);
        e.setEmail(emailField.getText().trim());
        e.setPhone(phoneField.getText().trim());
        e.setAdresse(adresseField.getText().trim());
        String dob = dobField.getText().trim();
        if (!dob.isEmpty()) e.setDob(dob);

        if (saveBtn != null) saveBtn.setDisable(true);
        new Thread(() -> {
            boolean ok = isNew ? ApiService.createEnseignant(e) : ApiService.updateEnseignant(e);
            Platform.runLater(() -> {
                if (saveBtn != null) saveBtn.setDisable(false);
                if (ok) { setStatus(statusLabel, isNew ? "Enseignant cree !" : "Modifie !", false); vider(); charger(); }
                else      setStatus(statusLabel, "Erreur sauvegarde.", true);
            });
        }).start();
    }

    @FXML
    private void handleDelete() {
        if (!isAdmin() || selection == null) return;
        confirm("Supprimer " + selection.getNomComplet() + " ?", () -> {
            int id = selection.getId();
            new Thread(() -> {
                boolean ok = ApiService.deleteEnseignant(id);
                Platform.runLater(() -> {
                    if (ok) { setStatus(statusLabel, "Supprime.", false); vider(); charger(); }
                    else      setStatus(statusLabel, "Erreur suppression.", true);
                });
            }).start();
        });
    }

    @FXML private void handleNew()     { if (isAdmin()) { selection = null; vider(); if (deleteBtn != null) deleteBtn.setDisable(true); } }
    @FXML private void handleRefresh() { charger(); }

    private void vider() {
        selection = null;
        nomField.clear(); prenomField.clear(); emailField.clear();
        phoneField.clear(); adresseField.clear(); dobField.clear();
        table.getSelectionModel().clearSelection();
    }
}
