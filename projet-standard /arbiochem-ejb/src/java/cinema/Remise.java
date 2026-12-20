package cinema;

import bean.ClassMAPTable;
import java.sql.Connection;

public class Remise extends ClassMAPTable {
    private String id;
    private String idCategorieReservee;
    private int nombre;
    private double valeur;
    private String idCategorieRemisee;

    public Remise() { setNomTable("CIN_REMISE"); }

    private boolean modif() { return "modif".equalsIgnoreCase(getMode()); }

    @Override public void construirePK(Connection c) throws Exception {
        long seq = CinemaDb.entier(c, "select GETSEQCIN_REMISE.nextval from dual");
        setId("CRMS" + String.format("%05d", seq));
    }
    @Override public String getTuppleID() { return id; }
    @Override public String getAttributIDName() { return "id"; }
    @Override public String getValColLibelle() { return idCategorieReservee + " - " + nombre; }
    @Override public String[] getMotCles() { return new String[]{"id", "idCategorieReservee", "idCategorieRemisee"}; }
    @Override public String[] getValMotCles() { return new String[]{"id", "idCategorieReservee", "idCategorieRemisee"}; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getIdCategorieReservee() { return idCategorieReservee; }
    public void setIdCategorieReservee(String v) { this.idCategorieReservee = v; }
    public int getNombre() { return nombre; }
    public void setNombre(int v) throws Exception {
        if (modif() && v <= 0) throw new Exception("Le nombre de places de declenchement doit etre strictement positif");
        this.nombre = v;
    }
    public double getValeur() { return valeur; }
    public void setValeur(double v) throws Exception {
        if (modif() && (v <= 0 || v > 100)) throw new Exception("La remise doit etre comprise entre 0 et 100 pourcent");
        this.valeur = v;
    }
    public String getIdCategorieRemisee() { return idCategorieRemisee; }
    public void setIdCategorieRemisee(String v) { this.idCategorieRemisee = v; }

    @Override
    public ClassMAPTable createObject(String u, Connection c) throws Exception {
        if (CinemaDb.vide(idCategorieReservee) || CinemaDb.vide(idCategorieRemisee))
            throw new Exception("Les categories declencheuse et remisees sont obligatoires");
        if (nombre <= 0) throw new Exception("Le nombre de places de declenchement doit etre strictement positif");
        if (valeur <= 0 || valeur > 100) throw new Exception("La remise doit etre comprise entre 0 et 100 pourcent");
        if (idCategorieReservee.equals(idCategorieRemisee))
            throw new Exception("La categorie remisee doit etre differente de la categorie declencheuse");
        int n = CinemaDb.entier(c, "select count(*) from CIN_REMISE where IDCATEGORIERESERVEE = ? and IDCATEGORIEREMISEE = ?",
                idCategorieReservee, idCategorieRemisee);
        if (n > 0) throw new Exception("Une regle existe deja pour ces deux categories");
        return super.createObject(u, c);
    }

    @Override
    public int updateObject(String u, Connection c) throws Exception {
        if (CinemaDb.vide(idCategorieReservee) || CinemaDb.vide(idCategorieRemisee))
            throw new Exception("Les categories declencheuse et remisees sont obligatoires");
        if (nombre <= 0) throw new Exception("Le nombre de places de declenchement doit etre strictement positif");
        if (valeur <= 0 || valeur > 100) throw new Exception("La remise doit etre comprise entre 0 et 100 pourcent");
        if (CinemaDb.entier(c, "select count(*) from CIN_REMISE where IDCATEGORIERESERVEE = ? and IDCATEGORIEREMISEE = ? and ID <> ?",
                idCategorieReservee, idCategorieRemisee, id) > 0)
            throw new Exception("Une regle existe deja pour ces deux categories");
        return super.updateObject(u, c);
    }
}
