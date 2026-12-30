package commune;
import bean.ClassMAPTable; import java.sql.Connection;
public class Fokotany extends ClassMAPTable {
 private String id,idCommune,nom,code,chefFokotany; private int actif=1;
 public Fokotany(){setNomTable("CM_FOKOTANY");}
 @Override public void construirePK(Connection c)throws Exception{preparePk("FKT","GETSEQCM_FOKOTANY");setId(makePK(c));}
 @Override public String getTuppleID(){return id;} @Override public String getAttributIDName(){return "id";} @Override public String getValColLibelle(){return nom;}
 @Override public void controler(Connection c)throws Exception{super.controler(c);idCommune=CommuneUtil.requis(idCommune,"Commune");nom=CommuneUtil.requis(nom,"Nom");if(CommuneUtil.premier("SELECT ID FROM CM_COMMUNE WHERE ID=? FOR UPDATE",c,idCommune)==null)throw new CommuneException("Commune introuvable");if(((Number)CommuneUtil.valeur("SELECT COUNT(*) FROM CM_FOKOTANY WHERE IDCOMMUNE=? AND UPPER(NOM)=UPPER(?) AND (? IS NULL OR ID<>?)",c,idCommune,nom,id,id)).intValue()>0)throw new CommuneException("Ce fokotany existe déjà dans cette commune");}
 public String getId(){return id;} public void setId(String v){id=v;} public String getIdCommune(){return idCommune;} public void setIdCommune(String v){idCommune=v;} public String getNom(){return nom;} public void setNom(String v){nom=v;} public String getCode(){return code;} public void setCode(String v){code=v;} public String getChefFokotany(){return chefFokotany;} public void setChefFokotany(String v){chefFokotany=v;} public int getActif(){return actif;} public void setActif(int v){actif=v;}
}
