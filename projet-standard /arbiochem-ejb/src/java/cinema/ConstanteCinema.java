package cinema;

/** Constantes du module cinema. A RENSEIGNER avant la mise en service. */
public class ConstanteCinema {
    /** IDROLE de l'administrateur (valeur reelle de UTILISATEUR.IDROLE). */
    public static final String ROLE_ADMIN = "dg";
    /** CAISSE.ID de la caisse du cinema. */
    public static final String ID_CAISSE = "CAI1009";
    /** CLIENT.ID du "client de passage" (acheteur absent de CLIENT) ; doit avoir un COMPTE comptable. */
    public static final String ID_CLIENT_PASSAGE = "CLT_PASSAGE_CINEMA";
    /** MODEPAIEMENT.ID par defaut (especes). */
    public static final String ID_MODE_PAIEMENT_DEFAUT = "0002";
    public static final String DEVISE = "AR";
    // ---- Facturation : vente.Vente / vente.VenteDetails (memes tables et memes regles que vente-liste.jsp) ----
    /** MAGASIN.ID du cinema : obligatoire, Vente.genererSousEcriture lit idMagasin pour choisir le compte. */
    public static final String ID_MAGASIN = "MAGA0009";
    /** VENTE_DETAILS.COMPTE : compte de produit des billets (obligatoire : utilise par l'ecriture comptable). */
    public static final String COMPTE_PRODUIT = "701000";
    /** AS_INGREDIENTS.ID du produit "billet" s'il existe (facultatif ; s'il est renseigne il doit exister). */
    public static final String ID_PRODUIT_BILLET = "INGR0000100";
    /** TVA des billets en pourcent. 0 = prix de billet sans TVA ; sinon le PU HT est prix / (1 + TVA/100). */
    public static final double TVA_BILLET = 0;

    /** Duree de validite d'une reservation (limitee au debut de la seance). */
    public static final int DUREE_RESERVATION_MIN = 60;
}
