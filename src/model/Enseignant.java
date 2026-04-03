package model;
public class Enseignant {
    private int id; private String nom,prenom,adresse,dob,phone,email;
    public Enseignant(){}
    public String getNomComplet(){return nom+" "+prenom;}
    @Override public String toString(){return getNomComplet();}
    public int getId(){return id;} public String getNom(){return nom;} public String getPrenom(){return prenom;}
    public String getAdresse(){return adresse;} public String getDob(){return dob;}
    public String getPhone(){return phone;} public String getEmail(){return email;}
    public void setId(int v){id=v;} public void setNom(String v){nom=v;} public void setPrenom(String v){prenom=v;}
    public void setAdresse(String v){adresse=v;} public void setDob(String v){dob=v;}
    public void setPhone(String v){phone=v;} public void setEmail(String v){email=v;}
}
