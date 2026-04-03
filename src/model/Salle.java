package model;
public class Salle {
    private int id,nombre_chaises; private String numero,description;
    public Salle(){}
    @Override public String toString(){return "Salle "+numero+" ("+nombre_chaises+" places)";}
    public int getId(){return id;} public String getNumero(){return numero;} public String getDescription(){return description;}
    public int getNombre_chaises(){return nombre_chaises;}
    public void setId(int v){id=v;} public void setNumero(String v){numero=v;} public void setDescription(String v){description=v;}
    public void setNombre_chaises(int v){nombre_chaises=v;}
}
