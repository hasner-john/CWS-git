package cinema;

import caisse.MvtCaisse;
import java.sql.Connection;
import mg.cnaps.compta.ComptaLettrage;

/**
 * Mouvement de caisse du cinéma.
 *
 * Le parent (MvtCaisse.validerObject) termine par genererLettrage(), qui cherche l'écriture
 * comptable de l'origine (une facture) pour la rapprocher de l'encaissement. Un paiement de
 * billets (origine CPAI...) n'a pas d'écriture de facture : getById renvoie null et le parent
 * lève une NullPointerException dans CGenUtil.getMereAvecFille.
 *
 * Ici on ne lette pas. Tout le reste de validerObject est conservé (écriture comptable de
 * l'encaissement ou du décaissement, rattachement aux prévisions, état 11).
 *
 * DÉCISION COMPTABLE EN ATTENTE : voir l'addendum v2.1 du todo.
 */
public class MvtCaisseCinema extends MvtCaisse {

    public MvtCaisseCinema() {
        super();   // nomTable = MOUVEMENTCAISSE
    }

    @Override
    public ComptaLettrage genererLettrage(String idOrigine, String u, Connection c) throws Exception {
        return null;
    }
}
