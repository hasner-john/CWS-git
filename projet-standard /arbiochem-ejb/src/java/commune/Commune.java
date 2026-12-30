package commune;
import bean.ClassMAPTable; import java.sql.Connection;
public class Commune extends ClassMAPTable {
 private String id,nom,region,district,adresse,maire;
 public Commune(){setNomTable("CM_COMMUNE");}
 @Override public void construirePK(Connection c)throws Exception{preparePk("COM","GETSEQCM_COMMUNE");setId(makePK(c));}
 @Override public String getTuppleID(){return id;} @Override public String getAttributIDName(){return "id";} @Override public String getValColLibelle(){return nom;}
 @Override public String[] getMotCles(){return new String[]{"id","nom"};} @Override public String[] getValMotCles(){return new String[]{id,nom};}
 @Override public void controler(Connection c)throws Exception{super.controler(c);CommuneUtil.requis(nom,"Nom");Object n=CommuneUtil.valeur("SELECT COUNT(*) FROM CM_COMMUNE WHERE UPPER(NOM)=UPPER(?) AND (? IS NULL OR ID<>?)",c,nom,id,id);if(((Number)n).intValue()>0)throw new CommuneException("Cette commune existe déjà");}
 public String getId(){return id;} public void setId(String v){id=v;} public String getNom(){return nom;} public void setNom(String v){nom=v;} public String getRegion(){return region;} public void setRegion(String v){region=v;} public String getDistrict(){return district;} public void setDistrict(String v){district=v;} public String getAdresse(){return adresse;} public void setAdresse(String v){adresse=v;} public String getMaire(){return maire;} public void setMaire(String v){maire=v;}
}
