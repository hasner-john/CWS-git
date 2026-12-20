package cinema.service;

import cinema.Billet;
import cinema.CinemaDb;
import cinema.ConstanteCinema;
import cinema.Paiement;
import cinema.PaiementBillet;
import cinema.Place;
import cinema.Reservation;
import avoir.AvoirFC;
import avoir.AvoirFCFille;
import bean.CGenUtil;
import caisse.MvtCaisse;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import user.UserEJB;
import utilitaire.Utilitaire;
import utils.ConstanteSocobis;
import vente.Vente;
import vente.VenteDetails;

import vente.InsertionVente;
import vente.VenteDetailsArbiochem;

/**
 * Operations metier du cinema. REGLES :
 *  - toutes les methodes qui ecrivent exigent une transaction (autoCommit = false) fournie par l'appelant,
 *    qui fait commit/rollback : une seule Connection passee a TOUTES les methodes du framework (RG92) ;
 *  - aucune valeur (prix, montant, etat) n'est lue d'un formulaire : tout est relu en base ;
 *  - les verrous FOR UPDATE passent par JDBC direct.
 */
public class CinemaService {

    // ================= Utilitaires =================

    public static void verifierAdmin(UserEJB u) throws Exception {
        if (u == null || u.getUser() == null) throw new Exception("Session expiree : se reconnecter");
        String role = u.getUser().getIdrole();
        if (role == null || !role.equalsIgnoreCase(ConstanteCinema.ROLE_ADMIN))
            throw new Exception("Acces reserve a l'administrateur. Rl"+ConstanteCinema.ROLE_ADMIN+" rol:"+role);
    }

    public static String idUtilisateur(UserEJB u) { return u.getUser().getTuppleID(); }

    private static void exigerTransaction(Connection c) throws Exception {
        if (c == null || c.getAutoCommit())
            throw new Exception("Transaction obligatoire : la connexion doit etre en autoCommit=false");
    }

    private static String[] distincts(String[] ids, String quoi) throws Exception {
        if (ids == null) throw new Exception("Au moins " + quoi + " est obligatoire");
        List<String> r = new ArrayList<String>();
        for (String s : ids) {
            if (CinemaDb.vide(s)) continue;
            String t = s.trim();
            if (r.contains(t)) throw new Exception("Doublon dans la demande : " + t);
            r.add(t);
        }
        if (r.isEmpty()) throw new Exception("Au moins " + quoi + " est obligatoire");
        return r.toArray(new String[r.size()]);
    }

    private static void verrouillerProjection(Connection c, String idProjection) throws Exception {
        if (CinemaDb.vide(idProjection)) throw new Exception("La projection est obligatoire");
        if (CinemaDb.un(c, "select ID from CIN_PROJECTION where ID = ? for update", idProjection) == null)
            throw new Exception("Projection introuvable : " + idProjection);
        if (CinemaDb.entier(c, "select AVENIR from CIN_PROJECTION_CPL where ID = ?", idProjection) != 1)
            throw new Exception("La projection a deja commence : reservation et vente impossibles");
    }

    private static double prixPlace(Connection c, String idProjection, String idPlace) throws Exception {
        String v = CinemaDb.un(c, "select cat.PRIX from CIN_PLACE p join CIN_PROJECTION pr on pr.IDSALLE = p.IDSALLE "
                + "join CIN_CATEGORIE cat on cat.ID = p.IDCATEGORIE where pr.ID = ? and p.ID = ?", idProjection, idPlace);
        if (v == null) throw new Exception("Place invalide pour cette projection : " + idPlace);
        return Double.parseDouble(v);
    }

    private static String categoriePlace(Connection c, String idProjection, String idPlace) throws Exception {
        String v = CinemaDb.un(c, "select cat.ID from CIN_PLACE p join CIN_PROJECTION pr on pr.IDSALLE = p.IDSALLE "
                + "join CIN_CATEGORIE cat on cat.ID = p.IDCATEGORIE where pr.ID = ? and p.ID = ?", idProjection, idPlace);
        if (v == null) throw new Exception("Categorie invalide pour cette place : " + idPlace);
        return v;
    }

    /**
     * Applique les remises configurables sur les places d'une meme reservation.
     * Une regle est active uniquement si le nombre de places de sa categorie
     * declencheuse est atteint ou depasse. Si plusieurs regles ciblent la meme
     * categorie, la remise active la plus forte est retenue.
     */
    private static double[] appliquerRemises(Connection c, String[] places, double[] prix) throws Exception {
        double[] result = new double[prix.length];
        String[] categories = new String[prix.length];
        java.util.Map<String, Integer> compte = new java.util.HashMap<String, Integer>();
        java.util.Map<String, Integer> premierePlaceCible = new java.util.HashMap<String, Integer>();
        for (int i = 0; i < places.length; i++) {
            result[i] = prix[i];
            categories[i] = CinemaDb.un(c,
                    "select cat.ID from CIN_PLACE p join CIN_CATEGORIE cat on cat.ID = p.IDCATEGORIE where p.ID = ?",
                    places[i]);
            if (categories[i] == null) throw new Exception("Categorie introuvable pour la place : " + places[i]);
            Integer n = compte.get(categories[i]);
            compte.put(categories[i], n == null ? 1 : n + 1);
            if (!premierePlaceCible.containsKey(categories[i])) {
                premierePlaceCible.put(categories[i], i);
            }
        }

        for (String[] r : CinemaDb.lignes(c,
                "select IDCATEGORIERESERVEE, NOMBRE, VALEUR, IDCATEGORIEREMISEE from CIN_REMISE")) {
            Integer n = compte.get(r[0]);
            if (n == null || n.intValue() < Integer.parseInt(r[1])) continue;
            double pourcentage = Double.parseDouble(r[2]);
            String cible = r[3];
            Integer iCible = premierePlaceCible.get(cible);
            if (iCible != null) {
                int i = iCible.intValue();
                double candidate = result[i] * (1.0 - pourcentage / 100.0);
                if (candidate < result[i]) result[i] = candidate;
            }
        }
        for (int i = 0; i < result.length; i++)
            result[i] = Math.round(result[i] * 100.0) / 100.0;
        return result;
    }

    private static void verifierLibre(Connection c, String idProjection, String idPlace) throws Exception {
        if (CinemaDb.entier(c, "select count(*) from CIN_BILLET where IDPROJECTION = ? and IDPLACE = ?", idProjection, idPlace) > 0) {
            String num = CinemaDb.un(c, "select NUMERO from CIN_PLACE where ID = ?", idPlace);
            throw new Exception("Place deja prise : " + (num == null ? idPlace : num));
        }
    }

    private static String[] maintenant(Connection c) throws Exception {
        return CinemaDb.lignes(c, "select to_char(LOCALTIMESTAMP,'YYYY-MM-DD'), to_char(LOCALTIMESTAMP,'HH24:MI:SS') from dual").get(0);
    }

    /**
     * Mouvement de caisse STANDARD (caisse.MvtCaisse) : origine = la facture (VNT...) pour un encaissement,
     * l'avoir (AVRFC...) pour un remboursement. Les regles existantes s'appliquent (liaison de paiement,
     * previsions, ecriture comptable, lettrage avec l'ecriture de la facture).
     * CREDIT = entree d'argent, DEBIT = sortie.
     */
    private static void mouvementCaisse(String u, Connection c, boolean entree, String idOrigine, double montant,
                                        String idCaisse, String idTiers, String idMode, String designation) throws Exception {
        MvtCaisse m = new MvtCaisse();
        m.setIdCaisse(idCaisse);
        m.setIdTiers(idTiers);
        m.setIdModePaiement(idMode);
        m.setIdDevise(ConstanteCinema.DEVISE);
        m.setTaux(1);
        m.setIdOrigine(idOrigine);
        m.setReference(idOrigine);
        m.setDaty(Utilitaire.dateDuJourSql());
        m.setDatycomptabilisation(Utilitaire.dateDuJourSql());
        m.setIdCaissier(u);
        m.setDesignation(designation);
        if (entree) { m.setCredit(montant); m.setDebit(0); }
        else        { m.setDebit(montant);  m.setCredit(0); }
        m.createObject(u, c);
        m.validerObject(u, c);
        String etat = CinemaDb.un(c, "select ETAT from MOUVEMENTCAISSE where ID = ?", m.getTuppleID());
        if (etat == null || Integer.parseInt(etat) != 11)
            throw new Exception("Le mouvement de caisse n'a pas ete valide (etat " + etat + ")");
    }

    // ================= Places =================

    private static String lettre(int l) {
        StringBuilder s = new StringBuilder();
        while (l > 0) {
            int r = (l - 1) % 26;
            s.insert(0, (char) ('A' + r));
            l = (l - 1) / 26;
        }
        return s.toString();
    }

    /** RG17 : genere (ou complete) les places d'une salle. Retourne le nombre de places creees. */
    public static int genererPlaces(String u, Connection c, String idSalle, String idCategorie) throws Exception {
        exigerTransaction(c);
        List<String[]> d = CinemaDb.lignes(c, "select NBLIGNE, NBCOLONNE from CIN_SALLE where ID = ? for update", idSalle);
        if (d.isEmpty()) throw new Exception("Salle introuvable : " + idSalle);
        if (CinemaDb.entier(c, "select count(*) from CIN_CATEGORIE where ID = ?", idCategorie) == 0)
            throw new Exception("Categorie introuvable : " + idCategorie);
        int nl = Integer.parseInt(d.get(0)[0]);
        int nc = Integer.parseInt(d.get(0)[1]);
        Set<String> existantes = new LinkedHashSet<String>();
        for (String[] p : CinemaDb.lignes(c, "select LIGNE, COLONNE from CIN_PLACE where IDSALLE = ?", idSalle))
            existantes.add(p[0] + "," + p[1]);
        int n = 0;
        for (int l = 1; l <= nl; l++) {
            for (int col = 1; col <= nc; col++) {
                if (existantes.contains(l + "," + col)) continue;
                Place p = new Place();
                p.setIdSalle(idSalle);
                p.setIdCategorie(idCategorie);
                p.setNumero(lettre(l) + col);
                p.setLigne(l);
                p.setColonne(col);
                p.createObject(u, c);
                n++;
            }
        }
        return n;
    }

    // ================= Expiration =================

    /** RG44 : annule les reservations en attente dont la limite est depassee (idProjection null = toutes). */
    public static int expirerEchues(String u, Connection c, String idProjection) throws Exception {
        exigerTransaction(c);
        List<String[]> l = CinemaDb.vide(idProjection)
                ? CinemaDb.lignes(c, "select ID from CIN_RESERVATION_CPL where ECHUE = 1")
                : CinemaDb.lignes(c, "select ID from CIN_RESERVATION_CPL where ECHUE = 1 and IDPROJECTION = ?", idProjection);
        int n = 0;
        for (String[] r : l) {
            String etat = CinemaDb.un(c, "select ETAT from CIN_RESERVATION where ID = ? for update", r[0]);
            if (etat == null || Integer.parseInt(etat) != 1) continue;          // payee ou deja annulee entre-temps (RG45)
            Reservation res = (Reservation) new Reservation().getById(r[0], "CIN_RESERVATION", c);
            res.annulerEtLiberer(u, c, "Expiration");
            n++;
        }
        return n;
    }

    // ================= Reservation =================

    /** RG36-41, RG93 : cree une reservation et un billet RESERVE par place. Retourne l'id de la reservation. */
    public static String reserver(String u, Connection c, String idProjection, String idClient, String nom, String tel,
                                  String[] idPlaces, int dureeMin) throws Exception {
        exigerTransaction(c);
        String[] places = distincts(idPlaces, "une place");
        boolean inscrit = !CinemaDb.vide(idClient);
        if (!inscrit && (CinemaDb.vide(nom) || CinemaDb.vide(tel)))
            throw new Exception("Nom et telephone obligatoires pour une personne non inscrite");
        verrouillerProjection(c, idProjection);
        expirerEchues(u, c, idProjection);
        double[] prix = new double[places.length];
        for (int i = 0; i < places.length; i++) {
            prix[i] = prixPlace(c, idProjection, places[i]);
            verifierLibre(c, idProjection, places[i]);
        }
        prix = appliquerRemises(c, places, prix);
        if (dureeMin <= 0) dureeMin = ConstanteCinema.DUREE_RESERVATION_MIN;
        String[] now = maintenant(c);
        String[] exp = CinemaDb.lignes(c,
                "select to_char(least(LOCALTIMESTAMP + numtodsinterval(?, 'MINUTE'), DEBUT_TS), 'YYYY-MM-DD'), "
              + "to_char(least(LOCALTIMESTAMP + numtodsinterval(?, 'MINUTE'), DEBUT_TS), 'HH24:MI:SS') "
              + "from CIN_PROJECTION_CPL where ID = ?", dureeMin, dureeMin, idProjection).get(0);

        Reservation r = new Reservation();
        r.setIdProjection(idProjection);
        if (inscrit) r.setIdClient(idClient.trim());
        else { r.setNom(nom.trim()); r.setTelephone(tel.trim()); }
        r.setDatyReservation(java.sql.Date.valueOf(now[0]));
        r.setHeureReservation(now[1]);
        r.setDatyExpiration(java.sql.Date.valueOf(exp[0]));
        r.setHeureExpiration(exp[1]);
        r.createObject(u, c);
        String idRes = r.getTuppleID();

        for (int i = 0; i < places.length; i++) {
            Billet b = new Billet();
            b.setIdProjection(idProjection);
            b.setIdPlace(places[i]);
            b.setIdReservation(idRes);
            b.setPrix(prix[i]);                      // prix de la categorie a cet instant, fige (RG50)
            b.createObject(u, c);
        }
        return idRes;
    }

    /** RG43 : annulation manuelle d'une reservation en attente. */
    public static void annulerReservation(String u, Connection c, String idReservation) throws Exception {
        exigerTransaction(c);
        String etat = CinemaDb.un(c, "select ETAT from CIN_RESERVATION where ID = ? for update", idReservation);
        if (etat == null) throw new Exception("Reservation introuvable : " + idReservation);
        if (Integer.parseInt(etat) != 1)
            throw new Exception("Seule une reservation en attente peut etre annulee (une reservation payee ne s'annule que par son paiement)");
        Reservation res = (Reservation) new Reservation().getById(idReservation, "CIN_RESERVATION", c);
        res.annulerEtLiberer(u, c, "Annulation manuelle");
    }

    // ================= Vente et paiement =================

    /**
     * Vente directe au guichet = RESERVER puis PAYER dans la meme transaction (un billet est toujours la fille
     * d'une reservation). Sans identite, la reservation est faite au nom du client de passage.
     */
    public static String vendreGuichet(String u, Connection c, String idProjection, String[] idPlaces,
                                       String idClient, String nom, String tel,
                                       String idModePaiement, String idCaisse) throws Exception {
        exigerTransaction(c);
        if (CinemaDb.vide(idClient) && (CinemaDb.vide(nom) || CinemaDb.vide(tel)))
            idClient = ConstanteCinema.ID_CLIENT_PASSAGE;
        String idRes = reserver(u, c, idProjection, idClient, nom, tel, idPlaces, ConstanteCinema.DUREE_RESERVATION_MIN);
        return payerReservation(u, c, idRes, idModePaiement, idCaisse, null);
    }

    /** Paiement de tous les billets en attente d'une reservation. */
    public static String payerReservation(String u, Connection c, String idReservation,
                                          String idModePaiement, String idCaisse, String idTiers) throws Exception {
        exigerTransaction(c);
        expirerEchues(u, c, null);
        String etat = CinemaDb.un(c, "select ETAT from CIN_RESERVATION where ID = ? for update", idReservation);
        if (etat == null) throw new Exception("Reservation introuvable ou expiree : " + idReservation);
        if (Integer.parseInt(etat) != 1) throw new Exception("Reservation non payable (deja payee ou annulee)");
        if (CinemaDb.vide(idTiers)) idTiers = CinemaDb.un(c, "select IDCLIENT from CIN_RESERVATION where ID = ?", idReservation);
        List<String[]> b = CinemaDb.lignes(c, "select ID from CIN_BILLET where IDRESERVATION = ? and ETAT = 1", idReservation);
        if (b.isEmpty()) throw new Exception("Aucun billet a payer pour cette reservation");
        String[] ids = new String[b.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = b.get(i)[0];
        return payerBillets(u, c, ids, idModePaiement, idCaisse, idTiers);
    }

    /**
     * RG60-65 : paiement integral de billets. Une seule transaction : paiement 11, lignes, billets 11,
     * reservation 11 si tous ses billets sont payes, UN mouvement de caisse d'entree cree et valide.
     * Le montant est calcule ICI (somme des prix relus en base), jamais lu d'un formulaire.
     */
    public static String payerBillets(String u, Connection c, String[] idBillets,
                                      String idModePaiement, String idCaisse, String idTiers) throws Exception {
        exigerTransaction(c);
        String[] ids = distincts(idBillets, "un billet");
        if (CinemaDb.vide(idModePaiement)) idModePaiement = ConstanteCinema.ID_MODE_PAIEMENT_DEFAUT;
        if (CinemaDb.vide(idCaisse)) idCaisse = ConstanteCinema.ID_CAISSE;
        if (CinemaDb.vide(idTiers)) idTiers = ConstanteCinema.ID_CLIENT_PASSAGE;
        if (CinemaDb.vide(idModePaiement) || CinemaDb.vide(idCaisse))
            throw new Exception("Mode de paiement et caisse obligatoires");

        expirerEchues(u, c, null);

        Billet[] billets = new Billet[ids.length];
        Set<String> reservations = new LinkedHashSet<String>();
        double total = 0;
        for (int i = 0; i < ids.length; i++) {
            String etat = CinemaDb.un(c, "select ETAT from CIN_BILLET where ID = ? for update", ids[i]);
            if (etat == null) throw new Exception("Billet introuvable (supprime ou reservation expiree) : " + ids[i]);
            if (Integer.parseInt(etat) != 1) throw new Exception("Billet deja paye ou non payable : " + ids[i]);
            billets[i] = (Billet) new Billet().getById(ids[i], "CIN_BILLET", c);
            total += billets[i].getPrix();
            if (!CinemaDb.vide(billets[i].getIdReservation())) reservations.add(billets[i].getIdReservation());
        }
        total = Math.round(total * 100.0) / 100.0;
        for (String r : reservations) {
            String er = CinemaDb.un(c, "select ETAT from CIN_RESERVATION where ID = ? for update", r);
            if (er == null || Integer.parseInt(er) != 1) throw new Exception("Reservation non payable : " + r);
        }
        // une facture (vente.Vente) par reservation : un paiement couvre TOUS les billets d'UNE reservation
        if (reservations.size() != 1) throw new Exception("Un paiement concerne une seule reservation");
        String idReservation = reservations.iterator().next();
        if (CinemaDb.entier(c, "select count(*) from CIN_BILLET where IDRESERVATION = ? and ETAT = 1", idReservation) != ids.length)
            throw new Exception("Le paiement doit couvrir tous les billets de la reservation (une facture par reservation)");

        // instantane lisible, conserve meme si les billets sont supprimes plus tard
        StringBuilder detail = new StringBuilder("Places:");
        Set<String> seances = new LinkedHashSet<String>();
        for (int i = 0; i < ids.length; i++) {
            detail.append(i == 0 ? " " : ";").append(CinemaDb.un(c, "select NUMERO from CIN_PLACE where ID = ?", billets[i].getIdPlace()));
            seances.add(CinemaDb.un(c, "select FILMLIB || ' ' || to_char(DEBUT_TS, 'DD/MM/YYYY HH24:MI') from CIN_PROJECTION_CPL where ID = ?", billets[i].getIdProjection()));
        }
        for (String s : seances) detail.append(" | ").append(s);
        String det = detail.length() > 1000 ? detail.substring(0, 1000) : detail.toString();

        String[] now = maintenant(c);
        Paiement p = new Paiement();
        p.setDaty(java.sql.Date.valueOf(now[0]));
        p.setHeure(now[1]);
        p.setMontant(total);
        p.setIdModePaiement(idModePaiement);
        p.setIdCaisse(idCaisse);
        p.setIdTiers(idTiers);
        p.setIdCaissier(u);
        p.setDetail(det);
        p.createObject(u, c);
        String idPaiement = p.getTuppleID();

        for (int i = 0; i < ids.length; i++) {
            PaiementBillet pb = new PaiementBillet();
            pb.setIdPaiement(idPaiement);
            pb.setIdBillet(ids[i]);
            pb.setMontant(billets[i].getPrix());
            pb.createObject(u, c);
        }
        double lignes = CinemaDb.decimal(c, "select nvl(sum(MONTANT), 0) from CIN_PAIEMENT_BILLET where IDPAIEMENT = ?", idPaiement);
        if (Math.abs(lignes - total) > 0.005) throw new Exception("Somme des lignes (" + lignes + ") differente du montant (" + total + ")");

        p.validerObject(u, c);
        if (CinemaDb.entier(c, "select ETAT from CIN_PAIEMENT where ID = ?", idPaiement) != 11)
            throw new Exception("Le paiement n'a pas pu etre valide");

        for (int i = 0; i < ids.length; i++) billets[i].marquerPaye(u, c);

        Reservation res = (Reservation) new Reservation().getById(idReservation, "CIN_RESERVATION", c);
        res.marquerPayee(u, c);                                              // RG42 : tous les billets sont payes
        String idVente = facturer(u, c, idReservation, idTiers, idModePaiement);             // facture = vente.Vente, ecriture comptable generee
        CinemaDb.maj(c, "update CIN_PAIEMENT set IDVENTE = ? where ID = ?", idVente, idPaiement);
        mouvementCaisse(u, c, true, idVente, total, idCaisse, idTiers, idModePaiement,
                "Encaissement de la facture " + idVente);
        return idPaiement;
    }

    /**
     * RG68 : annulation d'un paiement VALIDE. Une seule transaction :
     *  1. la facture est annulee par un AVOIR (regle du module de facturation, comme Vente.annulerFacture, SANS commit) ;
     *  2. sortie de caisse (remboursement de l'avoir) ;
     *  3. reservation payee remise en attente (ClassFille interdit de toucher aux billets d'une mere validee) ;
     *  4. lignes et billets supprimes ; 5. reservation annulee s'il ne lui reste aucun billet ; 6. paiement a l'etat 0.
     */
    public static void annulerPaiement(String u, Connection c, String idPaiement) throws Exception {
        exigerTransaction(c);
        List<String[]> l = CinemaDb.lignes(c,
                "select ETAT, MONTANT, IDCAISSE, IDTIERS, IDMODEPAIEMENT, IDVENTE, IDAVOIR from CIN_PAIEMENT where ID = ? for update", idPaiement);
        if (l.isEmpty()) throw new Exception("Paiement introuvable : " + idPaiement);
        String[] p = l.get(0);
        if (Integer.parseInt(p[0]) != 11) throw new Exception("Seul un paiement valide peut etre annule");
        if (CinemaDb.vide(p[5])) throw new Exception("Facture du paiement introuvable");
        if (!CinemaDb.vide(p[6])) throw new Exception("Ce paiement a deja ete rembourse (avoir " + p[6] + ")");

        List<String[]> bl = CinemaDb.lignes(c,
                "select pb.ID, pb.IDBILLET, b.IDRESERVATION from CIN_PAIEMENT_BILLET pb join CIN_BILLET b on b.ID = pb.IDBILLET where pb.IDPAIEMENT = ?", idPaiement);
        Set<String> reservations = new LinkedHashSet<String>();
        for (String[] r : bl) reservations.add(r[2]);

        AvoirFC avoir = genererAvoirSansCommit(u, c, p[5]);
        avoir.validerObject(u, c);
        String idAvoir = avoir.getId();

        mouvementCaisse(u, c, false, idAvoir, Double.parseDouble(p[1]), p[2], p[3], p[4],
                "Remboursement de l'avoir " + idAvoir + " (annulation du paiement " + idPaiement + ")");

        for (String idR : reservations) {
            Reservation res = (Reservation) new Reservation().getById(idR, "CIN_RESERVATION", c);
            res.preparerAnnulationPaiement(u, c);
        }
        for (String[] r : bl) {
            PaiementBillet pb = (PaiementBillet) new PaiementBillet().getById(r[0], "CIN_PAIEMENT_BILLET", c);
            pb.supprimer(u, c);
        }
        for (String[] r : bl) {
            Billet b = (Billet) new Billet().getById(r[1], "CIN_BILLET", c);
            b.supprimer(u, c);
        }
        for (String idR : reservations) {
            Reservation res = (Reservation) new Reservation().getById(idR, "CIN_RESERVATION", c);
            res.apresAnnulationPaiement(u, c);
        }
        CinemaDb.maj(c, "update CIN_PAIEMENT set IDAVOIR = ? where ID = ?", idAvoir, idPaiement);
        Paiement pai = (Paiement) new Paiement().getById(idPaiement, "CIN_PAIEMENT", c);
        pai.marquerAnnule(u, c);
    }

    // ================= Facturation : vente.Vente =================

    private static String cut(String s, int n) { return s == null ? null : (s.length() > n ? s.substring(0, n) : s); }

    /**
     * La facture d'une reservation payee est une vente.Vente (tables VENTE / VENTE_DETAILS, lue par vente-liste.jsp
     * via VENTE_CPL). createObject puis validerObject, comme dans Vente.enregistrerViserLivrer : la validation
     * genere l'ecriture comptable (debit client, credit produit), les previsions de paiement, etc.
     * Lien avec la reservation : VENTE.IDORIGINE. Retourne l'id de la facture (VNT...).
     */
    private static String facturer(String u, Connection c, String idReservation, String idClient, String idModePaiement) throws Exception {
        if (CinemaDb.vide(ConstanteCinema.COMPTE_PRODUIT))
            throw new Exception("ConstanteCinema.COMPTE_PRODUIT non renseigne (compte de produit des billets)");
        if (CinemaDb.vide(ConstanteCinema.ID_MAGASIN))
            throw new Exception("ConstanteCinema.ID_MAGASIN non renseigne (magasin du cinema)");
        String[] r = CinemaDb.lignes(c,
                "select FILMLIB, to_char(DEBUT_TS, 'DD/MM/YYYY HH24:MI') from CIN_RESERVATION_CPL where ID = ?", idReservation).get(0);

        // Vente v = new Vente();
        // v.setDaty(Utilitaire.dateDuJourSql());
        // v.setDatyPrevu(Utilitaire.dateDuJourSql());
        // v.setDesignation(cut("Billets cinema - " + r[0] + " " + r[1], 250));
        // v.setRemarque("Reservation " + idReservation);
        // v.setIdMagasin(ConstanteCinema.ID_MAGASIN);
        // v.setIdClient(idClient);
        // v.setIdOrigine(idReservation);
        // v.setEstPrevu(0);
        // v.setTauxdechange(1);
        // v.setFraislivraison(0);

        // List<VenteDetails> filles = new ArrayList<VenteDetails>();
        // for (String[] g : CinemaDb.lignes(c, "select PRIX, count(*) from CIN_BILLET where IDRESERVATION = ? group by PRIX order by PRIX", idReservation)) {
        //     double prix = Double.parseDouble(g[0]);
        //     VenteDetails d = new VenteDetails();
        //     d.setIdDevise(ConstanteCinema.DEVISE);          // obligatoire : Vente.createObject fait idDevise.trim()
        //     d.setCompte(ConstanteCinema.COMPTE_PRODUIT);
        //     d.setQte(Integer.parseInt(g[1]));
        //     d.setPu(ConstanteCinema.TVA_BILLET > 0 ? prix / (1 + ConstanteCinema.TVA_BILLET / 100.0) : prix);
        //     d.setTva(ConstanteCinema.TVA_BILLET);
        //     d.setRemise(0);
        //     d.setTauxDeChange(1);
        //     d.setPoids(0);
        //     if (!CinemaDb.vide(ConstanteCinema.ID_PRODUIT_BILLET)) d.setIdProduit(ConstanteCinema.ID_PRODUIT_BILLET);
        //     d.setDesignation(cut("Billet cinema - " + r[0] + " - " + g[0] + " Ar", 150));
        //     d.setLibelle(cut("Billet cinema - " + r[0], 150));
        //     filles.add(d);
        // }
        // v.setFille(filles.toArray(new VenteDetails[filles.size()]));
        // v.createObject(u, c);
        // v.validerObject(u, c);
        int nb = CinemaDb.entier(c, "select count(*) from CIN_BILLET where IDRESERVATION = ?", idReservation);
        if (nb == 0) throw new Exception("Aucun billet pour creer la vente de la reservation " + idReservation);
        double total = CinemaDb.decimal(c, "select nvl(sum(PRIX), 0) from CIN_BILLET where IDRESERVATION = ?", idReservation);

        InsertionVente v = new InsertionVente();
        v.setDaty(Utilitaire.dateDuJourSql());
        v.setDesignation(cut("Vente billets cinema", 250));
        v.setIdMagasin(ConstanteCinema.ID_MAGASIN);
        v.setIdClient(idClient);
        v.setIdDevise(ConstanteCinema.DEVISE);
        v.setModepaiement(idModePaiement);
        v.setDatyPrevu(Utilitaire.dateDuJourSql());
        v.setEcheancefacture(0);
        v.setFraislivraison(0);
        v.setEstPrevu(0);        // 0 = genererPrevision (1 exigerait une prevision deja existante)
        v.setRemarque("[CIN:" + idReservation + "] Cinema - reservation " + idReservation);
        // v.setRemarque("Cinema - reservation " + idReservation + " - facture " + idFactureClient);

        VenteDetailsArbiochem d = new VenteDetailsArbiochem();
        d.setIdProduit(ConstanteCinema.ID_PRODUIT_BILLET);
        d.setCompte(ConstanteCinema.COMPTE_PRODUIT);
        d.setDesignation(cut("Billets cinema : (" + nb + " billet(s))", 150));
        d.setQte(1);
        d.setPu(total);
        d.setRemise(0);
        d.setRemiseArbiochem(0);
        d.setRistourne(0);
        d.setRistourneArbiochem(0);
        d.setTva(0);
        d.setIdDevise(ConstanteCinema.DEVISE);
        d.setTauxDeChange(1);
        d.setCalorie(0);
        d.setMontant(total);
        d.setMontantHT(total);
        d.setMontantTva(0);
        d.setMontantTTC(total);
        

        v.setFille(new VenteDetailsArbiochem[]{d});
        v.createObject(u, c);          // insere la vente (table VENTE) et sa fille
        v.validerObject(u, c);         // etat 11 + ecritures comptables + prevision
        return v.getTuppleID();
        // return v.getId();
    }

    /**
     * Copie de Vente.genererAvoir2 SANS le c.commit() : la methode d'origine valide la connexion qu'on lui passe,
     * ce qui casserait l'atomicite de l'annulation d'un paiement.
     */
    private static AvoirFC genererAvoirSansCommit(String u, Connection c, String idVente) throws Exception {
        if (idVente == null || !idVente.matches("[A-Za-z0-9_]+")) throw new Exception("Identifiant de facture invalide");
        Vente vente = Vente.getById(c, idVente);
        if (vente == null) throw new Exception("Facture introuvable : " + idVente);
        vente.getVenteDetailsNonGrp(c);
        AvoirFC[] avoirs = (AvoirFC[]) CGenUtil.rechercher(new AvoirFC(), null, null, c, " and idVente = '" + idVente + "'");
        VenteDetails[] details = vente.getVenteDetails();
        AvoirFC avoirFC = Vente.transformerFactureToAvoir(vente);
        avoirFC.setIdtypeavoir(ConstanteSocobis.ID_TYPE_AVOIR);
        avoirFC.createObject(u, c);
        AvoirFCFille[] filles = new AvoirFCFille[details.length];
        for (int i = 0; i < details.length; i++) {
            filles[i] = vente.transformerFactureToAvoirFille2(details[i], c, avoirs);
            filles[i].setIdAvoirFC(avoirFC.getId());
            filles[i].createObject(u, c);
        }
        avoirFC.setAvoirDetails(filles);
        return avoirFC;
    }

    // ================= Places : categorie par rangee =================

    /** RG17 : change la categorie de toutes les places d'une rangee (les billets existants gardent leur prix fige). */
    public static int changerCategorieRangee(String u, Connection c, String idSalle, int ligne, String idCategorie) throws Exception {
        exigerTransaction(c);
        if (CinemaDb.vide(idSalle) || ligne < 1) throw new Exception("Salle et rangee obligatoires");
        if (CinemaDb.entier(c, "select count(*) from CIN_CATEGORIE where ID = ?", idCategorie) == 0)
            throw new Exception("Categorie introuvable : " + idCategorie);
        List<String[]> l = CinemaDb.lignes(c, "select ID from CIN_PLACE where IDSALLE = ? and LIGNE = ? for update", idSalle, ligne);
        if (l.isEmpty()) throw new Exception("Aucune place dans cette rangee : generer d'abord les places");
        for (String[] r : l) {
            Place p = (Place) new Place().getById(r[0], "CIN_PLACE", c);
            p.setIdCategorie(idCategorie);
            p.updateObject(u, c);
        }
        return l.size();
    }
}
