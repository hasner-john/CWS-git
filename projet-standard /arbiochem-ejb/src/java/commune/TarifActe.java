package commune;
import bean.ClassMAPTable;
import java.sql.Connection;
import java.sql.Date;
import java.util.Map;
public class TarifActe extends ClassMAPTable {
 private String id,idTypeActe;private double prix;private Date dateDebut,dateFin;
 public TarifActe(){setNomTable("CM_TARIF_ACTE");}
 @Override public void construirePK(Connection c)throws Exception{preparePk("TRF","GETSEQCM_TARIF_ACTE");setId(makePK(c));}
 @Override public String getTuppleID(){return id;}@Override public String getAttributIDName(){return "id";}
 @Override public void controler(Connection c)throws Exception{super.controler(c);CommuneUtil.requis(idTypeActe,"Type d'acte");if(CommuneUtil.premier("SELECT ID FROM CM_TYPE_ACTE WHERE ID=? FOR UPDATE",c,idTypeActe)==null)throw new CommuneException("Type d'acte introuvable");if(prix<0||dateDebut==null)throw new CommuneException("Prix positif ou nul et date obligatoire");if(((Number)CommuneUtil.valeur("SELECT COUNT(*) FROM CM_TARIF_ACTE WHERE IDTYPEACTE=? AND DATEDEBUT>=?",c,idTypeActe,dateDebut)).intValue()>0)throw new CommuneException("Un tarif existe deja a cette date ou apres");CommuneUtil.executer("UPDATE CM_TARIF_ACTE SET DATEFIN=?-1 WHERE IDTYPEACTE=? AND (DATEFIN IS NULL OR DATEFIN>=?)",c,dateDebut,idTypeActe,dateDebut);}
 public String getId(){return id;}public void setId(String v){id=v;}public String getIdTypeActe(){return idTypeActe;}public void setIdTypeActe(String v){idTypeActe=v;}public double getPrix(){return prix;}public void setPrix(double v){prix=v;}public Date getDateDebut(){return dateDebut;}public void setDateDebut(Date v){dateDebut=v;}public Date getDateFin(){return dateFin;}public void setDateFin(Date v){dateFin=v;}
}
