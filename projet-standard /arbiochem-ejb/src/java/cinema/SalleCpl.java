package cinema;

public class SalleCpl extends Salle {
    private int nbPlaces;
    private int nbPlacesCreees;
    public SalleCpl() { setNomTable("CIN_SALLE_CPL"); }
    public int getNbPlaces() { return nbPlaces; }
    public void setNbPlaces(int v) { this.nbPlaces = v; }
    public int getNbPlacesCreees() { return nbPlacesCreees; }
    public void setNbPlacesCreees(int v) { this.nbPlacesCreees = v; }
}
