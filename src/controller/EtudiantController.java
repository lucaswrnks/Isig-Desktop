package controller;

import config.ApiConfig;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.Classe;
import model.Etudiant;
import model.Formation;
import service.ApiService;

import java.util.List;

/**
 * EtudiantController mis à jour :
 * - Colonne "Classe" et "Formation" dans le tableau
 * - Filtres : par formation, par classe (cascade)
 * - Formulaire : sélecteur formation → classe en cascade
 * - Si navigué depuis ClasseController : pré-filtre sur la classe
 */
public class EtudiantController extends BaseController {

    @FXML private TableView<Etudiant>           table;
    @FXML private TableColumn<Etudiant,Integer> colId;
    @FXML private TableColumn<Etudiant,String>  colNom, colPrenom, colEmail, colPhone, colClasse, colFormation;
    @FXML private TextField  searchField;
    @FXML private TextField  nomField, prenomField, emailField, phoneField, adresseField, dobField;
    @FXML private ComboBox<Formation> filterFormationCombo;
    @FXML private ComboBox<Classe>    filterClasseCombo;
    @FXML private ComboBox<Formation> formFormationCombo;
    @FXML private ComboBox<Classe>    formClasseCombo;
    @FXML private Label      statusLabel, filtreLabel;
    @FXML private Button     saveBtn, deleteBtn, newBtn, resetFiltreBtn;

    private final ObservableList<Etudiant> data      = FXCollections.observableArrayList();
    private FilteredList<Etudiant>         filtered;
    private Etudiant                       selection;
    private List<Classe>                   allClasses;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colPrenom.setCellValueFactory(new PropertyValueFactory<>("prenom"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colClasse.setCellValueFactory(d -> {
            Etudiant e = d.getValue();
            String v = e.getClasse() != null ? e.getClasse().getNom() : "–";
            return new SimpleStringProperty(v);
        });
        colFormation.setCellValueFactory(d -> {
            Etudiant e = d.getValue();
            if (e.getClasse() == null || e.getClasse().getFormation() == null)
                return new SimpleStringProperty("–");
            return new SimpleStringProperty(
                e.getClasse().getFormation().getNom() + " (" + e.getClasse().getFormation().getType() + ")"
            );
        });

        filtered = new FilteredList<>(data, p -> true);
        table.setItems(filtered);

        if (searchField != null)
            searchField.textProperty().addListener((obs, o, n) -> applyFilter());
        if (filterFormationCombo != null)
            filterFormationCombo.valueProperty().addListener((obs, o, n) -> {
                updateFilterClasseCombo(n);
                applyFilter();
            });
        if (filterClasseCombo != null)
            filterClasseCombo.valueProperty().addListener((obs, o, n) -> applyFilter());

        // Cascade dans le formulaire
        if (formFormationCombo != null)
            formFormationCombo.valueProperty().addListener((obs, o, f) -> updateFormClasseCombo(f));

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, e) -> {
            selection = e;
            if (e != null) remplir(e);
            if (deleteBtn != null) deleteBtn.setDisable(e == null || !isAdmin());
        });

        if (deleteBtn != null) deleteBtn.setDisable(true);

        if (!isAdmin()) {
            if (saveBtn   != null) { saveBtn.setVisible(false);   saveBtn.setManaged(false); }
            if (newBtn    != null) { newBtn.setVisible(false);    newBtn.setManaged(false); }
            if (deleteBtn != null) { deleteBtn.setVisible(false); deleteBtn.setManaged(false); }
            setEditable(false);
        }

        applyRoleVisibility();

        // Afficher le filtre actif si navigué depuis ClasseController
        if (ApiConfig.filtreIdClasse > 0 && filtreLabel != null) {
            filtreLabel.setText("Filtrés par classe : " + ApiConfig.filtreNomClasse);
            filtreLabel.setVisible(true);
            if (resetFiltreBtn != null) resetFiltreBtn.setVisible(true);
        }

        charger();
    }

    private void setEditable(boolean editable) {
        for (TextField f : new TextField[]{nomField, prenomField, emailField, phoneField, adresseField, dobField})
            if (f != null) f.setEditable(editable);
        if (formFormationCombo != null) formFormationCombo.setDisable(!editable);
        if (formClasseCombo    != null) formClasseCombo.setDisable(!editable);
    }

    private void charger() {
        setStatus(statusLabel, "Chargement...", false);
        new Thread(() -> {
            List<Etudiant>  etudiants  = ApiConfig.filtreIdClasse > 0
                ? ApiService.getEtudiantsByClasse(ApiConfig.filtreIdClasse)
                : ApiService.getEtudiants();
            List<Formation> formations = ApiService.getFormations();
            allClasses = ApiService.getClasses();

            Platform.runLater(() -> {
                data.setAll(etudiants);
                setStatus(statusLabel, etudiants.size() + " etudiant(s)", false);

                // Remplir les filtres
                if (filterFormationCombo != null) {
                    ObservableList<Formation> fl = FXCollections.observableArrayList((Formation) null);
                    fl.addAll(formations);
                    filterFormationCombo.setItems(fl);
                    filterFormationCombo.setButtonCell(nullableFormationCell());
                    filterFormationCombo.setCellFactory(lv -> nullableFormationCell());
                }
                if (formFormationCombo != null) {
                    formFormationCombo.setItems(FXCollections.observableArrayList(formations));
                }
                // Pré-sélectionner si filtre actif
                if (ApiConfig.filtreIdClasse > 0) applyFilter();
            });
        }).start();
    }

    private void updateFilterClasseCombo(Formation f) {
        if (filterClasseCombo == null || allClasses == null) return;
        ObservableList<Classe> list = FXCollections.observableArrayList((Classe) null);
        if (f != null)
            allClasses.stream().filter(c -> c.getId_formation() == f.getId()).forEach(list::add);
        else
            list.addAll(allClasses);
        filterClasseCombo.setItems(list);
        filterClasseCombo.setButtonCell(nullableClasseCell());
        filterClasseCombo.setCellFactory(lv -> nullableClasseCell());
        filterClasseCombo.setValue(null);
    }

    private void updateFormClasseCombo(Formation f) {
        if (formClasseCombo == null || allClasses == null) return;
        ObservableList<Classe> list = FXCollections.observableArrayList();
        if (f != null)
            allClasses.stream().filter(c -> c.getId_formation() == f.getId()).forEach(list::add);
        formClasseCombo.setItems(list);
        formClasseCombo.setValue(null);
    }

    private void applyFilter() {
        String   q  = searchField != null ? searchField.getText().toLowerCase() : "";
        Formation fF = filterFormationCombo != null ? filterFormationCombo.getValue() : null;
        Classe   fC  = filterClasseCombo   != null ? filterClasseCombo.getValue()   : null;
        int filtreClasse = ApiConfig.filtreIdClasse;

        filtered.setPredicate(e -> {
            boolean matchQ = q.isEmpty() ||
                (e.getNom() != null && e.getNom().toLowerCase().contains(q)) ||
                (e.getPrenom() != null && e.getPrenom().toLowerCase().contains(q)) ||
                (e.getEmail() != null && e.getEmail().toLowerCase().contains(q));
            boolean matchC = (fC == null && filtreClasse == 0)
                || (fC != null && e.getId_classe() == fC.getId())
                || (filtreClasse > 0 && e.getId_classe() == filtreClasse);
            boolean matchF = fF == null || (e.getClasse() != null && e.getClasse().getId_formation() == fF.getId());
            return matchQ && matchC && matchF;
        });
        if (statusLabel != null)
            statusLabel.setText(filtered.size() + " etudiant(s)");
    }

    private void remplir(Etudiant e) {
        if (nomField    != null) nomField.setText(e.getNom()     != null ? e.getNom()     : "");
        if (prenomField != null) prenomField.setText(e.getPrenom() != null ? e.getPrenom() : "");
        if (emailField  != null) emailField.setText(e.getEmail()   != null ? e.getEmail()   : "");
        if (phoneField  != null) phoneField.setText(e.getPhone()   != null ? e.getPhone()   : "");
        if (adresseField != null) adresseField.setText(e.getAdresse() != null ? e.getAdresse() : "");
        String dob = e.getDob();
        if (dob != null && dob.length() > 10) dob = dob.substring(0, 10);
        if (dobField != null) dobField.setText(dob != null ? dob : "");

        // Pré-sélectionner formation puis classe dans le formulaire
        if (e.getClasse() != null && formFormationCombo != null) {
            formFormationCombo.getItems().stream()
                .filter(f -> f.getId() == e.getClasse().getId_formation())
                .findFirst().ifPresent(f -> {
                    formFormationCombo.setValue(f);
                    updateFormClasseCombo(f);
                    if (formClasseCombo != null)
                        formClasseCombo.getItems().stream()
                            .filter(c -> c.getId() == e.getId_classe())
                            .findFirst().ifPresent(c -> formClasseCombo.setValue(c));
                });
        }
    }

    @FXML
    private void handleSave() {
        if (!isAdmin()) return;
        String nom    = nomField    != null ? nomField.getText().trim()    : "";
        String prenom = prenomField != null ? prenomField.getText().trim() : "";
        if (nom.isEmpty() || prenom.isEmpty()) {
            setStatus(statusLabel, "Nom et prenom obligatoires.", true); return;
        }

        boolean isNew = (selection == null);
        Etudiant e = isNew ? new Etudiant() : selection;
        e.setNom(nom);
        e.setPrenom(prenom);
        if (emailField   != null) e.setEmail(emailField.getText().trim());
        if (phoneField   != null) e.setPhone(phoneField.getText().trim());
        if (adresseField != null) e.setAdresse(adresseField.getText().trim());
        if (dobField     != null && !dobField.getText().trim().isEmpty())
            e.setDob(dobField.getText().trim());
        // Classe sélectionnée dans le formulaire
        if (formClasseCombo != null && formClasseCombo.getValue() != null)
            e.setId_classe(formClasseCombo.getValue().getId());
        else
            e.setId_classe(0);

        if (saveBtn != null) saveBtn.setDisable(true);
        new Thread(() -> {
            boolean ok = isNew ? ApiService.createEtudiant(e) : ApiService.updateEtudiant(e);
            Platform.runLater(() -> {
                if (saveBtn != null) saveBtn.setDisable(false);
                if (ok) { setStatus(statusLabel, isNew ? "Etudiant cree !" : "Modifie !", false); vider(); charger(); }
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
                boolean ok = ApiService.deleteEtudiant(id);
                Platform.runLater(() -> {
                    if (ok) { setStatus(statusLabel, "Supprime.", false); vider(); charger(); }
                    else      setStatus(statusLabel, "Erreur suppression.", true);
                });
            }).start();
        });
    }

    @FXML
    private void handleResetFiltre() {
        ApiConfig.resetFiltres();
        if (filtreLabel  != null) { filtreLabel.setVisible(false); }
        if (resetFiltreBtn != null) { resetFiltreBtn.setVisible(false); }
        charger();
    }

    @FXML private void handleNew()     { if (isAdmin()) { selection = null; vider(); if (deleteBtn != null) deleteBtn.setDisable(true); } }
    @FXML private void handleRefresh() { charger(); }

    private void vider() {
        selection = null;
        for (TextField f : new TextField[]{nomField, prenomField, emailField, phoneField, adresseField, dobField})
            if (f != null) f.clear();
        if (formFormationCombo != null) formFormationCombo.setValue(null);
        if (formClasseCombo    != null) formClasseCombo.setValue(null);
        table.getSelectionModel().clearSelection();
    }

    // Cellules ComboBox avec option "null" = Tous
    private ListCell<Formation> nullableFormationCell() {
        return new ListCell<Formation>() {
            @Override protected void updateItem(Formation f, boolean empty) {
                super.updateItem(f, empty);
                setText(empty ? null : (f == null ? "Toutes les formations" : f.toString()));
            }
        };
    }

    private ListCell<Classe> nullableClasseCell() {
        return new ListCell<Classe>() {
            @Override protected void updateItem(Classe c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty ? null : (c == null ? "Toutes les classes" : c.toString()));
            }
        };
    }
}
