package cinema;

public class PlaceCpl extends Place {
    private String salleLib;
    private String categorieLib;
    private double prix;
    public PlaceCpl() { setNomTable("CIN_PLACE_CPL"); }
    public String getSalleLib() { return salleLib; }
    public void setSalleLib(String v) { this.salleLib = v; }
    public String getCategorieLib() { return categorieLib; }
    public void setCategorieLib(String v) { this.categorieLib = v; }
    public double getPrix() { return prix; }
    public void setPrix(double v) { this.prix = v; }
}
