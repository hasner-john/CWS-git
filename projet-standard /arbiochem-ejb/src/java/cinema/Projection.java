package cinema;

import bean.ClassMAPTable;
import java.sql.Connection;
import java.sql.Date;
import java.text.SimpleDateFormat;

public class Projection extends ClassMAPTable {
    private static final String FMT = "YYYY-MM-DD HH24:MI";
    private static final String HEURE = "^([01][0-9]|2[0-3]):[0-5][0-9]$";

    private String id;
    private String idFilm;
    private String idSalle;
    private Date daty;
    private String heureDebut;
    private Date datyFin;
    private String heureFin;

    public Projection() { setNomTable("CIN_PROJECTION"); }

    private boolean modif() { return "modif".equalsIgnoreCase(getMode()); }

    @Override public void construirePK(Connection c) throws Exception { preparePk("CPRJ", "GETSEQCIN_PROJECTION"); setId(makePK(c)); }
    @Override public String getTuppleID() { return id; }
    @Override public String getAttributIDName() { return "id"; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getIdFilm() { return idFilm; }
    public void setIdFilm(String idFilm) { this.idFilm = idFilm; }
    public String getIdSalle() { return idSalle; }
    public void setIdSalle(String idSalle) { this.idSalle = idSalle; }
    public Date getDaty() { return daty; }
    public void setDaty(Date daty) { this.daty = daty; }
    public String getHeureDebut() { return heureDebut; }
    public void setHeureDebut(String h) throws Exception {
        if (modif() && (h == null || !h.matches(HEURE))) throw new Exception("Heure de debut invalide (format HH:MM)");
        this.heureDebut = h;
    }
    public Date getDatyFin() { return datyFin; }
    public void setDatyFin(Date datyFin) { this.datyFin = datyFin; }
    public String getHeureFin() { return heureFin; }
    public void setHeureFin(String h) throws Exception {
        if (modif() && (h == null || !h.matches(HEURE))) throw new Exception("Heure de fin invalide (format HH:MM)");
        this.heureFin = h;
    }

    private static String ts(Date d, String h) { return new SimpleDateFormat("yyyy-MM-dd").format(d) + " " + h; }

    /** RG24 a RG26 : coherence des horaires et absence de chevauchement dans la salle. */
    private void verifier(Connection c) throws Exception {
        if (CinemaDb.vide(idFilm) || CinemaDb.vide(idSalle) || daty == null || datyFin == null
                || CinemaDb.vide(heureDebut) || CinemaDb.vide(heureFin))
            throw new Exception("Film, salle, dates et heures sont obligatoires");
        String d = ts(daty, heureDebut);
        String f = ts(datyFin, heureFin);
        if (CinemaDb.entier(c, "select case when to_timestamp(?, '" + FMT + "') < to_timestamp(?, '" + FMT + "') then 1 else 0 end from dual", d, f) != 1)
            throw new Exception("La fin de la projection doit etre posterieure au debut");
        int duree = CinemaDb.entier(c, "select DUREE from CIN_FILM where ID = ?", idFilm);
        int minutes = CinemaDb.entier(c, "select round((cast(to_timestamp(?, '" + FMT + "') as date) - cast(to_timestamp(?, '" + FMT + "') as date)) * 1440) from dual", f, d);
        if (minutes <= duree)
            throw new Exception("La duree de la projection doit etre superieure a celle du film (" + duree + " min)");
        String excl = CinemaDb.vide(id) ? "-" : id;
        int n = CinemaDb.entier(c, "select count(*) from CIN_PROJECTION_CPL x where x.IDSALLE = ? and x.ID <> ? and x.DEBUT_TS < to_timestamp(?, '" + FMT + "') and x.FIN_TS > to_timestamp(?, '" + FMT + "')", idSalle, excl, f, d);
        if (n > 0) throw new Exception("La salle est deja occupee a ce moment (chevauchement de projections)");
    }

    @Override
    public ClassMAPTable createObject(String u, Connection c) throws Exception {
        verifier(c);
        return super.createObject(u, c);
    }

    /** RG28 : plus de modification des qu'un billet ou une reservation existe. */
    @Override
    public int updateObject(String u, Connection c) throws Exception {
        if (!CinemaDb.vide(id)) {
            int n = CinemaDb.entier(c, "select count(*) from CIN_BILLET where IDPROJECTION = ?", id)
                  + CinemaDb.entier(c, "select count(*) from CIN_RESERVATION where IDPROJECTION = ?", id);
            if (n > 0) throw new Exception("Projection non modifiable : des billets ou reservations existent");
        }
        verifier(c);
        return super.updateObject(u, c);
    }
}
