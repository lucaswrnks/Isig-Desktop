package model;
public class Note {
    private int id,id_etudiant,id_cours; private double note;
    private Etudiant etudiant; private Cours cours;
    public Note(){}
    public int getId(){return id;} public int getId_etudiant(){return id_etudiant;} public int getId_cours(){return id_cours;}
    public double getNote(){return note;} public Etudiant getEtudiant(){return etudiant;} public Cours getCours(){return cours;}
    public void setId(int v){id=v;} public void setId_etudiant(int v){id_etudiant=v;} public void setId_cours(int v){id_cours=v;}
    public void setNote(double v){note=v;} public void setEtudiant(Etudiant v){etudiant=v;} public void setCours(Cours v){cours=v;}
}
