package cinema;

import bean.ClassEtat;
import bean.ClassMAPTable;
import java.sql.Connection;
import java.sql.Date;

/** Paiement. ETAT : 1 = en cours, 11 = valide, 0 = annule. IDTIERS = CLIENT.ID. */
public class Paiement extends ClassEtat {
    private String id;
    private Date daty;
    private String heure;
    private double montant;
    private String idModePaiement;
    private String idCaisse;
    private String idTiers;
    private String idCaissier;
    private String detail;
    private String idVente;
    private String idAvoir;
    private boolean transitionInterne = false;

    public Paiement() { setNomTable("CIN_PAIEMENT"); }

    private boolean modif() { return "modif".equalsIgnoreCase(getMode()); }

    @Override public void construirePK(Connection c) throws Exception { preparePk("CPAI", "GETSEQCIN_PAIEMENT"); setId(makePK(c)); }
    @Override public String getTuppleID() { return id; }
    @Override public String getAttributIDName() { return "id"; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Date getDaty() { return daty; }
    public void setDaty(Date daty) { this.daty = daty; }
    public String getHeure() { return heure; }
    public void setHeure(String heure) { this.heure = heure; }
    public double getMontant() { return montant; }
    public void setMontant(double montant) throws Exception {
        if (modif() && montant <= 0) throw new Exception("Le montant du paiement doit etre strictement positif");
        this.montant = montant;
    }
    public String getIdModePaiement() { return idModePaiement; }
    public void setIdModePaiement(String v) { this.idModePaiement = v; }
    public String getIdCaisse() { return idCaisse; }
    public void setIdCaisse(String v) { this.idCaisse = v; }
    public String getIdTiers() { return idTiers; }
    public void setIdTiers(String v) { this.idTiers = v; }
    public String getIdCaissier() { return idCaissier; }
    public void setIdCaissier(String v) { this.idCaissier = v; }
    public String getDetail() { return detail; }
    public void setDetail(String v) { this.detail = v; }
    /** Facture du paiement = VENTE.ID (vente.Vente). */
    public String getIdVente() { return idVente; }
    public void setIdVente(String v) { this.idVente = v; }
    /** Avoir genere par l'annulation du paiement (AvoirFC). */
    public String getIdAvoir() { return idAvoir; }
    public void setIdAvoir(String v) { this.idAvoir = v; }

    @Override
    public ClassMAPTable createObject(String u, Connection c) throws Exception {
        if (montant <= 0) throw new Exception("Le montant du paiement doit etre strictement positif");
        if (CinemaDb.vide(idModePaiement) || CinemaDb.vide(idCaisse) || CinemaDb.vide(idTiers))
            throw new Exception("Mode de paiement, caisse et client obligatoires");
        return super.createObject(u, c);
    }

    /** RG65 : la validation exige la transaction de l'appelant (une methode du framework sans connexion ouvre la sienne). */
    @Override
    public Object validerObject(String u, Connection c) throws Exception {
        if (c == null) throw new Exception("Connexion transactionnelle obligatoire pour valider un paiement");
        return super.validerObject(u, c);
    }

    @Override
    public int updateObject(String u, Connection c) throws Exception {
        if (!transitionInterne && !CinemaDb.vide(id)) {
            if (CinemaDb.entier(c, "select ETAT from CIN_PAIEMENT where ID = ?", id) >= 11)
                throw new Exception("Paiement valide : modification impossible");
        }
        return super.updateObject(u, c);
    }

    /** RG68, RG70 : passage de 11 a 0 (ClassEtat.annuler refuserait un objet deja valide). */
    public void marquerAnnule(String u, Connection c) throws Exception {
        if (getEtat() != 11) throw new Exception("Seul un paiement valide peut etre annule");
        setMode("modif");
        setEtat(0);
        CinemaDb.actionHistorique(this, "Annulation du paiement");
        transitionInterne = true;
        try { updateObject(u, c); } finally { transitionInterne = false; }
    }
}
