package model;

import java.util.List;

public class Formation {
    private int    id;
    private String nom;
    private String type;        // BTS, Bachelor, Licence, Master
    private String description;
    private int    duree;
    private List<Classe> classes;

    public Formation() {}

    @Override public String toString() {
        return "[" + (type != null ? type : "?") + "] " + (nom != null ? nom : "");
    }

    public int    getId()          { return id; }
    public String getNom()         { return nom; }
    public String getType()        { return type; }
    public String getDescription() { return description; }
    public int    getDuree()       { return duree; }
    public List<Classe> getClasses() { return classes; }

    public void setId(int v)              { this.id = v; }
    public void setNom(String v)          { this.nom = v; }
    public void setType(String v)         { this.type = v; }
    public void setDescription(String v)  { this.description = v; }
    public void setDuree(int v)           { this.duree = v; }
    public void setClasses(List<Classe> v){ this.classes = v; }
}
