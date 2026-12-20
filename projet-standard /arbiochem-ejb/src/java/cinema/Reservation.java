package cinema;

import bean.ClassMAPTable;
import bean.ClassMere;
import java.sql.Connection;
import java.sql.Date;
import java.util.List;

/**
 * Reservation = MERE de ses billets (Billet = fille). ETAT : 1 = en attente, 11 = payee, 0 = annulee ou expiree.
 * Le guichet cree lui aussi une reservation, payee dans la foulee (meme transaction).
 */
public class Reservation extends ClassMere {
    private String id;
    private String idProjection;
    private String idClient;
    private String nom;
    private String telephone;
    private Date datyReservation;
    private String heureReservation;
    private Date datyExpiration;
    private String heureExpiration;
    private boolean transitionInterne = false;

    public Reservation() throws Exception {
        setNomTable("CIN_RESERVATION");
        setLiaisonFille("idReservation");
        setNomClasseFille("cinema.Billet");
    }

    @Override public String getNomClasseFille() { return "cinema.Billet"; }
    @Override public String getLiaisonFille() { return "idReservation"; }

    @Override public void construirePK(Connection c) throws Exception { preparePk("CRSV", "GETSEQCIN_RESERVATION"); setId(makePK(c)); }
    @Override public String getTuppleID() { return id; }
    @Override public String getAttributIDName() { return "id"; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getIdProjection() { return idProjection; }
    public void setIdProjection(String idProjection) { this.idProjection = idProjection; }
    public String getIdClient() { return idClient; }
    public void setIdClient(String idClient) { this.idClient = idClient; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public Date getDatyReservation() { return datyReservation; }
    public void setDatyReservation(Date d) { this.datyReservation = d; }
    public String getHeureReservation() { return heureReservation; }
    public void setHeureReservation(String h) { this.heureReservation = h; }
    public Date getDatyExpiration() { return datyExpiration; }
    public void setDatyExpiration(Date d) { this.datyExpiration = d; }
    public String getHeureExpiration() { return heureExpiration; }
    public void setHeureExpiration(String h) { this.heureExpiration = h; }

    /** RG37-38 : client inscrit, ou nom + telephone. */
    @Override
    public ClassMAPTable createObject(String u, Connection c) throws Exception {
        if (CinemaDb.vide(idProjection)) throw new Exception("La projection est obligatoire");
        if (CinemaDb.vide(idClient) && (CinemaDb.vide(nom) || CinemaDb.vide(telephone)))
            throw new Exception("Client, ou nom et telephone, obligatoires");
        return super.createObject(u, c);
    }

    /** RG47 : verrou cote serveur, relu en base (le formulaire ne peut pas le contourner). */
    @Override
    public int updateObject(String u, Connection c) throws Exception {
        if (!transitionInterne && !CinemaDb.vide(id)) {
            if (CinemaDb.entier(c, "select ETAT from CIN_RESERVATION where ID = ?", id) >= 11)
                throw new Exception("Reservation payee : modification impossible");
        }
        return super.updateObject(u, c);
    }

    private void passerAAnnule(String u, Connection c, String motif) throws Exception {
        setMode("modif");
        setEtat(0);
        CinemaDb.actionHistorique(this, motif);
        transitionInterne = true;
        try { updateObject(u, c); } finally { transitionInterne = false; }
    }

    /** Les billets (filles) sont supprimes tant que la mere est encore en attente (ClassFille refuse sinon). */
    private void supprimerBillets(String u, Connection c) throws Exception {
        List<String[]> l = CinemaDb.lignes(c, "select ID from CIN_BILLET where IDRESERVATION = ?", id);
        for (String[] b : l) {
            Billet bi = (Billet) new Billet().getById(b[0], "CIN_BILLET", c);
            bi.supprimer(u, c);
        }
    }

    /** RG43-44 : annulation manuelle ou expiration d'une reservation EN ATTENTE ; les billets sont supprimes. */
    public void annulerEtLiberer(String u, Connection c, String motif) throws Exception {
        if (getEtat() != 1) throw new Exception("Seule une reservation en attente peut etre annulee");
        supprimerBillets(u, c);
        passerAAnnule(u, c, motif);
    }

    /** Passage 1 -> 11 lorsque tous les billets sont payes (RG42). N'utilise pas validerObject de la mere. */
    public void marquerPayee(String u, Connection c) throws Exception {
        if (getEtat() != 1) throw new Exception("Reservation non payable : etat " + getEtat());
        setMode("modif");
        CinemaDb.actionHistorique(this, "Paiement integral");
        updateEtat(u, c, 11);
    }

    /**
     * RG68, etape 1 : ClassFille interdit de supprimer un billet dont la mere est deja validee.
     * La reservation payee repasse donc en attente (1) AVANT la suppression des billets.
     */
    public void preparerAnnulationPaiement(String u, Connection c) throws Exception {
        if (getEtat() == 11) {
            transitionInterne = true;
            try { annulerVisa(u, c); } finally { transitionInterne = false; }
        }
    }

    /** RG68, etape 2 : plus aucun billet -> annulee (0) ; sinon elle reste en attente avec ses billets restants. */
    public void apresAnnulationPaiement(String u, Connection c) throws Exception {
        if (CinemaDb.entier(c, "select count(*) from CIN_BILLET where IDRESERVATION = ?", id) == 0)
            passerAAnnule(u, c, "Annulation du paiement");
    }
}
