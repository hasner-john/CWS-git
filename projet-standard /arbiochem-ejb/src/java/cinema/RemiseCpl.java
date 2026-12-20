package cinema;

public class RemiseCpl extends Remise {
    private String categorieReserveeLib;
    private String categorieRemiseeLib;

    public RemiseCpl() { setNomTable("CIN_REMISE_CPL"); }

    public String getCategorieReserveeLib() { return categorieReserveeLib; }
    public void setCategorieReserveeLib(String v) { this.categorieReserveeLib = v; }
    public String getCategorieRemiseeLib() { return categorieRemiseeLib; }
    public void setCategorieRemiseeLib(String v) { this.categorieRemiseeLib = v; }
}
