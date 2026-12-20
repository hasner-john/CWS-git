package cinema;

import bean.ClassMAPTable;
import java.sql.Connection;

public class Categorie extends ClassMAPTable {
    private String id;
    private String nom;
    private double prix;

    public Categorie() { setNomTable("CIN_CATEGORIE"); }

    private boolean modif() { return "modif".equalsIgnoreCase(getMode()); }

    @Override public void construirePK(Connection c) throws Exception { preparePk("CCAT", "GETSEQCIN_CATEGORIE"); setId(makePK(c)); }
    @Override public String getTuppleID() { return id; }
    @Override public String getAttributIDName() { return "id"; }
    @Override public String getValColLibelle() { return nom; }
    @Override public String[] getMotCles() { return new String[]{"id", "nom"}; }
    @Override public String[] getValMotCles() { return new String[]{"id", "nom"}; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) throws Exception {
        if (modif() && CinemaDb.vide(nom)) throw new Exception("Le nom de la categorie est obligatoire");
        this.nom = nom;
    }
    public double getPrix() { return prix; }
    public void setPrix(double prix) throws Exception {
        if (modif() && prix <= 0) throw new Exception("Le prix doit etre strictement positif");
        this.prix = prix;
    }
}
