package cinema;

public class BilletCpl extends Billet {
    private String numero;
    private int ligne;
    private int colonne;
    private String filmLib;
    private String salleLib;
    private String etatLib;
    public BilletCpl() { setNomTable("CIN_BILLET_CPL"); }
    public String getNumero() { return numero; }
    public void setNumero(String v) { this.numero = v; }
    public int getLigne() { return ligne; }
    public void setLigne(int v) { this.ligne = v; }
    public int getColonne() { return colonne; }
    public void setColonne(int v) { this.colonne = v; }
    public String getFilmLib() { return filmLib; }
    public void setFilmLib(String v) { this.filmLib = v; }
    public String getSalleLib() { return salleLib; }
    public void setSalleLib(String v) { this.salleLib = v; }
    public String getEtatLib() { return etatLib; }
    public void setEtatLib(String v) { this.etatLib = v; }
}
