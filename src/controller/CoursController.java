package controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.Classe;
import model.Cours;
import model.Enseignant;
import model.Formation;
import service.ApiService;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * CoursController — NOUVEAU :
 * - Colonnes "Classes" et "Formation(s)" dans le tableau
 * - Filtre tableau par formation
 * - ListView multi-select pour choisir les classes cibles du cours
 * - Filtre formation dans le formulaire → liste classes filtrée
 */
public class CoursController extends BaseController {

    @FXML private TableView<Cours>           table;
    @FXML private TableColumn<Cours,Integer> colId;
    @FXML private TableColumn<Cours,String>  colNom, colEnseignant, colClasses, colFormations;
    @FXML private TextField              searchField, nomField;
    @FXML private ComboBox<Enseignant>   enseignantCombo;
    @FXML private ComboBox<Formation>    filterFormationCombo;
    @FXML private ComboBox<Formation>    formationCombo;
    @FXML private ListView<Classe>       classesListView;
    @FXML private Label                  statusLabel, classesLabel;
    @FXML private Button                 saveBtn, deleteBtn, newBtn;

    private final ObservableList<Cours> data      = FXCollections.observableArrayList();
    private FilteredList<Cours>         filtered;
    private Cours                       selection;
    private List<Classe>                allClasses    = new ArrayList<>();
    private List<Formation>             allFormations = new ArrayList<>();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colEnseignant.setCellValueFactory(d -> new SimpleStringProperty(
            d.getValue().getEnseignant() != null ? d.getValue().getEnseignant().getNomComplet() : "–"
        ));
        if (colClasses   != null) colClasses.setCellValueFactory(d ->   new SimpleStringProperty(d.getValue().getClassesLabel()));
        if (colFormations != null) colFormations.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFormationsLabel()));

        filtered = new FilteredList<>(data, p -> true);
        table.setItems(filtered);

        searchField.textProperty().addListener((obs, o, n) -> applyFilter());
        if (filterFormationCombo != null)
            filterFormationCombo.valueProperty().addListener((obs, o, n) -> applyFilter());

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, c) -> {
            selection = c;
            if (c != null) remplir(c);
            if (deleteBtn != null) deleteBtn.setDisable(c == null || !isAdmin());
        });

        if (deleteBtn != null) deleteBtn.setDisable(true);

        if (classesListView != null) {
            classesListView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
            classesListView.setCellFactory(lv -> new ListCell<Classe>() {
                @Override protected void updateItem(Classe c, boolean empty) {
                    super.updateItem(c, empty);
                    if (c == null || empty) { setText(null); return; }
                    setText(c.getNom() + (c.getFormation() != null ? " [" + c.getFormation().getType() + "]" : ""));
                }
            });
        }

        if (formationCombo != null)
            formationCombo.valueProperty().addListener((obs, o, f) -> updateClassesListView(f));

        if (!isAdmin()) {
            if (saveBtn  != null)  { saveBtn.setVisible(false);  saveBtn.setManaged(false); }
            if (newBtn   != null)  { newBtn.setVisible(false);   newBtn.setManaged(false); }
            if (deleteBtn != null) { deleteBtn.setVisible(false); deleteBtn.setManaged(false); }
            nomField.setEditable(false);
            if (enseignantCombo != null) enseignantCombo.setDisable(true);
            if (formationCombo  != null) formationCombo.setDisable(true);
            if (classesListView != null) classesListView.setDisable(true);
        }

        applyRoleVisibility();
        charger();
    }

    private void applyFilter() {
        String    q = searchField != null ? searchField.getText().toLowerCase() : "";
        Formation f = filterFormationCombo != null ? filterFormationCombo.getValue() : null;
        filtered.setPredicate(c -> {
            boolean matchQ = q.isEmpty() || c.getNom().toLowerCase().contains(q);
            boolean matchF = (f == null) || (c.getClasses() != null && c.getClasses().stream()
                .anyMatch(cl -> cl.getId_formation() == f.getId()));
            return matchQ && matchF;
        });
    }

    private void charger() {
        setStatus(statusLabel, "Chargement...", false);
        new Thread(() -> {
            List<Cours>      cours       = ApiService.getCours();
            List<Enseignant> enseignants = ApiService.getEnseignants();
            allClasses    = ApiService.getClasses();
            allFormations = ApiService.getFormations();

            Platform.runLater(() -> {
                data.setAll(cours);

                if (enseignantCombo != null)
                    enseignantCombo.setItems(FXCollections.observableArrayList(enseignants));

                if (formationCombo != null)
                    formationCombo.setItems(FXCollections.observableArrayList(allFormations));

                if (filterFormationCombo != null) {
                    ObservableList<Formation> withNull = FXCollections.observableArrayList();
                    withNull.add(null);
                    withNull.addAll(allFormations);
                    filterFormationCombo.setItems(withNull);
                    filterFormationCombo.setButtonCell(nullableFormationCell());
                    filterFormationCombo.setCellFactory(lv -> nullableFormationCell());
                }

                updateClassesListView(null);
                setStatus(statusLabel, cours.size() + " cours", false);
            });
        }).start();
    }

    private void updateClassesListView(Formation f) {
        if (classesListView == null) return;
        List<Classe> cl = (f == null) ? allClasses
            : allClasses.stream().filter(c -> c.getId_formation() == f.getId()).collect(Collectors.toList());
        classesListView.setItems(FXCollections.observableArrayList(cl));
    }

    private void remplir(Cours c) {
        nomField.setText(c.getNom() != null ? c.getNom() : "");
        if (enseignantCombo != null)
            enseignantCombo.getItems().stream()
                .filter(e -> e.getId() == c.getId_enseignant()).findFirst()
                .ifPresent(e -> enseignantCombo.setValue(e));

        if (classesListView != null && c.getClasses() != null) {
            classesListView.getSelectionModel().clearSelection();
            for (Classe cl : c.getClasses()) {
                for (int i = 0; i < classesListView.getItems().size(); i++) {
                    if (classesListView.getItems().get(i).getId() == cl.getId()) {
                        classesListView.getSelectionModel().select(i);
                        break;
                    }
                }
            }
        }
        if (classesLabel != null) classesLabel.setText(c.getClassesLabel());
    }

    @FXML
    private void handleSave() {
        if (!isAdmin()) return;
        String     nom = nomField.getText().trim();
        Enseignant ens = enseignantCombo != null ? enseignantCombo.getValue() : null;
        if (nom.isEmpty()) { setStatus(statusLabel, "Le nom est obligatoire.", true); return; }
        if (ens == null)   { setStatus(statusLabel, "Selectionnez un enseignant.", true); return; }

        List<Classe> classesSelectionnees = classesListView != null
            ? new ArrayList<>(classesListView.getSelectionModel().getSelectedItems())
            : new ArrayList<>();

        boolean isNew = (selection == null);
        Cours c = isNew ? new Cours() : selection;
        c.setNom(nom);
        c.setId_enseignant(ens.getId());
        c.setClasses(classesSelectionnees);

        if (saveBtn != null) saveBtn.setDisable(true);
        new Thread(() -> {
            boolean ok = isNew ? ApiService.createCours(c) : ApiService.updateCours(c);
            Platform.runLater(() -> {
                if (saveBtn != null) saveBtn.setDisable(false);
                if (ok) { setStatus(statusLabel, isNew ? "Cours cree !" : "Modifie !", false); vider(); charger(); }
                else      setStatus(statusLabel, "Erreur sauvegarde.", true);
            });
        }).start();
    }

    @FXML
    private void handleDelete() {
        if (!isAdmin() || selection == null) return;
        confirm("Supprimer \"" + selection.getNom() + "\" ?", () -> {
            int id = selection.getId();
            new Thread(() -> {
                boolean ok = ApiService.deleteCours(id);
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
        nomField.clear();
        if (enseignantCombo != null) enseignantCombo.setValue(null);
        if (formationCombo  != null) formationCombo.setValue(null);
        if (classesListView != null) classesListView.getSelectionModel().clearSelection();
        if (classesLabel    != null) classesLabel.setText("");
        table.getSelectionModel().clearSelection();
    }

    private ListCell<Formation> nullableFormationCell() {
        return new ListCell<Formation>() {
            @Override protected void updateItem(Formation f, boolean empty) {
                super.updateItem(f, empty);
                setText(empty ? null : (f == null ? "Toutes formations" : "[" + f.getType() + "] " + f.getNom()));
            }
        };
    }
}
