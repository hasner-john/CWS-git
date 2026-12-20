package cinema;

public class ProjectionCpl extends Projection {
    private String filmLib;
    private int dureeFilm;
    private String salleLib;
    private int nbPlacesSalle;
    private int nbPlaces;
    private int nbIndisponibles;
    private int nbLibres;
    private int avenir;
    public ProjectionCpl() { setNomTable("CIN_PROJECTION_CPL"); }
    public String getFilmLib() { return filmLib; }
    public void setFilmLib(String v) { this.filmLib = v; }
    public int getDureeFilm() { return dureeFilm; }
    public void setDureeFilm(int v) { this.dureeFilm = v; }
    public String getSalleLib() { return salleLib; }
    public void setSalleLib(String v) { this.salleLib = v; }
    public int getNbPlacesSalle() { return nbPlacesSalle; }
    public void setNbPlacesSalle(int v) { this.nbPlacesSalle = v; }
    public int getNbPlaces() { return nbPlaces; }
    public void setNbPlaces(int v) { this.nbPlaces = v; }
    public int getNbIndisponibles() { return nbIndisponibles; }
    public void setNbIndisponibles(int v) { this.nbIndisponibles = v; }
    public int getNbLibres() { return nbLibres; }
    public void setNbLibres(int v) { this.nbLibres = v; }
    public int getAvenir() { return avenir; }
    public void setAvenir(int v) { this.avenir = v; }
}
