package controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.Formation;
import service.ApiService;

/**
 * FormationController — CRUD formations (BTS, Bachelor, Licence, Master)
 * Réservé aux admins pour la création/modification/suppression.
 * Tous les rôles peuvent consulter la liste.
 */
public class FormationController extends BaseController {

    @FXML private TableView<Formation>            table;
    @FXML private TableColumn<Formation, Integer> colId;
    @FXML private TableColumn<Formation, String>  colNom, colType, colDuree;
    @FXML private TextField  searchField;
    @FXML private ComboBox<String> filterTypeCombo;
    @FXML private TextField  nomField, dureeField;
    @FXML private ComboBox<String> typeCombo;
    @FXML private TextArea   descriptionArea;
    @FXML private Label      statusLabel;
    @FXML private Button     saveBtn, deleteBtn, newBtn;

    private final ObservableList<Formation> data    = FXCollections.observableArrayList();
    private FilteredList<Formation>         filtered;
    private Formation                       selection;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colDuree.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getDuree() + " an" + (d.getValue().getDuree() > 1 ? "s" : ""))
        );

        // Badge couleur selon le type
        colType.setCellFactory(col -> new TableCell<Formation, String>() {
            @Override protected void updateItem(String type, boolean empty) {
                super.updateItem(type, empty);
                if (type == null || empty) { setText(null); setStyle(""); return; }
                setText(type);
                switch (type) {
                    case "BTS":      setStyle("-fx-text-fill:#1d4ed8;-fx-font-weight:bold;"); break;
                    case "Bachelor": setStyle("-fx-text-fill:#15803d;-fx-font-weight:bold;"); break;
                    case "Licence":  setStyle("-fx-text-fill:#854d0e;-fx-font-weight:bold;"); break;
                    case "Master":   setStyle("-fx-text-fill:#7c3aed;-fx-font-weight:bold;"); break;
                    default:         setStyle(""); break;
                }
            }
        });

        filtered = new FilteredList<>(data, p -> true);
        table.setItems(filtered);

        // Filtre recherche
        if (searchField != null) {
            searchField.textProperty().addListener((obs, o, n) -> applyFilter());
        }
        // Filtre par type
        if (filterTypeCombo != null) {
            filterTypeCombo.setItems(FXCollections.observableArrayList("Tous", "BTS", "Bachelor", "Licence", "Master"));
            filterTypeCombo.setValue("Tous");
            filterTypeCombo.valueProperty().addListener((obs, o, n) -> applyFilter());
        }

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, f) -> {
            selection = f;
            if (f != null) remplir(f);
            if (deleteBtn != null) deleteBtn.setDisable(f == null || !isAdmin());
        });

        if (deleteBtn != null) deleteBtn.setDisable(true);

        // Types dans le formulaire
        if (typeCombo != null)
            typeCombo.setItems(FXCollections.observableArrayList("BTS", "Bachelor", "Licence", "Master"));

        // Masquer CRUD si pas admin
        if (!isAdmin()) {
            if (saveBtn   != null) { saveBtn.setVisible(false);   saveBtn.setManaged(false); }
            if (newBtn    != null) { newBtn.setVisible(false);    newBtn.setManaged(false); }
            if (deleteBtn != null) { deleteBtn.setVisible(false); deleteBtn.setManaged(false); }
            if (nomField         != null) nomField.setEditable(false);
            if (dureeField       != null) dureeField.setEditable(false);
            if (typeCombo        != null) typeCombo.setDisable(true);
            if (descriptionArea  != null) descriptionArea.setEditable(false);
        }

        applyRoleVisibility();
        charger();
    }

    private void applyFilter() {
        String q    = searchField    != null ? searchField.getText().toLowerCase() : "";
        String type = filterTypeCombo != null ? filterTypeCombo.getValue() : "Tous";
        filtered.setPredicate(f -> {
            boolean matchQ    = q.isEmpty() || f.getNom().toLowerCase().contains(q);
            boolean matchType = "Tous".equals(type) || type.equals(f.getType());
            return matchQ && matchType;
        });
    }

    private void charger() {
        setStatus(statusLabel, "Chargement...", false);
        new Thread(() -> {
            var liste = ApiService.getFormations();
            Platform.runLater(() -> {
                data.setAll(liste);
                setStatus(statusLabel, liste.size() + " formation(s)", false);
            });
        }).start();
    }

    private void remplir(Formation f) {
        if (nomField        != null) nomField.setText(f.getNom() != null ? f.getNom() : "");
        if (typeCombo       != null) typeCombo.setValue(f.getType());
        if (dureeField      != null) dureeField.setText(String.valueOf(f.getDuree() > 0 ? f.getDuree() : 2));
        if (descriptionArea != null) descriptionArea.setText(f.getDescription() != null ? f.getDescription() : "");
    }

    @FXML
    private void handleSave() {
        if (!isAdmin()) return;
        String nom  = nomField  != null ? nomField.getText().trim()  : "";
        String type = typeCombo != null ? typeCombo.getValue()       : null;
        if (nom.isEmpty() || type == null) {
            setStatus(statusLabel, "Nom et type sont obligatoires.", true); return;
        }

        boolean isNew = (selection == null);
        Formation f = isNew ? new Formation() : selection;
        f.setNom(nom);
        f.setType(type);
        try { f.setDuree(Integer.parseInt(dureeField != null ? dureeField.getText().trim() : "2")); }
        catch (NumberFormatException e) { f.setDuree(2); }
        f.setDescription(descriptionArea != null ? descriptionArea.getText().trim() : "");

        if (saveBtn != null) saveBtn.setDisable(true);
        new Thread(() -> {
            boolean ok = isNew ? ApiService.createFormation(f) : ApiService.updateFormation(f);
            Platform.runLater(() -> {
                if (saveBtn != null) saveBtn.setDisable(false);
                if (ok) { setStatus(statusLabel, isNew ? "Formation creee !" : "Formation modifiee !", false); vider(); charger(); }
                else      setStatus(statusLabel, "Erreur sauvegarde.", true);
            });
        }).start();
    }

    @FXML
    private void handleDelete() {
        if (!isAdmin() || selection == null) return;
        confirm("Supprimer la formation \"" + selection.getNom() + "\" ?\nToutes les classes associées seront supprimées.", () -> {
            int id = selection.getId();
            new Thread(() -> {
                boolean ok = ApiService.deleteFormation(id);
                Platform.runLater(() -> {
                    if (ok) { setStatus(statusLabel, "Formation supprimee.", false); vider(); charger(); }
                    else      setStatus(statusLabel, "Erreur suppression.", true);
                });
            }).start();
        });
    }

    @FXML private void handleNew()     { if (isAdmin()) { selection = null; vider(); if (deleteBtn != null) deleteBtn.setDisable(true); } }
    @FXML private void handleRefresh() { charger(); }

    private void vider() {
        selection = null;
        if (nomField        != null) nomField.clear();
        if (typeCombo       != null) typeCombo.setValue(null);
        if (dureeField      != null) dureeField.setText("2");
        if (descriptionArea != null) descriptionArea.clear();
        table.getSelectionModel().clearSelection();
    }
}
