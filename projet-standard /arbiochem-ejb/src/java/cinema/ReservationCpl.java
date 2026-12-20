package cinema;

public class ReservationCpl extends Reservation {
    private String clientLib;
    private String telephoneLib;
    private String filmLib;
    private String salleLib;
    private int nbBillets;
    private double total;
    private int echue;
    private String etatLib;
    public ReservationCpl() throws Exception { setNomTable("CIN_RESERVATION_CPL"); }
    public String getClientLib() { return clientLib; }
    public void setClientLib(String v) { this.clientLib = v; }
    public String getTelephoneLib() { return telephoneLib; }
    public void setTelephoneLib(String v) { this.telephoneLib = v; }
    public String getFilmLib() { return filmLib; }
    public void setFilmLib(String v) { this.filmLib = v; }
    public String getSalleLib() { return salleLib; }
    public void setSalleLib(String v) { this.salleLib = v; }
    public int getNbBillets() { return nbBillets; }
    public void setNbBillets(int v) { this.nbBillets = v; }
    public double getTotal() { return total; }
    public void setTotal(double v) { this.total = v; }
    public int getEchue() { return echue; }
    public void setEchue(int v) { this.echue = v; }
    public String getEtatLib() { return etatLib; }
    public void setEtatLib(String v) { this.etatLib = v; }
}
