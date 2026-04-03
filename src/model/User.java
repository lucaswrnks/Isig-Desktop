package model;
public class User {
    private int id; private String username,email,nom,prenom,role,status,phone,adresse;
    public User(){}
    @Override public String toString(){return username!=null?username:"";}
    public int getId(){return id;} public String getUsername(){return username;} public String getEmail(){return email;}
    public String getNom(){return nom;} public String getPrenom(){return prenom;} public String getRole(){return role;}
    public String getStatus(){return status;} public String getPhone(){return phone;} public String getAdresse(){return adresse;}
    public void setId(int v){id=v;} public void setUsername(String v){username=v;} public void setEmail(String v){email=v;}
    public void setNom(String v){nom=v;} public void setPrenom(String v){prenom=v;} public void setRole(String v){role=v;}
    public void setStatus(String v){status=v;} public void setPhone(String v){phone=v;} public void setAdresse(String v){adresse=v;}
}
