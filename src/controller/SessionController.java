package controller;

import config.ApiConfig;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.*;
import service.ApiService;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * SessionController — NOUVEAU :
 * - Colonnes "Classes" et "Formations" dans le tableau
 * - Filtre par formation/classe
 * - ListView multi-select pour choisir les classes cibles de la session
 * - Droits rôles : étudiant = lecture + inscription/désinscription seulement
 */
public class SessionController extends BaseController {

    @FXML private TableView<Session>            table;
    @FXML private TableColumn<Session,Integer>  colId;
    @FXML private TableColumn<Session,String>   colTitre, colCours, colEnseignant, colDebut, colInscrits, colTaux, colClasses;
    @FXML private TextField          searchField;
    @FXML private TextField          titreField, descriptionField, dateDebutField, dateFinField, capaciteField;
    @FXML private ComboBox<Cours>    coursCombo;
    @FXML private ComboBox<Salle>    salleCombo;
    @FXML private ComboBox<Enseignant> enseignantCombo;
    @FXML private ComboBox<Formation>  filterFormationCombo;
    @FXML private ComboBox<Classe>     filterClasseCombo;
    @FXML private ComboBox<Formation>  formFormationCombo;
    @FXML private ListView<Classe>     classesListView;
    @FXML private Label              statusLabel, detailInscrits;
    @FXML private Button             saveBtn, deleteBtn, newBtn;
    @FXML private Button             inscrireBtn, desinscrireBtn;

    private final ObservableList<Session> data    = FXCollections.observableArrayList();
    private FilteredList<Session>         filtered;
    private Session                       selection;
    private List<Classe>                  allClasses    = new ArrayList<>();
    private List<Formation>               allFormations = new ArrayList<>();

    @FXML
    public void initialize() {
        setupTable();
        applyRoleVisibility();

        if (isEtudiant() || "administratif".equals(ApiConfig.userRole)) {
            hideFormulaire();
        }
        if (!isEtudiant()) {
            if (inscrireBtn    != null) { inscrireBtn.setVisible(false);    inscrireBtn.setManaged(false); }
            if (desinscrireBtn != null) { desinscrireBtn.setVisible(false); desinscrireBtn.setManaged(false); }
        }

        // ListView multi-select pour les classes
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

        // Filtres cascade
        if (filterFormationCombo != null)
            filterFormationCombo.valueProperty().addListener((obs, o, f) -> { updateFilterClasseCombo(f); applyFilter(); });
        if (filterClasseCombo != null)
            filterClasseCombo.valueProperty().addListener((obs, o, c) -> applyFilter());
        if (formFormationCombo != null)
            formFormationCombo.valueProperty().addListener((obs, o, f) -> updateFormClassesListView(f));

        charger();
    }

    private void setupTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colTitre.setCellValueFactory(new PropertyValueFactory<>("titre"));
        colCours.setCellValueFactory(d -> new SimpleStringProperty(
            d.getValue().getCours() != null ? d.getValue().getCours().getNom() : "–"
        ));
        colEnseignant.setCellValueFactory(d -> new SimpleStringProperty(
            d.getValue().getEnseignant() != null ? d.getValue().getEnseignant().getNomComplet() : "–"
        ));
        colDebut.setCellValueFactory(d -> {
            String dt = d.getValue().getDate_debut();
            if (dt != null && dt.length() >= 16) dt = dt.substring(0, 16).replace("T", " ");
            return new SimpleStringProperty(dt != null ? dt : "–");
        });
        colInscrits.setCellValueFactory(d -> new SimpleStringProperty(
            d.getValue().getNbInscrits() + " / " + d.getValue().getCapacite_max()
        ));
        colTaux.setCellValueFactory(d ->
            new SimpleStringProperty(String.format("%.0f%%", d.getValue().getTauxRemplissage()))
        );
        if (colClasses != null)
            colClasses.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getClassesLabel()));

        table.setRowFactory(tv -> new TableRow<Session>() {
            @Override protected void updateItem(Session s, boolean empty) {
                super.updateItem(s, empty);
                if (s == null || empty) { setStyle(""); return; }
                if      (s.getTauxRemplissage() >= 100) setStyle("-fx-background-color:#fef2f2;");
                else if (s.getTauxRemplissage() >= 75)  setStyle("-fx-background-color:#fffbeb;");
                else                                    setStyle("");
            }
        });

        filtered = new FilteredList<>(data, p -> true);
        table.setItems(filtered);

        searchField.textProperty().addListener((obs, o, n) -> applyFilter());

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, s) -> {
            selection = s;
            if (s != null) remplir(s);
            if (deleteBtn != null) deleteBtn.setDisable(s == null || (!isAdmin() && !isEnseignant()));
            if (isEtudiant() && s != null) updateInscriptionButtons(s);
        });

        if (deleteBtn != null) deleteBtn.setDisable(true);
    }

    private void applyFilter() {
        String   q  = searchField != null ? searchField.getText().toLowerCase() : "";
        Formation fF = filterFormationCombo != null ? filterFormationCombo.getValue() : null;
        Classe   fC  = filterClasseCombo   != null ? filterClasseCombo.getValue()   : null;

        filtered.setPredicate(s -> {
            boolean matchQ = q.isEmpty() ||
                (s.getTitre() != null && s.getTitre().toLowerCase().contains(q)) ||
                (s.getCours() != null && s.getCours().getNom().toLowerCase().contains(q));
            boolean matchC = (fC == null) || (s.getClasses() != null && s.getClasses().stream().anyMatch(c -> c.getId() == fC.getId()));
            boolean matchF = (fF == null) || (s.getClasses() != null && s.getClasses().stream().anyMatch(c -> c.getId_formation() == fF.getId()));
            return matchQ && matchC && matchF;
        });
    }

    private void updateFilterClasseCombo(Formation f) {
        if (filterClasseCombo == null) return;
        ObservableList<Classe> list = FXCollections.observableArrayList((Classe) null);
        (f == null ? allClasses : allClasses.stream().filter(c -> c.getId_formation() == f.getId()).collect(Collectors.toList()))
            .forEach(list::add);
        filterClasseCombo.setItems(list);
        filterClasseCombo.setButtonCell(nullableClasseCell());
        filterClasseCombo.setCellFactory(lv -> nullableClasseCell());
        filterClasseCombo.setValue(null);
    }

    private void updateFormClassesListView(Formation f) {
        if (classesListView == null) return;
        List<Classe> cl = (f == null) ? allClasses
            : allClasses.stream().filter(c -> c.getId_formation() == f.getId()).collect(Collectors.toList());
        classesListView.setItems(FXCollections.observableArrayList(cl));
    }

    private void hideFormulaire() {
        if (saveBtn   != null) { saveBtn.setVisible(false);   saveBtn.setManaged(false); }
        if (deleteBtn != null) { deleteBtn.setVisible(false); deleteBtn.setManaged(false); }
        if (newBtn    != null) { newBtn.setVisible(false);    newBtn.setManaged(false); }
        for (TextField f : new TextField[]{titreField, descriptionField, dateDebutField, dateFinField, capaciteField})
            if (f != null) f.setEditable(false);
        for (ComboBox<?> c : new ComboBox[]{coursCombo, salleCombo, enseignantCombo, formFormationCombo})
            if (c != null) c.setDisable(true);
        if (classesListView != null) classesListView.setDisable(true);
    }

    private void charger() {
        setStatus(statusLabel, "Chargement...", false);
        new Thread(() -> {
            List<Session>    sessions    = ApiService.getSessions();
            List<Cours>      cours       = ApiService.getCours();
            List<Salle>      salles      = ApiService.getSalles();
            List<Enseignant> enseignants = ApiService.getEnseignants();
            allClasses    = ApiService.getClasses();
            allFormations = ApiService.getFormations();

            Platform.runLater(() -> {
                data.setAll(sessions);
                if (coursCombo       != null) coursCombo.setItems(FXCollections.observableArrayList(cours));
                if (salleCombo       != null) salleCombo.setItems(FXCollections.observableArrayList(salles));
                if (enseignantCombo  != null) enseignantCombo.setItems(FXCollections.observableArrayList(enseignants));
                if (formFormationCombo != null) formFormationCombo.setItems(FXCollections.observableArrayList(allFormations));

                // Filtres
                if (filterFormationCombo != null) {
                    ObservableList<Formation> withNull = FXCollections.observableArrayList((Formation) null);
                    withNull.addAll(allFormations);
                    filterFormationCombo.setItems(withNull);
                    filterFormationCombo.setButtonCell(nullableFormationCell());
                    filterFormationCombo.setCellFactory(lv -> nullableFormationCell());
                }
                updateFilterClasseCombo(null);
                updateFormClassesListView(null);

                setStatus(statusLabel, sessions.size() + " session(s)", false);
            });
        }).start();
    }

    private void remplir(Session s) {
        if (titreField       != null) titreField.setText(s.getTitre() != null ? s.getTitre() : "");
        if (descriptionField != null) descriptionField.setText(s.getDescription() != null ? s.getDescription() : "");
        if (capaciteField    != null) capaciteField.setText(String.valueOf(s.getCapacite_max()));

        String debut = s.getDate_debut() != null && s.getDate_debut().length() >= 16
            ? s.getDate_debut().substring(0, 16).replace("T", " ") : "";
        String fin = s.getDate_fin() != null && s.getDate_fin().length() >= 16
            ? s.getDate_fin().substring(0, 16).replace("T", " ") : "";
        if (dateDebutField != null) dateDebutField.setText(debut);
        if (dateFinField   != null) dateFinField.setText(fin);

        if (coursCombo       != null) coursCombo.getItems().stream().filter(c -> c.getId() == s.getId_cours()).findFirst().ifPresent(c -> coursCombo.setValue(c));
        if (salleCombo       != null) salleCombo.getItems().stream().filter(sl -> sl.getId() == s.getId_salle()).findFirst().ifPresent(sl -> salleCombo.setValue(sl));
        if (enseignantCombo  != null) enseignantCombo.getItems().stream().filter(e -> e.getId() == s.getId_enseignant()).findFirst().ifPresent(e -> enseignantCombo.setValue(e));

        // Pré-sélectionner les classes dans la ListView
        if (classesListView != null && s.getClasses() != null) {
            classesListView.getSelectionModel().clearSelection();
            for (Classe cl : s.getClasses()) {
                for (int i = 0; i < classesListView.getItems().size(); i++) {
                    if (classesListView.getItems().get(i).getId() == cl.getId()) {
                        classesListView.getSelectionModel().select(i);
                        break;
                    }
                }
            }
        }

        if (detailInscrits != null) {
            Etudiant[] etudiants = s.getEtudiants();
            if (etudiants != null && etudiants.length > 0) {
                StringBuilder sb = new StringBuilder();
                for (Etudiant e : etudiants) sb.append("• ").append(e.getNomComplet()).append("\n");
                detailInscrits.setText(sb.toString());
            } else {
                detailInscrits.setText("Aucun inscrit.");
            }
        }
    }

    private void updateInscriptionButtons(Session s) {
        if (inscrireBtn == null || desinscrireBtn == null) return;
        boolean inscrit = estInscrit(s);
        boolean pleine  = s.getTauxRemplissage() >= 100 && !inscrit;
        inscrireBtn.setVisible(!inscrit); inscrireBtn.setManaged(!inscrit); inscrireBtn.setDisable(pleine);
        desinscrireBtn.setVisible(inscrit); desinscrireBtn.setManaged(inscrit);
    }

    private boolean estInscrit(Session s) {
        if (s.getEtudiants() == null) return false;
        for (Etudiant e : s.getEtudiants()) {
            if (ApiConfig.userNom != null && ApiConfig.userNom.equals(e.getNom())
             && ApiConfig.userPrenom != null && ApiConfig.userPrenom.equals(e.getPrenom()))
                return true;
        }
        return false;
    }

    @FXML
    private void handleSave() {
        if (!isAdmin() && !isEnseignant()) return;
        String titre  = titreField != null ? titreField.getText().trim() : "";
        Cours  crs    = coursCombo != null ? coursCombo.getValue() : null;
        Enseignant ens = enseignantCombo != null ? enseignantCombo.getValue() : null;
        String debut   = dateDebutField != null ? dateDebutField.getText().trim() : "";
        String fin     = dateFinField   != null ? dateFinField.getText().trim()   : "";

        if (titre.isEmpty() || crs == null || ens == null || debut.isEmpty() || fin.isEmpty()) {
            setStatus(statusLabel, "Champs obligatoires manquants.", true); return;
        }

        List<Classe> classesSelectionnees = classesListView != null
            ? new ArrayList<>(classesListView.getSelectionModel().getSelectedItems())
            : new ArrayList<>();

        boolean isNew = (selection == null);
        Session s = isNew ? new Session() : selection;
        s.setTitre(titre);
        s.setDescription(descriptionField != null ? descriptionField.getText().trim() : "");
        s.setDate_debut(debut.replace(" ", "T") + ":00");
        s.setDate_fin(fin.replace(" ", "T") + ":00");
        s.setId_cours(crs.getId());
        s.setId_enseignant(ens.getId());
        s.setClasses(classesSelectionnees);
        if (salleCombo != null && salleCombo.getValue() != null) s.setId_salle(salleCombo.getValue().getId());
        try { s.setCapacite_max(Integer.parseInt(capaciteField != null ? capaciteField.getText().trim() : "30")); }
        catch (NumberFormatException e) { s.setCapacite_max(30); }

        if (saveBtn != null) saveBtn.setDisable(true);
        new Thread(() -> {
            boolean ok = isNew ? ApiService.createSession(s) : ApiService.updateSession(s);
            Platform.runLater(() -> {
                if (saveBtn != null) saveBtn.setDisable(false);
                if (ok) { setStatus(statusLabel, isNew ? "Session creee !" : "Modifiee !", false); vider(); charger(); }
                else      setStatus(statusLabel, "Erreur sauvegarde.", true);
            });
        }).start();
    }

    @FXML
    private void handleDelete() {
        if (!isAdmin() && !isEnseignant()) return;
        if (selection == null) return;
        confirm("Supprimer \"" + selection.getTitre() + "\" ?", () -> {
            int id = selection.getId();
            new Thread(() -> {
                boolean ok = ApiService.deleteSession(id);
                Platform.runLater(() -> {
                    if (ok) { setStatus(statusLabel, "Session supprimee.", false); vider(); charger(); }
                    else      setStatus(statusLabel, "Erreur suppression.", true);
                });
            }).start();
        });
    }

    @FXML private void handleInscrire() {
        if (!isEtudiant() || selection == null) return;
        int id = selection.getId();
        new Thread(() -> {
            boolean ok = ApiService.inscrireSession(id);
            Platform.runLater(() -> {
                setStatus(statusLabel, ok ? "Inscription reussie !" : "Erreur inscription.", !ok);
                if (ok) charger();
            });
        }).start();
    }

    @FXML private void handleDesinscrire() {
        if (!isEtudiant() || selection == null) return;
        int id = selection.getId();
        new Thread(() -> {
            boolean ok = ApiService.desinscrireSession(id);
            Platform.runLater(() -> {
                setStatus(statusLabel, ok ? "Desinscription reussie." : "Erreur desinscription.", !ok);
                if (ok) charger();
            });
        }).start();
    }

    @FXML private void handleNew()     { if (isAdmin() || isEnseignant()) { selection = null; vider(); } }
    @FXML private void handleRefresh() { charger(); }

    private void vider() {
        selection = null;
        for (TextField f : new TextField[]{titreField, descriptionField, dateDebutField, dateFinField, capaciteField})
            if (f != null) f.clear();
        if (coursCombo       != null) coursCombo.setValue(null);
        if (salleCombo       != null) salleCombo.setValue(null);
        if (enseignantCombo  != null) enseignantCombo.setValue(null);
        if (formFormationCombo != null) formFormationCombo.setValue(null);
        if (classesListView  != null) classesListView.getSelectionModel().clearSelection();
        if (detailInscrits   != null) detailInscrits.setText("");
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
    private ListCell<Classe> nullableClasseCell() {
        return new ListCell<Classe>() {
            @Override protected void updateItem(Classe c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty ? null : (c == null ? "Toutes les classes" : c.toString()));
            }
        };
    }
}
