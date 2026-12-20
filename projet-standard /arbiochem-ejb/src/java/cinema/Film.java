package cinema;

import bean.ClassMAPTable;
import java.sql.Connection;

public class Film extends ClassMAPTable {
    private String id;
    private String titre;
    private int duree;

    public Film() { setNomTable("CIN_FILM"); }

    private boolean modif() { return "modif".equalsIgnoreCase(getMode()); }

    @Override public void construirePK(Connection c) throws Exception { preparePk("CFLM", "GETSEQCIN_FILM"); setId(makePK(c)); }
    @Override public String getTuppleID() { return id; }
    @Override public String getAttributIDName() { return "id"; }
    @Override public String getValColLibelle() { return titre; }
    @Override public String[] getMotCles() { return new String[]{"id", "titre"}; }
    @Override public String[] getValMotCles() { return new String[]{"id", "titre"}; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) throws Exception {
        if (modif() && CinemaDb.vide(titre)) throw new Exception("Le titre du film est obligatoire");
        this.titre = titre;
    }
    public int getDuree() { return duree; }
    public void setDuree(int duree) throws Exception {
        if (modif() && duree <= 0) throw new Exception("La duree du film doit etre strictement positive");
        this.duree = duree;
    }
}
