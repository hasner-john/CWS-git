package cinema;

import bean.ClassMAPTable;
import java.sql.Connection;
import java.util.List;

public class Salle extends ClassMAPTable {
    private String id;
    private String nom;
    private int nbLigne;
    private int nbColonne;

    public Salle() { setNomTable("CIN_SALLE"); }

    private boolean modif() { return "modif".equalsIgnoreCase(getMode()); }

    @Override public void construirePK(Connection c) throws Exception { preparePk("CSAL", "GETSEQCIN_SALLE"); setId(makePK(c)); }
    @Override public String getTuppleID() { return id; }
    @Override public String getAttributIDName() { return "id"; }
    @Override public String getValColLibelle() { return nom; }
    @Override public String[] getMotCles() { return new String[]{"id", "nom"}; }
    @Override public String[] getValMotCles() { return new String[]{"id", "nom"}; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) throws Exception {
        if (modif() && CinemaDb.vide(nom)) throw new Exception("Le nom de la salle est obligatoire");
        this.nom = nom;
    }
    public int getNbLigne() { return nbLigne; }
    public void setNbLigne(int v) throws Exception {
        if (modif() && v <= 0) throw new Exception("Le nombre de lignes doit etre strictement positif");
        this.nbLigne = v;
    }
    public int getNbColonne() { return nbColonne; }
    public void setNbColonne(int v) throws Exception {
        if (modif() && v <= 0) throw new Exception("Le nombre de colonnes doit etre strictement positif");
        this.nbColonne = v;
    }

    /** RG08 : dimensions non modifiables si des projections existent, ni reduites sous une place existante. */
    private void verifierDimensions(Connection c) throws Exception {
        if (CinemaDb.vide(id)) return;
        List<String[]> o = CinemaDb.lignes(c, "select NBLIGNE, NBCOLONNE from CIN_SALLE where ID = ?", id);
        if (o.isEmpty()) return;
        int ol = Integer.parseInt(o.get(0)[0]);
        int oc = Integer.parseInt(o.get(0)[1]);
        if (ol == nbLigne && oc == nbColonne) return;
        if (CinemaDb.entier(c, "select count(*) from CIN_PROJECTION where IDSALLE = ?", id) > 0)
            throw new Exception("Dimensions non modifiables : des projections existent dans cette salle");
        List<String[]> m = CinemaDb.lignes(c, "select nvl(max(LIGNE),0), nvl(max(COLONNE),0) from CIN_PLACE where IDSALLE = ?", id);
        if (Integer.parseInt(m.get(0)[0]) > nbLigne || Integer.parseInt(m.get(0)[1]) > nbColonne)
            throw new Exception("Dimensions trop petites : des places existent au-dela");
    }

    @Override
    public int updateObject(String u, Connection c) throws Exception {
        verifierDimensions(c);
        return super.updateObject(u, c);
    }
}
