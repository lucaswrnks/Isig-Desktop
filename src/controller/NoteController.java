package controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.*;
import service.ApiService;

import java.util.List;

/**
 * MODIFICATIONS NoteController :
 * 1. Fix PUT : si selection != null, appelle updateNote() avec l'id existant
 *    → corrige le bug qui créait une nouvelle note au lieu de modifier
 * 2. Droits : étudiant ne peut pas créer/modifier/supprimer de notes
 *    → boutons masqués, champs en lecture seule
 * 3. applyRoleVisibility() pour les menus
 */
public class NoteController extends BaseController {

    @FXML private TableView<Note>           table;
    @FXML private TableColumn<Note,Integer> colId;
    @FXML private TableColumn<Note,String>  colEtudiant, colCours, colNote;
    @FXML private TextField          searchField, noteField;
    @FXML private ComboBox<Etudiant> etudiantCombo;
    @FXML private ComboBox<Cours>    coursCombo;
    @FXML private Label              statusLabel;
    @FXML private Button             saveBtn, deleteBtn, newBtn;

    private final ObservableList<Note> data    = FXCollections.observableArrayList();
    private FilteredList<Note>         filtered;
    private Note                       selection;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colEtudiant.setCellValueFactory(d -> {
            Note n = d.getValue();
            String v = n.getEtudiant() != null ? n.getEtudiant().getNomComplet() : "id:" + n.getId_etudiant();
            return new SimpleStringProperty(v);
        });
        colCours.setCellValueFactory(d -> {
            Note n = d.getValue();
            String v = n.getCours() != null ? n.getCours().getNom() : "id:" + n.getId_cours();
            return new SimpleStringProperty(v);
        });
        colNote.setCellValueFactory(d ->
            new SimpleStringProperty(String.valueOf(d.getValue().getNote()))
        );

        // Colorer selon la valeur de la note
        table.setRowFactory(tv -> new TableRow<Note>() {
            @Override protected void updateItem(Note n, boolean empty) {
                super.updateItem(n, empty);
                if (n == null || empty) { setStyle(""); return; }
                if      (n.getNote() >= 14) setStyle("-fx-background-color:#f0fdf4;");
                else if (n.getNote() < 10)  setStyle("-fx-background-color:#fef2f2;");
                else                        setStyle("");
            }
        });

        filtered = new FilteredList<>(data, p -> true);
        table.setItems(filtered);

        searchField.textProperty().addListener((obs, o, n) -> {
            String q = n.toLowerCase();
            filtered.setPredicate(note ->
                (note.getEtudiant() != null && note.getEtudiant().getNomComplet().toLowerCase().contains(q)) ||
                (note.getCours()    != null && note.getCours().getNom().toLowerCase().contains(q))
            );
        });

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            selection = n;
            if (n != null) remplir(n);
            if (deleteBtn != null) deleteBtn.setDisable(n == null || isEtudiant());
        });

        if (deleteBtn != null) deleteBtn.setDisable(true);

        // MODIFICATION : masquer CRUD si étudiant
        if (isEtudiant()) {
            if (saveBtn  != null) { saveBtn.setVisible(false);  saveBtn.setManaged(false); }
            if (deleteBtn != null) { deleteBtn.setVisible(false); deleteBtn.setManaged(false); }
            if (newBtn   != null) { newBtn.setVisible(false);   newBtn.setManaged(false); }
            if (noteField     != null) noteField.setEditable(false);
            if (etudiantCombo != null) etudiantCombo.setDisable(true);
            if (coursCombo    != null) coursCombo.setDisable(true);
        }

        applyRoleVisibility();
        charger();
    }

    private void charger() {
        setStatus(statusLabel, "Chargement...", false);
        new Thread(() -> {
            List<Note>     notes     = ApiService.getNotes();
            List<Etudiant> etudiants = ApiService.getEtudiants();
            List<Cours>    cours     = ApiService.getCours();
            Platform.runLater(() -> {
                data.setAll(notes);
                if (etudiantCombo != null) etudiantCombo.setItems(FXCollections.observableArrayList(etudiants));
                if (coursCombo    != null) coursCombo.setItems(FXCollections.observableArrayList(cours));
                setStatus(statusLabel, notes.size() + " note(s)", false);
            });
        }).start();
    }

    private void remplir(Note n) {
        noteField.setText(String.valueOf(n.getNote()));
        if (etudiantCombo != null) etudiantCombo.getItems().stream()
            .filter(e -> e.getId() == n.getId_etudiant()).findFirst()
            .ifPresent(e -> etudiantCombo.setValue(e));
        if (coursCombo != null) coursCombo.getItems().stream()
            .filter(c -> c.getId() == n.getId_cours()).findFirst()
            .ifPresent(c -> coursCombo.setValue(c));
    }

    @FXML
    private void handleSave() {
        if (isEtudiant()) return;

        Etudiant etu = etudiantCombo != null ? etudiantCombo.getValue() : null;
        Cours    crs = coursCombo    != null ? coursCombo.getValue()    : null;
        String   vs  = noteField.getText().trim();

        if (etu == null || crs == null || vs.isEmpty()) {
            setStatus(statusLabel, "Tous les champs sont obligatoires.", true); return;
        }
        double val;
        try { val = Double.parseDouble(vs); }
        catch (NumberFormatException ex) { setStatus(statusLabel, "Note invalide (ex: 14.5).", true); return; }
        if (val < 0 || val > 20) { setStatus(statusLabel, "La note doit etre entre 0 et 20.", true); return; }

        // MODIFICATION : conserver l'id si c'est une mise à jour
        boolean isNew = (selection == null);
        Note n = isNew ? new Note() : selection;
        n.setId_etudiant(etu.getId());
        n.setId_cours(crs.getId());
        n.setNote(val);

        if (saveBtn != null) saveBtn.setDisable(true);
        new Thread(() -> {
            // MODIFICATION : PUT si update avec l'id existant, POST si création
            boolean ok = isNew ? ApiService.createNote(n) : ApiService.updateNote(n);
            Platform.runLater(() -> {
                if (saveBtn != null) saveBtn.setDisable(false);
                if (ok) { setStatus(statusLabel, isNew ? "Note creee !" : "Note modifiee !", false); vider(); charger(); }
                else      setStatus(statusLabel, "Erreur sauvegarde.", true);
            });
        }).start();
    }

    @FXML
    private void handleDelete() {
        if (isEtudiant() || selection == null) return;
        confirm("Supprimer cette note ?", () -> {
            int id = selection.getId();
            new Thread(() -> {
                boolean ok = ApiService.deleteNote(id);
                Platform.runLater(() -> {
                    if (ok) { setStatus(statusLabel, "Note supprimee.", false); vider(); charger(); }
                    else      setStatus(statusLabel, "Erreur suppression.", true);
                });
            }).start();
        });
    }

    @FXML private void handleNew()     { if (!isEtudiant()) { selection = null; vider(); } }
    @FXML private void handleRefresh() { charger(); }

    private void vider() {
        selection = null;
        noteField.clear();
        if (etudiantCombo != null) etudiantCombo.setValue(null);
        if (coursCombo    != null) coursCombo.setValue(null);
        table.getSelectionModel().clearSelection();
    }
}
