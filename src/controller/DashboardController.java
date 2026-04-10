package controller;

import config.ApiConfig;
import javafx.collections.FXCollections;
import java.util.LinkedHashMap;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import model.*;
import service.ApiService;

import java.util.*;

/**
 * DashboardController — 4 graphiques (lecture seule)
 *
 * GRAPH 1 : BarChart – Étudiants par type de formation (BTS/Bachelor/Licence/Master)
 * GRAPH 2 : BarChart – Notes moyennes par classe (/20)
 * GRAPH 3 : BarChart – Taux de remplissage des sessions (%)
 * GRAPH 4 : BarChart – Charge par enseignant (cours + sessions)
 * GRAPH 5 : PieChart – Note moyenne par formation
 */
public class DashboardController extends BaseController {

    @FXML private Label nbEtudiantsLabel;
    @FXML private Label nbEnseignantsLabel;
    @FXML private Label nbCoursLabel;
    @FXML private Label nbSessionsLabel;
    @FXML private Label nbFormationsLabel;
    @FXML private Label nbClassesLabel;
    @FXML private Label welcomeLabel;
    @FXML private Label roleLabel;
    @FXML private Label nbAvisLabel;

    @FXML private BarChart<String, Number> repartitionTypeChart;
    @FXML private BarChart<String, Number> notesMoyennesClasseChart;
    @FXML private BarChart<String, Number> tauxRemplissageChart;
    @FXML private BarChart<String, Number> chargeEnseignantChart;
    @FXML private PieChart avisFormationChart;
    @FXML private BarChart<String, Number> moyenneFormationChart;
    @FXML private BarChart<String, Number> nbAvisFormationChart;

    @FXML
    public void initialize() {
        if (welcomeLabel != null) {
            String prenom = ApiConfig.userPrenom != null ? ApiConfig.userPrenom : "";
            String nom    = ApiConfig.userNom    != null ? ApiConfig.userNom    : "";
            welcomeLabel.setText("Bonjour " + prenom + " " + nom);
        }
        if (roleLabel != null)
            roleLabel.setText(ApiConfig.userRole != null ? ApiConfig.userRole.toUpperCase() : "");

        applyRoleVisibility();
        chargerDonnees();
    }

    private void chargerDonnees() {
        new Thread(() -> {
            List<Etudiant>   etudiants   = ApiService.getEtudiants();
            List<Enseignant> enseignants = ApiService.getEnseignants();
            List<Cours>      cours       = ApiService.getCours();
            List<Session>    sessions    = ApiService.getSessions();
            List<Note>       notes       = ApiService.getNotes();
            List<Formation>  formations  = ApiService.getFormations();
            List<Classe>     classes     = ApiService.getClasses();
            List<AvisFormation> avisFormations = ApiService.getAvisFormations();

            Platform.runLater(() -> {
                if (nbEtudiantsLabel   != null) nbEtudiantsLabel.setText(String.valueOf(etudiants.size()));
                if (nbEnseignantsLabel != null) nbEnseignantsLabel.setText(String.valueOf(enseignants.size()));
                if (nbCoursLabel       != null) nbCoursLabel.setText(String.valueOf(cours.size()));
                if (nbSessionsLabel    != null) nbSessionsLabel.setText(String.valueOf(sessions.size()));
                if (nbFormationsLabel  != null) nbFormationsLabel.setText(String.valueOf(formations.size()));
                if (nbClassesLabel     != null) nbClassesLabel.setText(String.valueOf(classes.size()));
                if (nbAvisLabel != null) nbAvisLabel.setText(String.valueOf(avisFormations.size()));
                

                clearBarChart(repartitionTypeChart);
                clearBarChart(notesMoyennesClasseChart);
                clearBarChart(tauxRemplissageChart);
                clearBarChart(chargeEnseignantChart);
                clearPieChart(avisFormationChart);
                clearBarChart(moyenneFormationChart);
                clearBarChart(nbAvisFormationChart);
                
               
                

                buildRepartitionType(etudiants, classes, formations);
                buildNotesMoyennesParClasse(notes, etudiants, classes, formations);
                buildTauxRemplissage(sessions);
                buildChargeEnseignant(enseignants, cours, sessions);
                buildAvisParFormation(avisFormations, formations);
                buildMoyenneParFormation(avisFormations, formations);
                buildNbAvisParFormation(avisFormations, formations);
            });
        }).start();
    }

    private void clearPieChart(PieChart chart) {
        if (chart == null) return;
        chart.setAnimated(false);
        chart.getData().clear();
    }

	// ═══════════════════════════════════════════════════════════════════
    //  GRAPH 1 : BarChart – Étudiants par type de formation
    //  Chaque barre = un type (BTS, Bachelor, Licence, Master)
    //  Avec le nombre et le % affichés au-dessus de chaque barre
    // ═══════════════════════════════════════════════════════════════════
    private void buildRepartitionType(List<Etudiant> etudiants, List<Classe> classes, List<Formation> formations) {
        if (repartitionTypeChart == null) return;

        Map<Integer, Integer> classeToFormation = new HashMap<>();
        Map<Integer, String>  formationType     = new HashMap<>();
        classes.forEach(c    -> classeToFormation.put(c.getId(), c.getId_formation()));
        formations.forEach(f -> formationType.put(f.getId(), f.getType()));

        Map<String, Integer> parType = new LinkedHashMap<>();
        parType.put("BTS", 0);
        parType.put("Bachelor", 0);
        parType.put("Licence", 0);
        parType.put("Master", 0);

        for (Etudiant e : etudiants) {
            Integer idF = classeToFormation.get(e.getId_classe());
            if (idF != null) {
                String type = formationType.get(idF);
                if (type != null) parType.merge(type, 1, Integer::sum);
            }
        }

        int total = etudiants.size();
        String[] colors = {"#16a34a", "#2563eb", "#d97706", "#7c3aed"};
        int idx = 0;

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Étudiants");

        for (Map.Entry<String, Integer> e : parType.entrySet()) {
            series.getData().add(new XYChart.Data<>(e.getKey(), e.getValue()));
        }

        repartitionTypeChart.getData().add(series);
        repartitionTypeChart.setLegendVisible(false);

        repartitionTypeChart.layout();
        for (XYChart.Data<String, Number> d : series.getData()) {
            if (d.getNode() != null) {
                int val = d.getYValue().intValue();
                int pct = total > 0 ? Math.round((float) val / total * 100) : 0;
                String color = idx < colors.length ? colors[idx] : "#52525b";
                d.getNode().setStyle("-fx-bar-fill:" + color + ";");
                addValueLabel(d, val + " (" + pct + "%)");
                Tooltip.install(d.getNode(), new Tooltip(
                    d.getXValue() + "\n" + val + " étudiants (" + pct + "%)"
                    + "\nSur " + total + " au total"
                ));
                idx++;
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  GRAPH 2 : BarChart – Notes moyennes par CLASSE
    // ═══════════════════════════════════════════════════════════════════
    private void buildNotesMoyennesParClasse(List<Note> notes, List<Etudiant> etudiants,
                                              List<Classe> classes, List<Formation> formations) {
        if (notesMoyennesClasseChart == null) return;

        Map<Integer, Integer> etudiantToClasse = new HashMap<>();
        for (Etudiant e : etudiants)
            if (e.getId_classe() > 0) etudiantToClasse.put(e.getId(), e.getId_classe());

        Map<Integer, String>  classeNom       = new HashMap<>();
        Map<Integer, Integer> classeFormation  = new HashMap<>();
        Map<Integer, String>  formationNom    = new HashMap<>();
        classes.forEach(c    -> { classeNom.put(c.getId(), c.getNom()); classeFormation.put(c.getId(), c.getId_formation()); });
        formations.forEach(f -> formationNom.put(f.getId(), f.getNom()));

        Map<Integer, List<Double>> notesParClasse = new LinkedHashMap<>();
        for (Note n : notes) {
            Integer idClasse = etudiantToClasse.get(n.getId_etudiant());
            if (idClasse != null)
                notesParClasse.computeIfAbsent(idClasse, k -> new ArrayList<>()).add(n.getNote());
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Moyenne /20");

        List<Classe> classesTri = new ArrayList<>(classes);
        classesTri.sort(Comparator.comparingInt(Classe::getId));

        List<String> tooltips = new ArrayList<>();

        for (Classe c : classesTri) {
            List<Double> ns = notesParClasse.get(c.getId());
            if (ns != null && !ns.isEmpty()) {
                double moy     = ns.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                double arrondi = Math.round(moy * 10.0) / 10.0;
                String label   = shortClasseLabel(c.getNom());
                series.getData().add(new XYChart.Data<>(label, arrondi));

                String formNom = formationNom.getOrDefault(classeFormation.get(c.getId()), "?");
                int nbEtu = (int) etudiants.stream().filter(e -> e.getId_classe() == c.getId()).count();
                double min = ns.stream().mapToDouble(Double::doubleValue).min().orElse(0);
                double max = ns.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                tooltips.add(c.getNom()
                    + "\nFormation : " + formNom
                    + "\nMoyenne : " + arrondi + " / 20"
                    + "\nNb notes : " + ns.size()
                    + "\nÉtudiants : " + nbEtu
                    + "\nMin : " + min + "  |  Max : " + max);
            }
        }

        notesMoyennesClasseChart.getData().add(series);
        notesMoyennesClasseChart.setLegendVisible(false);

        notesMoyennesClasseChart.layout();
        for (int i = 0; i < series.getData().size(); i++) {
            XYChart.Data<String, Number> d = series.getData().get(i);
            if (d.getNode() != null) {
                double val = d.getYValue().doubleValue();
                String color = val >= 14 ? "#16a34a" : val >= 10 ? "#f59e0b" : "#ef4444";
                d.getNode().setStyle("-fx-bar-fill:" + color + ";");
                addValueLabel(d, String.valueOf(val));
                if (i < tooltips.size())
                    Tooltip.install(d.getNode(), new Tooltip(tooltips.get(i)));
            }
        }
    }

    private String shortClasseLabel(String nom) {
        if (nom == null) return "?";
        return nom.replace("BTS SIO ", "")
                  .replace("Bachelor Dev Web", "BDW")
                  .replace("Bachelor Cyber", "Cyber")
                  .replace("Bachelor ", "")
                  .replace("Licence ", "")
                  .replace("Master ", "");
    }

    // ═══════════════════════════════════════════════════════════════════
    //  GRAPH 3 : BarChart – Taux de remplissage sessions (%)
    // ═══════════════════════════════════════════════════════════════════
    private void buildTauxRemplissage(List<Session> sessions) {
        if (tauxRemplissageChart == null) return;

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Taux (%)");

        List<Session> limitedSessions = sessions.stream().limit(12).toList();

        for (Session s : limitedSessions) {
            double taux = s.getCapacite_max() > 0
                ? Math.round((double) s.getNbInscrits() / s.getCapacite_max() * 100.0) : 0;
            String label = shortSessionLabel(s.getTitre());
            series.getData().add(new XYChart.Data<>(label, taux));
        }

        tauxRemplissageChart.getData().add(series);
        tauxRemplissageChart.setLegendVisible(false);

        tauxRemplissageChart.layout();
        for (int i = 0; i < series.getData().size(); i++) {
            XYChart.Data<String, Number> d = series.getData().get(i);
            Session s = i < limitedSessions.size() ? limitedSessions.get(i) : null;
            if (d.getNode() != null) {
                double val = d.getYValue().doubleValue();
                String color = val >= 100 ? "#ef4444" : val >= 75 ? "#f59e0b" : "#16a34a";
                d.getNode().setStyle("-fx-bar-fill:" + color + ";");
                addValueLabel(d, (int) val + "%");
                if (s != null) {
                    Tooltip.install(d.getNode(), new Tooltip(
                        s.getTitre()
                        + "\nInscrits : " + s.getNbInscrits() + " / " + s.getCapacite_max()
                        + "\nTaux : " + (int) val + "%"
                        + (s.getSalle() != null ? "\nSalle : " + s.getSalle().getNumero() : "")
                        + (s.getEnseignant() != null ? "\nEnseignant : " + s.getEnseignant().getNomComplet() : "")
                    ));
                }
            }
        }
    }

    private String shortSessionLabel(String titre) {
        if (titre == null) return "?";
        return titre.replace("Mathématiques", "Math")
                    .replace("Algorithmique", "Algo")
                    .replace("Base de données", "BDD")
                    .replace("Développement Web", "DevWeb")
                    .replace("Réseaux", "Réseau")
                    .replace("Systèmes exploitation", "SysExpl")
                    .replace("Anglais Technique", "Anglais")
                    .replace("Gestion de projet", "GestProj")
                    .replace("Sécurité informatique", "Sécu")
                    .replace("Intelligence Artificielle", "IA");
    }

    // ═══════════════════════════════════════════════════════════════════
    //  GRAPH 4 : BarChart – Charge par enseignant
    // ═══════════════════════════════════════════════════════════════════
    private void buildChargeEnseignant(List<Enseignant> enseignants, List<Cours> cours, List<Session> sessions) {
        if (chargeEnseignantChart == null) return;

        Map<Integer, Integer> nbCours = new HashMap<>();
        for (Cours c : cours) nbCours.merge(c.getId_enseignant(), 1, Integer::sum);

        Map<Integer, Integer> nbSessions = new HashMap<>();
        for (Session s : sessions) nbSessions.merge(s.getId_enseignant(), 1, Integer::sum);

        XYChart.Series<String, Number> seriesCours    = new XYChart.Series<>();
        XYChart.Series<String, Number> seriesSessions = new XYChart.Series<>();
        seriesCours.setName("Cours");
        seriesSessions.setName("Sessions");

        enseignants.forEach(e -> {
            String nom = e.getPrenom().charAt(0) + ". " + truncate(e.getNom(), 7);
            int nc = nbCours.getOrDefault(e.getId(), 0);
            int ns = nbSessions.getOrDefault(e.getId(), 0);
            seriesCours.getData().add(new XYChart.Data<>(nom, nc));
            seriesSessions.getData().add(new XYChart.Data<>(nom, ns));
        });

        chargeEnseignantChart.getData().addAll(seriesCours, seriesSessions);
        chargeEnseignantChart.setLegendVisible(false);

        chargeEnseignantChart.layout();
        seriesCours.getData().forEach(d -> {
            if (d.getNode() != null)
                d.getNode().setStyle("-fx-bar-fill:#2563eb;");
        });
        seriesSessions.getData().forEach(d -> {
            if (d.getNode() != null)
                d.getNode().setStyle("-fx-bar-fill:#f59e0b;");
        });

        for (int i = 0; i < enseignants.size(); i++) {
            Enseignant e = enseignants.get(i);
            int nc = nbCours.getOrDefault(e.getId(), 0);
            int ns = nbSessions.getOrDefault(e.getId(), 0);
            String tip = e.getPrenom() + " " + e.getNom()
                + "\nCours : " + nc
                + "\nSessions : " + ns
                + "\nCharge totale : " + (nc + ns);
            if (i < seriesCours.getData().size() && seriesCours.getData().get(i).getNode() != null)
                Tooltip.install(seriesCours.getData().get(i).getNode(), new Tooltip(tip));
            if (i < seriesSessions.getData().size() && seriesSessions.getData().get(i).getNode() != null)
                Tooltip.install(seriesSessions.getData().get(i).getNode(), new Tooltip(tip));
        }
    }
    
 // ═══════════════════════════════════════════════════════════════════
//  GRAPH 5 : PieChart – Répartition des notes (avis étudiants)
// ═══════════════════════════════════════════════════════════════════
    private void buildAvisParFormation(List<AvisFormation> avis, List<Formation> formations) {
        if (avisFormationChart == null) return;
        avisFormationChart.setAnimated(false);
        avisFormationChart.getData().clear();
        avisFormationChart.setLabelsVisible(false); // désactiver les labels sur le camembert

        if (avis.isEmpty()) return;

        Map<Integer, Integer> compteur = new LinkedHashMap<>();
        for (int i = 5; i >= 1; i--) compteur.put(i, 0);
        for (AvisFormation a : avis) compteur.merge(a.getNote(), 1, Integer::sum);

        int total = avis.size();

        List<PieChart.Data> dataList = new ArrayList<>();
        compteur.entrySet().stream()
            .filter(e -> e.getValue() > 0)
            .forEach(e -> {
                int pct = Math.round((float) e.getValue() / total * 100);
                String label = e.getKey() + " étoiles : " + e.getValue() + " (" + pct + "%)";
                dataList.add(new PieChart.Data(label, e.getValue()));
            });

        avisFormationChart.setData(FXCollections.observableArrayList(dataList));
        avisFormationChart.setLegendVisible(true);
        avisFormationChart.setStyle("-fx-legend-visible: true;");
        avisFormationChart.lookupAll(".chart-legend-item").forEach(node -> 
            node.setStyle("-fx-text-fill: #3f3f46; -fx-font-size: 11px;")
        );

        // Appliquer les couleurs après que le layout soit fait
        Platform.runLater(() -> {
            String[] colors = {"#ef4444", "#f59e0b", "#eab308", "#22c55e", "#16a34a"};
            for (PieChart.Data d : avisFormationChart.getData()) {
                if (d.getNode() != null) {
                    int note = Character.getNumericValue(d.getName().charAt(0));
                    String color = (note >= 1 && note <= 5) ? colors[note - 1] : "#71717a";
                    d.getNode().setStyle("-fx-pie-color:" + color + ";");
                    Tooltip.install(d.getNode(), new Tooltip(d.getName()));
                }
            }

            // Forcer les couleurs de la légende aussi
            int i = 0;
            for (PieChart.Data d : avisFormationChart.getData()) {
                int note = Character.getNumericValue(d.getName().charAt(0));
                String color = (note >= 1 && note <= 5) ? colors[note - 1] : "#71717a";
                javafx.scene.Node legendItem = avisFormationChart.lookup(".data" + i + ".chart-legend-item-symbol");
                if (legendItem != null) legendItem.setStyle("-fx-background-color:" + color + ";");
                i++;
            }
        });
    }
    
 // ═══════════════════════════════════════════════════════════════════
//  GRAPH 6 : BarChart – Note moyenne par formation (avis /5)
// ═══════════════════════════════════════════════════════════════════
private void buildMoyenneParFormation(List<AvisFormation> avis, List<Formation> formations) {
    if (moyenneFormationChart == null) return;

    // Regrouper les notes par formation
    Map<Integer, List<Integer>> notesParFormation = new HashMap<>();
    for (AvisFormation a : avis)
        notesParFormation.computeIfAbsent(a.getId_formation(), k -> new ArrayList<>()).add(a.getNote());

    XYChart.Series<String, Number> series = new XYChart.Series<>();
    series.setName("Moyenne /5");

    for (Formation f : formations) {
        List<Integer> notes = notesParFormation.get(f.getId());
        if (notes != null && !notes.isEmpty()) {
            double moy = notes.stream().mapToInt(Integer::intValue).average().orElse(0);
            double arrondi = Math.round(moy * 10.0) / 10.0;
            String label = shortFormationLabel(f.getNom());
            series.getData().add(new XYChart.Data<>(label, arrondi));
        }
    }

    if (series.getData().isEmpty()) return;

    moyenneFormationChart.getData().add(series);
    moyenneFormationChart.setLegendVisible(false);

    moyenneFormationChart.layout();
    String[] barColors = {"#7c3aed", "#2563eb", "#0891b2", "#16a34a", "#d97706", "#e11d48", "#8b5cf6", "#06b6d4", "#f59e0b", "#ec4899"};
    int idx = 0;

    for (XYChart.Data<String, Number> d : series.getData()) {
        if (d.getNode() != null) {
            double val = d.getYValue().doubleValue();
            String color = idx < barColors.length ? barColors[idx] : "#52525b";
            d.getNode().setStyle("-fx-bar-fill:" + color + ";");
            addValueLabel(d, val + "/5");

            // Trouver le nb d'avis pour le tooltip
            int formId = formations.stream()
            		.filter(f -> shortFormationLabel(f.getNom()).equals(d.getXValue()))
                .map(Formation::getId).findFirst().orElse(-1);
            int nbAvis = notesParFormation.getOrDefault(formId, new ArrayList<>()).size();

            Tooltip.install(d.getNode(), new Tooltip(
                d.getXValue()
                + "\nNote moyenne : " + val + " / 5"
                + "\nNombre d'avis : " + nbAvis
            ));
            idx++;
        }
    }
}

//═══════════════════════════════════════════════════════════════════
//GRAPH 7 : BarChart – Nombre d'avis par formation
//═══════════════════════════════════════════════════════════════════
private void buildNbAvisParFormation(List<AvisFormation> avis, List<Formation> formations) {
if (nbAvisFormationChart == null) return;

// Compter les avis par formation
Map<Integer, Integer> compteur = new HashMap<>();
for (AvisFormation a : avis)
    compteur.merge(a.getId_formation(), 1, Integer::sum);

XYChart.Series<String, Number> series = new XYChart.Series<>();
series.setName("Nb avis");

String[] barColors = {"#7c3aed", "#2563eb", "#0891b2", "#16a34a", "#d97706", "#e11d48", "#8b5cf6", "#06b6d4", "#f59e0b", "#ec4899"};

for (Formation f : formations) {
    int nb = compteur.getOrDefault(f.getId(), 0);
    if (nb > 0) {
        String label = shortFormationLabel(f.getNom());
        series.getData().add(new XYChart.Data<>(label, nb));
    }
}

if (series.getData().isEmpty()) return;

nbAvisFormationChart.getData().add(series);
nbAvisFormationChart.setLegendVisible(false);

nbAvisFormationChart.layout();
int idx = 0;
for (XYChart.Data<String, Number> d : series.getData()) {
    if (d.getNode() != null) {
        String color = idx < barColors.length ? barColors[idx] : "#52525b";
        d.getNode().setStyle("-fx-bar-fill:" + color + ";");
        addValueLabel(d, String.valueOf(d.getYValue().intValue()));

        Tooltip.install(d.getNode(), new Tooltip(
            d.getXValue()
            + "\nNombre d'avis : " + d.getYValue().intValue()
        ));
        idx++;
    }
}
}

    // ═══════════════════════════════════════════════════════════════════
    //  UTILITAIRES
    // ═══════════════════════════════════════════════════════════════════

private String shortFormationLabel(String nom) {
    if (nom == null) return "?";
    return nom.replace("Services Informatiques aux Organisations – option ", "SIO ")
              .replace("Développement Web & Mobile", "Dev Web")
              .replace("Cybersécurité & Réseaux", "Cyber Rés.")
              .replace("Intelligence Artificielle & Data", "IA & Data")
              .replace("Informatique parcours Génie Logiciel", "Génie Log.")
              .replace("Informatique parcours Réseaux & Systèmes", "Rés. & Sys.")
              .replace("Ingénierie Logicielle", "Ing. Log.")
              .replace("Data Science & Intelligence Artificielle", "DS & IA")
              .replace("Cybersécurité", "Cyber");
}

    private void clearBarChart(BarChart<?, ?> chart) {
        if (chart == null) return;
        chart.setAnimated(false);
        chart.getData().clear();
    }
    
   

    private void addValueLabel(XYChart.Data<String, Number> data, String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size:10px; -fx-font-weight:bold; -fx-text-fill:#3f3f46;");
        label.setAlignment(Pos.CENTER);
        label.setMouseTransparent(true);
        StackPane bar = (StackPane) data.getNode();
        if (bar != null) {
            bar.getChildren().add(label);
            label.setTranslateY(-16);
        }
    }

    private String truncate(String s, int max) {
        if (s == null) return "?";
        return s.length() > max ? s.substring(0, max) + "." : s;
    }

    @FXML private void handleRefresh() { chargerDonnees(); }
}
