package cinema;

import bean.ClassFille;
import bean.ClassMAPTable;
import java.sql.Connection;

/**
 * Billet = FILLE d'une Reservation. ETAT : 1 = reserve, 11 = paye. Un billet annule est SUPPRIME.
 * IMPORTANT : ClassFille.nomClasseMere est STATIC (partage par toutes les filles de l'application) :
 * getNomClasseMere() / getLiaisonMere() sont surcharges pour ne jamais dependre de ce champ.
 * ClassFille.validerObject() ne fait rien : le passage a 11 se fait par marquerPaye().
 */
public class Billet extends ClassFille {
    private String id;
    private String idProjection;
    private String idPlace;
    private String idReservation;
    private double prix;

    public Billet() { setNomTable("CIN_BILLET"); }

    private boolean modif() { return "modif".equalsIgnoreCase(getMode()); }

    @Override public String getNomClasseMere() { return "cinema.Reservation"; }
    @Override public String getLiaisonMere() { return "idReservation"; }

    @Override public void construirePK(Connection c) throws Exception { preparePk("CBIL", "GETSEQCIN_BILLET"); setId(makePK(c)); }
    @Override public String getTuppleID() { return id; }
    @Override public String getAttributIDName() { return "id"; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getIdProjection() { return idProjection; }
    public void setIdProjection(String idProjection) { this.idProjection = idProjection; }
    public String getIdPlace() { return idPlace; }
    public void setIdPlace(String idPlace) { this.idPlace = idPlace; }
    public String getIdReservation() { return idReservation; }
    public void setIdReservation(String idReservation) { this.idReservation = idReservation; }
    public double getPrix() { return prix; }
    public void setPrix(double prix) throws Exception {
        if (prix < 0) throw new Exception("Le prix du billet ne peut pas etre negatif");
        this.prix = prix;
    }

    @Override
    public ClassMAPTable createObject(String u, Connection c) throws Exception {
        if (CinemaDb.vide(idProjection) || CinemaDb.vide(idPlace)) throw new Exception("Projection et place obligatoires");
        if (CinemaDb.vide(idReservation)) throw new Exception("Un billet est toujours rattache a une reservation");
        if (prix < 0) throw new Exception("Le prix du billet ne peut pas etre negatif");
        return super.createObject(u, c);
    }

    /** RG50, RG55 : le prix est fige ; un billet paye n'est plus modifiable. */
    @Override
    public int updateObject(String u, Connection c) throws Exception {
        if (!CinemaDb.vide(id) && CinemaDb.entier(c, "select ETAT from CIN_BILLET where ID = ?", id) >= 11)
            throw new Exception("Billet paye : modification impossible");
        return super.updateObject(u, c);
    }

    /** 1 -> 11. Passe par updateEtat car ClassFille.validerObject() retourne null sans rien faire. */
    public void marquerPaye(String u, Connection c) throws Exception {
        if (getEtat() != 1) throw new Exception("Billet non payable : etat " + getEtat());
        setMode("modif");
        CinemaDb.actionHistorique(this, "Paiement");
        updateEtat(u, c, 11);
    }

    /** RG54 : annuler un billet = le supprimer (avec historique). La mere doit etre a l'etat 1. */
    public void supprimer(String u, Connection c) throws Exception { deleteToTableWithHisto(u, c); }
}
