package model;

public class AvisFormation {
    private int id;
    private int id_etudiant;
    private int id_formation;
    private int note;
    private String commentaire;

    public AvisFormation() {}

    public int getId()             { return id; }
    public int getId_etudiant()    { return id_etudiant; }
    public int getId_formation()   { return id_formation; }
    public int getNote()           { return note; }
    public String getCommentaire() { return commentaire; }
}