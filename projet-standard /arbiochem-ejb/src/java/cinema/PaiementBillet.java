package cinema;

import bean.ClassMAPTable;
import java.sql.Connection;

public class PaiementBillet extends ClassMAPTable {
    private String id;
    private String idPaiement;
    private String idBillet;
    private double montant;

    public PaiementBillet() { setNomTable("CIN_PAIEMENT_BILLET"); }

    @Override public void construirePK(Connection c) throws Exception { preparePk("CPBL", "GETSEQCIN_PAIEMENT_BILLET"); setId(makePK(c)); }
    @Override public String getTuppleID() { return id; }
    @Override public String getAttributIDName() { return "id"; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getIdPaiement() { return idPaiement; }
    public void setIdPaiement(String idPaiement) { this.idPaiement = idPaiement; }
    public String getIdBillet() { return idBillet; }
    public void setIdBillet(String idBillet) { this.idBillet = idBillet; }
    public double getMontant() { return montant; }
    public void setMontant(double montant) { this.montant = montant; }

    /** Suppression avec historique (utilisee uniquement par l'annulation d'un paiement). */
    public void supprimer(String u, Connection c) throws Exception { deleteToTableWithHisto(u, c); }
}
