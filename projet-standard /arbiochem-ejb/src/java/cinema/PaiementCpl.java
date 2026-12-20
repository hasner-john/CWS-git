package cinema;

public class PaiementCpl extends Paiement {
    private String modePaiementLib;
    private String clientLib;
    private int nbBillets;
    private String idMvtEntree;
    private String idMvtSortie;
    private String etatLib;
    public PaiementCpl() { setNomTable("CIN_PAIEMENT_CPL"); }
    public String getModePaiementLib() { return modePaiementLib; }
    public void setModePaiementLib(String v) { this.modePaiementLib = v; }
    public String getClientLib() { return clientLib; }
    public void setClientLib(String v) { this.clientLib = v; }
    public int getNbBillets() { return nbBillets; }
    public void setNbBillets(int v) { this.nbBillets = v; }
    public String getIdMvtEntree() { return idMvtEntree; }
    public void setIdMvtEntree(String v) { this.idMvtEntree = v; }
    public String getIdMvtSortie() { return idMvtSortie; }
    public void setIdMvtSortie(String v) { this.idMvtSortie = v; }
    public String getEtatLib() { return etatLib; }
    public void setEtatLib(String v) { this.etatLib = v; }
}
