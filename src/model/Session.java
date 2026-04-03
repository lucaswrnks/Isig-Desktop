package model;

import java.util.List;

public class Session {
    private int    id, id_cours, id_salle, id_enseignant, capacite_max;
    private String titre, description, date_debut, date_fin;
    private Cours      cours;
    private Salle      salle;
    private Enseignant enseignant;
    private Etudiant[] etudiants;

    // NOUVEAU : classes et formations ciblées par cette session
    private List<Classe>    classes;
    private List<Formation> formations;

    public Session() {}

    public int    getNbInscrits()       { return etudiants != null ? etudiants.length : 0; }
    public double getTauxRemplissage()  { return capacite_max <= 0 ? 0 : (double) getNbInscrits() / capacite_max * 100; }
    @Override public String toString()  { return titre != null ? titre : ""; }

    public String getClassesLabel() {
        if (classes == null || classes.isEmpty()) return "–";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < classes.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(classes.get(i).getNom());
        }
        return sb.toString();
    }

    public String getFormationsLabel() {
        if (formations == null || formations.isEmpty()) return "–";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < formations.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append("[").append(formations.get(i).getType()).append("] ").append(formations.get(i).getNom());
        }
        return sb.toString();
    }

    public int         getId()            { return id; }
    public String      getTitre()         { return titre; }
    public String      getDescription()   { return description; }
    public String      getDate_debut()    { return date_debut; }
    public String      getDate_fin()      { return date_fin; }
    public int         getId_cours()      { return id_cours; }
    public int         getId_salle()      { return id_salle; }
    public int         getId_enseignant() { return id_enseignant; }
    public int         getCapacite_max()  { return capacite_max; }
    public Cours       getCours()         { return cours; }
    public Salle       getSalle()         { return salle; }
    public Enseignant  getEnseignant()    { return enseignant; }
    public Etudiant[]  getEtudiants()     { return etudiants; }
    public List<Classe>    getClasses()   { return classes; }
    public List<Formation> getFormations(){ return formations; }

    public void setId(int v)                     { this.id = v; }
    public void setTitre(String v)               { this.titre = v; }
    public void setDescription(String v)         { this.description = v; }
    public void setDate_debut(String v)          { this.date_debut = v; }
    public void setDate_fin(String v)            { this.date_fin = v; }
    public void setId_cours(int v)               { this.id_cours = v; }
    public void setId_salle(int v)               { this.id_salle = v; }
    public void setId_enseignant(int v)          { this.id_enseignant = v; }
    public void setCapacite_max(int v)           { this.capacite_max = v; }
    public void setCours(Cours v)                { this.cours = v; }
    public void setSalle(Salle v)                { this.salle = v; }
    public void setEnseignant(Enseignant v)      { this.enseignant = v; }
    public void setEtudiants(Etudiant[] v)       { this.etudiants = v; }
    public void setClasses(List<Classe> v)       { this.classes = v; }
    public void setFormations(List<Formation> v) { this.formations = v; }
}
