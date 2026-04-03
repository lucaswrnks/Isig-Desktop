package controller;

import javafx.application.Platform;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.Salle;
import service.ApiService;

/**
 * MODIFICATIONS SalleController :
 * 1. applyRoleVisibility() : masque menus selon rôle
 * 2. Droits : seul admin peut créer/modifier/supprimer des salles
 *    → étudiant, enseignant, administratif = lecture seule
 * 3. Fix PUT : id conservé dans selection avant envoi
 */
public class SalleController extends BaseController {

    @FXML private TableView<Salle>            table;
    @FXML private TableColumn<Salle,Integer>  colId, colNbChaises;
    @FXML private TableColumn<Salle,String>   colNumero, colDescription;
    @FXML private TextField  searchField, numeroField, descriptionField, nbChaisesField;
    @FXML private Label      statusLabel;
    @FXML private Button     saveBtn, deleteBtn, newBtn;

    private final ObservableList<Salle> data    = FXCollections.observableArrayList();
    private FilteredList<Salle>         filtered;
    private Salle                       selection;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNumero.setCellValueFactory(new PropertyValueFactory<>("numero"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));
        colNbChaises.setCellValueFactory(new PropertyValueFactory<>("nombre_chaises"));

        filtered = new FilteredList<>(data, p -> true);
        table.setItems(filtered);

        searchField.textProperty().addListener((obs, o, n) -> {
            String q = n.toLowerCase();
            filtered.setPredicate(s ->
                (s.getNumero()      != null && s.getNumero().toLowerCase().contains(q)) ||
                (s.getDescription() != null && s.getDescription().toLowerCase().contains(q))
            );
        });

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, s) -> {
            selection = s;
            if (s != null) remplir(s);
            if (deleteBtn != null) deleteBtn.setDisable(s == null || !isAdmin());
        });

        if (deleteBtn != null) deleteBtn.setDisable(true);

        if (!isAdmin()) {
            if (saveBtn   != null) { saveBtn.setVisible(false);   saveBtn.setManaged(false); }
            if (newBtn    != null) { newBtn.setVisible(false);    newBtn.setManaged(false); }
            if (deleteBtn != null) { deleteBtn.setVisible(false); deleteBtn.setManaged(false); }
            numeroField.setEditable(false);
            descriptionField.setEditable(false);
            nbChaisesField.setEditable(false);
        }

        applyRoleVisibility();
        charger();
    }

    private void charger() {
        setStatus(statusLabel, "Chargement...", false);
        new Thread(() -> {
            var liste = ApiService.getSalles();
            Platform.runLater(() -> {
                data.setAll(liste);
                setStatus(statusLabel, liste.size() + " salle(s)", false);
            });
        }).start();
    }

    private void remplir(Salle s) {
        numeroField.setText(s.getNumero()         != null ? s.getNumero()         : "");
        descriptionField.setText(s.getDescription() != null ? s.getDescription() : "");
        nbChaisesField.setText(String.valueOf(s.getNombre_chaises()));
    }

    @FXML
    private void handleSave() {
        if (!isAdmin()) return;
        String numero = numeroField.getText().trim();
        if (numero.isEmpty()) { setStatus(statusLabel, "Le numero est obligatoire.", true); return; }

        boolean isNew = (selection == null);
        Salle s = isNew ? new Salle() : selection;
        s.setNumero(numero);
        s.setDescription(descriptionField.getText().trim());
        try { s.setNombre_chaises(Integer.parseInt(nbChaisesField.getText().trim())); }
        catch (NumberFormatException e) { setStatus(statusLabel, "Nombre de chaises invalide.", true); return; }

        if (saveBtn != null) saveBtn.setDisable(true);
        new Thread(() -> {
            boolean ok = isNew ? ApiService.createSalle(s) : ApiService.updateSalle(s);
            Platform.runLater(() -> {
                if (saveBtn != null) saveBtn.setDisable(false);
                if (ok) { setStatus(statusLabel, isNew ? "Salle creee !" : "Modifiee !", false); vider(); charger(); }
                else      setStatus(statusLabel, "Erreur sauvegarde.", true);
            });
        }).start();
    }

    @FXML
    private void handleDelete() {
        if (!isAdmin() || selection == null) return;
        confirm("Supprimer la salle " + selection.getNumero() + " ?", () -> {
            int id = selection.getId();
            new Thread(() -> {
                boolean ok = ApiService.deleteSalle(id);
                Platform.runLater(() -> {
                    if (ok) { setStatus(statusLabel, "Salle supprimee.", false); vider(); charger(); }
                    else      setStatus(statusLabel, "Erreur suppression.", true);
                });
            }).start();
        });
    }

    @FXML private void handleNew()     { if (isAdmin()) { selection = null; vider(); if (deleteBtn != null) deleteBtn.setDisable(true); } }
    @FXML private void handleRefresh() { charger(); }

    private void vider() {
        selection = null;
        numeroField.clear(); descriptionField.clear(); nbChaisesField.clear();
        table.getSelectionModel().clearSelection();
    }
}
