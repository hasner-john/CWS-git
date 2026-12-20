package cinema;

import bean.ClassMAPTable;
import java.sql.Connection;
import java.util.List;

public class Place extends ClassMAPTable {
    private String id;
    private String idSalle;
    private String idCategorie;
    private String numero;
    private int ligne;
    private int colonne;

    public Place() { setNomTable("CIN_PLACE"); }

    private boolean modif() { return "modif".equalsIgnoreCase(getMode()); }

    @Override public void construirePK(Connection c) throws Exception { preparePk("CPLC", "GETSEQCIN_PLACE"); setId(makePK(c)); }
    @Override public String getTuppleID() { return id; }
    @Override public String getAttributIDName() { return "id"; }
    @Override public String getValColLibelle() { return numero; }
    @Override public String[] getMotCles() { return new String[]{"id", "numero"}; }
    @Override public String[] getValMotCles() { return new String[]{"numero"}; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getIdSalle() { return idSalle; }
    public void setIdSalle(String idSalle) { this.idSalle = idSalle; }
    public String getIdCategorie() { return idCategorie; }
    public void setIdCategorie(String idCategorie) { this.idCategorie = idCategorie; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) throws Exception {
        if (modif() && CinemaDb.vide(numero)) throw new Exception("Le numero de la place est obligatoire");
        this.numero = numero;
    }
    public int getLigne() { return ligne; }
    public void setLigne(int ligne) throws Exception {
        if (modif() && ligne < 1) throw new Exception("La ligne doit etre superieure ou egale a 1");
        this.ligne = ligne;
    }
    public int getColonne() { return colonne; }
    public void setColonne(int colonne) throws Exception {
        if (modif() && colonne < 1) throw new Exception("La colonne doit etre superieure ou egale a 1");
        this.colonne = colonne;
    }

    /** RG16 : la position doit etre dans la grille de la salle. */
    private void verifierGrille(Connection c) throws Exception {
        if (CinemaDb.vide(idSalle)) throw new Exception("La salle est obligatoire");
        List<String[]> s = CinemaDb.lignes(c, "select NBLIGNE, NBCOLONNE from CIN_SALLE where ID = ?", idSalle);
        if (s.isEmpty()) throw new Exception("Salle introuvable : " + idSalle);
        if (ligne < 1 || ligne > Integer.parseInt(s.get(0)[0]) || colonne < 1 || colonne > Integer.parseInt(s.get(0)[1]))
            throw new Exception("La place est en dehors de la grille de la salle");
    }

    @Override
    public ClassMAPTable createObject(String u, Connection c) throws Exception {
        verifierGrille(c);
        return super.createObject(u, c);
    }

    @Override
    public int updateObject(String u, Connection c) throws Exception {
        verifierGrille(c);
        return super.updateObject(u, c);
    }
}
