package model;

public class Etudiant {
    private int    id;
    private String nom;
    private String prenom;
    private String adresse;
    private String dob;
    private String phone;
    private String email;
    private int    id_classe;
    private Classe classe;   // NOUVEAU : objet classe associé

    public Etudiant() {}

    public String getNomComplet() { return nom + " " + prenom; }

    // Retourne "Classe (Formation type)" ou "–" si pas de classe
    public String getClasseLabel() {
        if (classe == null) return "–";
        String label = classe.getNom();
        if (classe.getFormation() != null)
            label += " (" + classe.getFormation().getType() + ")";
        return label;
    }

    @Override public String toString() { return getNomComplet(); }

    public int    getId()        { return id; }
    public String getNom()       { return nom; }
    public String getPrenom()    { return prenom; }
    public String getAdresse()   { return adresse; }
    public String getDob()       { return dob; }
    public String getPhone()     { return phone; }
    public String getEmail()     { return email; }
    public int    getId_classe() { return id_classe; }
    public Classe getClasse()    { return classe; }

    public void setId(int v)         { this.id = v; }
    public void setNom(String v)     { this.nom = v; }
    public void setPrenom(String v)  { this.prenom = v; }
    public void setAdresse(String v) { this.adresse = v; }
    public void setDob(String v)     { this.dob = v; }
    public void setPhone(String v)   { this.phone = v; }
    public void setEmail(String v)   { this.email = v; }
    public void setId_classe(int v)  { this.id_classe = v; }
    public void setClasse(Classe v)  { this.classe = v; }
}
