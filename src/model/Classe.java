package model;

public class Classe {
    private int       id;
    private String    nom;
    private int       annee;
    private int       id_formation;
    private Formation formation;

    public Classe() {}

    @Override public String toString() {
        return nom != null ? nom : "";
    }

    public int       getId()           { return id; }
    public String    getNom()          { return nom; }
    public int       getAnnee()        { return annee; }
    public int       getId_formation() { return id_formation; }
    public Formation getFormation()    { return formation; }

    public void setId(int v)              { this.id = v; }
    public void setNom(String v)          { this.nom = v; }
    public void setAnnee(int v)           { this.annee = v; }
    public void setId_formation(int v)    { this.id_formation = v; }
    public void setFormation(Formation v) { this.formation = v; }
}
