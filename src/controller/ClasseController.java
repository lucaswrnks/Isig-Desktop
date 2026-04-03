package controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.Classe;
import model.Formation;
import service.ApiService;

import java.util.List;

/**
 * ClasseController — CRUD classes (BTS SIO SLAM 1, Bachelor Dev Web 2, etc.)
 * - Filtres : par formation, par type de formation
 * - Sélection d'une classe → bouton pour voir les étudiants de cette classe
 * - CRUD réservé aux admins
 */
public class ClasseController extends BaseController {

    @FXML private TableView<Classe>            table;
    @FXML private TableColumn<Classe, Integer> colId;
    @FXML private TableColumn<Classe, String>  colNom, colAnnee, colFormation, colType;
    @FXML private TextField           searchField;
    @FXML private ComboBox<Formation> filterFormationCombo;
    @FXML private TextField           nomField;
    @FXML private ComboBox<Integer>   anneeCombo;
    @FXML private ComboBox<Formation> formationCombo;
    @FXML private Label               statusLabel;
    @FXML private Button              saveBtn, deleteBtn, newBtn, voirEtudiantsBtn;

    private final ObservableList<Classe> data    = FXCollections.observableArrayList();
    private FilteredList<Classe>         filtered;
    private Classe                       selection;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colAnnee.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getAnnee() + "ème année")
        );
        colFormation.setCellValueFactory(d -> {
            Classe c = d.getValue();
            String v = c.getFormation() != null ? c.getFormation().getNom() : "–";
            return new SimpleStringProperty(v);
        });
        colType.setCellValueFactory(d -> {
            Classe c = d.getValue();
            String v = c.getFormation() != null ? c.getFormation().getType() : "–";
            return new SimpleStringProperty(v);
        });

        // Badge couleur type
        colType.setCellFactory(col -> new TableCell<Classe, String>() {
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

        if (searchField != null)
            searchField.textProperty().addListener((obs, o, n) -> applyFilter());
        if (filterFormationCombo != null)
            filterFormationCombo.valueProperty().addListener((obs, o, n) -> applyFilter());

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, c) -> {
            selection = c;
            if (c != null) remplir(c);
            if (deleteBtn        != null) deleteBtn.setDisable(c == null || !isAdmin());
            if (voirEtudiantsBtn != null) voirEtudiantsBtn.setDisable(c == null);
        });

        if (deleteBtn        != null) deleteBtn.setDisable(true);
        if (voirEtudiantsBtn != null) voirEtudiantsBtn.setDisable(true);

        // Années disponibles 1→5
        if (anneeCombo != null)
            anneeCombo.setItems(FXCollections.observableArrayList(1, 2, 3, 4, 5));

        if (!isAdmin()) {
            if (saveBtn   != null) { saveBtn.setVisible(false);   saveBtn.setManaged(false); }
            if (newBtn    != null) { newBtn.setVisible(false);    newBtn.setManaged(false); }
            if (deleteBtn != null) { deleteBtn.setVisible(false); deleteBtn.setManaged(false); }
            if (nomField       != null) nomField.setEditable(false);
            if (anneeCombo     != null) anneeCombo.setDisable(true);
            if (formationCombo != null) formationCombo.setDisable(true);
        }

        applyRoleVisibility();
        charger();
    }

    private void applyFilter() {
        String q   = searchField != null ? searchField.getText().toLowerCase() : "";
        Formation f = filterFormationCombo != null ? filterFormationCombo.getValue() : null;
        filtered.setPredicate(c -> {
            boolean matchQ = q.isEmpty() ||
                c.getNom().toLowerCase().contains(q) ||
                (c.getFormation() != null && c.getFormation().getNom().toLowerCase().contains(q));
            boolean matchF = (f == null) || (c.getId_formation() == f.getId());
            return matchQ && matchF;
        });
    }

    private void charger() {
        setStatus(statusLabel, "Chargement...", false);
        new Thread(() -> {
            List<Classe>    classes    = ApiService.getClasses();
            List<Formation> formations = ApiService.getFormations();
            Platform.runLater(() -> {
                data.setAll(classes);
                ObservableList<Formation> fList = FXCollections.observableArrayList(formations);
                if (formationCombo != null)       formationCombo.setItems(fList);
                if (filterFormationCombo != null) {
                    ObservableList<Formation> fListWithNull = FXCollections.observableArrayList();
                    fListWithNull.add(null); // "Toutes"
                    fListWithNull.addAll(formations);
                    filterFormationCombo.setItems(fListWithNull);
                    // Afficher "Toutes" correctement
                    filterFormationCombo.setButtonCell(new ListCell<Formation>() {
                        @Override protected void updateItem(Formation f, boolean empty) {
                            super.updateItem(f, empty);
                            setText(f == null ? "Toutes les formations" : f.toString());
                        }
                    });
                    filterFormationCombo.setCellFactory(lv -> new ListCell<Formation>() {
                        @Override protected void updateItem(Formation f, boolean empty) {
                            super.updateItem(f, empty);
                            setText(f == null ? "Toutes les formations" : f.toString());
                        }
                    });
                }
                setStatus(statusLabel, classes.size() + " classe(s)", false);
            });
        }).start();
    }

    private void remplir(Classe c) {
        if (nomField != null) nomField.setText(c.getNom() != null ? c.getNom() : "");
        if (anneeCombo != null) anneeCombo.setValue(c.getAnnee());
        if (formationCombo != null)
            formationCombo.getItems().stream()
                .filter(f -> f != null && f.getId() == c.getId_formation())
                .findFirst().ifPresent(f -> formationCombo.setValue(f));
    }

    @FXML
    private void handleSave() {
        if (!isAdmin()) return;
        String nom = nomField != null ? nomField.getText().trim() : "";
        Integer annee = anneeCombo != null ? anneeCombo.getValue() : null;
        Formation f   = formationCombo != null ? formationCombo.getValue() : null;

        if (nom.isEmpty() || annee == null || f == null) {
            setStatus(statusLabel, "Nom, annee et formation sont obligatoires.", true); return;
        }

        boolean isNew = (selection == null);
        Classe c = isNew ? new Classe() : selection;
        c.setNom(nom);
        c.setAnnee(annee);
        c.setId_formation(f.getId());

        if (saveBtn != null) saveBtn.setDisable(true);
        new Thread(() -> {
            boolean ok = isNew ? ApiService.createClasse(c) : ApiService.updateClasse(c);
            Platform.runLater(() -> {
                if (saveBtn != null) saveBtn.setDisable(false);
                if (ok) { setStatus(statusLabel, isNew ? "Classe creee !" : "Classe modifiee !", false); vider(); charger(); }
                else      setStatus(statusLabel, "Erreur sauvegarde.", true);
            });
        }).start();
    }

    @FXML
    private void handleDelete() {
        if (!isAdmin() || selection == null) return;
        confirm("Supprimer la classe \"" + selection.getNom() + "\" ?\nLes étudiants ne seront pas supprimés.", () -> {
            int id = selection.getId();
            new Thread(() -> {
                boolean ok = ApiService.deleteClasse(id);
                Platform.runLater(() -> {
                    if (ok) { setStatus(statusLabel, "Classe supprimee.", false); vider(); charger(); }
                    else      setStatus(statusLabel, "Erreur suppression.", true);
                });
            }).start();
        });
    }

    /** Naviguer vers les étudiants filtrés par classe sélectionnée */
    @FXML
    private void handleVoirEtudiants() {
        if (selection == null) return;
        // Stocker l'id classe dans ApiConfig pour que EtudiantController sache filtrer
        config.ApiConfig.filtreIdClasse = selection.getId();
        config.ApiConfig.filtreNomClasse = selection.getNom();
        nav("Etudiants.fxml", "Etudiants – " + selection.getNom());
    }

    @FXML private void handleNew()     { if (isAdmin()) { selection = null; vider(); if (deleteBtn != null) deleteBtn.setDisable(true); } }
    @FXML private void handleRefresh() { charger(); }

    private void vider() {
        selection = null;
        if (nomField       != null) nomField.clear();
        if (anneeCombo     != null) anneeCombo.setValue(null);
        if (formationCombo != null) formationCombo.setValue(null);
        table.getSelectionModel().clearSelection();
    }
}
