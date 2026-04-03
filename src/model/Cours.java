package model;

import java.util.List;

public class Cours {
    private int        id;
    private String     nom;
    private int        id_enseignant;
    private Enseignant enseignant;
    private List<Classe>    classes;
    private List<Formation> formations;

    public Cours() {}

    @Override public String toString() { return nom != null ? nom : ""; }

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
            Formation f = formations.get(i);
            sb.append("[").append(f.getType()).append("] ").append(f.getNom());
        }
        return sb.toString();
    }

    public int         getId()             { return id; }
    public String      getNom()            { return nom; }
    public int         getId_enseignant()  { return id_enseignant; }
    public Enseignant  getEnseignant()     { return enseignant; }
    public List<Classe>    getClasses()    { return classes; }
    public List<Formation> getFormations() { return formations; }

    public void setId(int v)                     { this.id = v; }
    public void setNom(String v)                 { this.nom = v; }
    public void setId_enseignant(int v)          { this.id_enseignant = v; }
    public void setEnseignant(Enseignant v)      { this.enseignant = v; }
    public void setClasses(List<Classe> v)       { this.classes = v; }
    public void setFormations(List<Formation> v) { this.formations = v; }
}
