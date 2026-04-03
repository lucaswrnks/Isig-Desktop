package controller;

import config.ApiConfig;
import javafx.application.Platform;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.Contact;
import service.ApiService;

/**
 * MODIFICATIONS ContactController :
 * 1. Accès réservé à admin et administratif uniquement
 *    → enseignant et étudiant ne voient pas le bouton Contacts dans la sidebar
 *    → si accès direct, les boutons CRUD sont masqués
 * 2. Fix PUT : updateContact() appelé avec l'id existant si selection != null
 *    → corrige le bug qui créait un nouveau contact au lieu de modifier
 * 3. applyRoleVisibility() pour les menus
 */
public class ContactController extends BaseController {

    @FXML private TableView<Contact>            table;
    @FXML private TableColumn<Contact,Integer>  colId;
    @FXML private TableColumn<Contact,String>   colNom, colEmail, colTelephone;
    @FXML private TextField  searchField, nomField, emailField, telephoneField;
    @FXML private Label      statusLabel;
    @FXML private Button     saveBtn, deleteBtn, newBtn;

    private final ObservableList<Contact> data    = FXCollections.observableArrayList();
    private FilteredList<Contact>         filtered;
    private Contact                       selection;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colTelephone.setCellValueFactory(new PropertyValueFactory<>("telephone"));

        filtered = new FilteredList<>(data, p -> true);
        table.setItems(filtered);

        searchField.textProperty().addListener((obs, o, n) -> {
            String q = n.toLowerCase();
            filtered.setPredicate(c ->
                (c.getNom()       != null && c.getNom().toLowerCase().contains(q)) ||
                (c.getEmail()     != null && c.getEmail().toLowerCase().contains(q)) ||
                (c.getTelephone() != null && c.getTelephone().contains(q))
            );
        });

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, c) -> {
            selection = c;
            if (c != null) remplir(c);
            if (deleteBtn != null) deleteBtn.setDisable(c == null || !canEdit());
        });

        if (deleteBtn != null) deleteBtn.setDisable(true);

        // MODIFICATION : masquer CRUD si pas admin/administratif
        if (!canEdit()) {
            if (saveBtn  != null) { saveBtn.setVisible(false);  saveBtn.setManaged(false); }
            if (deleteBtn != null) { deleteBtn.setVisible(false); deleteBtn.setManaged(false); }
            if (newBtn   != null) { newBtn.setVisible(false);   newBtn.setManaged(false); }
            nomField.setEditable(false);
            emailField.setEditable(false);
            telephoneField.setEditable(false);
        }

        applyRoleVisibility();
        charger();
    }

    // MODIFICATION : seul admin et administratif peuvent créer/modifier/supprimer
    private boolean canEdit() {
        return "admin".equals(ApiConfig.userRole) || "administratif".equals(ApiConfig.userRole);
    }

    private void charger() {
        setStatus(statusLabel, "Chargement...", false);
        new Thread(() -> {
            var liste = ApiService.getContacts();
            Platform.runLater(() -> {
                data.setAll(liste);
                setStatus(statusLabel, liste.size() + " contact(s)", false);
            });
        }).start();
    }

    private void remplir(Contact c) {
        nomField.setText(c.getNom()       != null ? c.getNom()       : "");
        emailField.setText(c.getEmail()   != null ? c.getEmail()     : "");
        telephoneField.setText(c.getTelephone() != null ? c.getTelephone() : "");
    }

    @FXML
    private void handleSave() {
        if (!canEdit()) return;

        String nom   = nomField.getText().trim();
        String email = emailField.getText().trim();
        if (nom.isEmpty() || email.isEmpty()) {
            setStatus(statusLabel, "Nom et email obligatoires.", true); return;
        }

        // MODIFICATION : conserver l'id si c'est une mise à jour
        boolean isNew = (selection == null);
        Contact c = isNew ? new Contact() : selection;
        c.setNom(nom);
        c.setEmail(email);
        c.setTelephone(telephoneField.getText().trim());

        if (saveBtn != null) saveBtn.setDisable(true);
        new Thread(() -> {
            // MODIFICATION : PUT avec id si update, POST si création
            boolean ok = isNew ? ApiService.createContact(c) : ApiService.updateContact(c);
            Platform.runLater(() -> {
                if (saveBtn != null) saveBtn.setDisable(false);
                if (ok) { setStatus(statusLabel, isNew ? "Contact cree !" : "Contact modifie !", false); vider(); charger(); }
                else      setStatus(statusLabel, "Erreur sauvegarde.", true);
            });
        }).start();
    }

    @FXML
    private void handleDelete() {
        if (!canEdit() || selection == null) return;
        confirm("Supprimer " + selection.getNom() + " ?", () -> {
            int id = selection.getId();
            new Thread(() -> {
                boolean ok = ApiService.deleteContact(id);
                Platform.runLater(() -> {
                    if (ok) { setStatus(statusLabel, "Contact supprime.", false); vider(); charger(); }
                    else      setStatus(statusLabel, "Erreur suppression.", true);
                });
            }).start();
        });
    }

    @FXML private void handleNew()     { if (canEdit()) { selection = null; vider(); } }
    @FXML private void handleRefresh() { charger(); }

    private void vider() {
        selection = null;
        nomField.clear(); emailField.clear(); telephoneField.clear();
        table.getSelectionModel().clearSelection();
    }
}
