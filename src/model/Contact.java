package model;
public class Contact {
    private int id; private String nom,email,telephone,photo,fichier;
    public Contact(){}
    @Override public String toString(){return nom!=null?nom:"";}
    public int getId(){return id;} public String getNom(){return nom;} public String getEmail(){return email;}
    public String getTelephone(){return telephone;} public String getPhoto(){return photo;} public String getFichier(){return fichier;}
    public void setId(int v){id=v;} public void setNom(String v){nom=v;} public void setEmail(String v){email=v;}
    public void setTelephone(String v){telephone=v;} public void setPhoto(String v){photo=v;} public void setFichier(String v){fichier=v;}
}
