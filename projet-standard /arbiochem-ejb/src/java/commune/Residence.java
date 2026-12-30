package commune;

import bean.ClassMAPTable;
import java.sql.Connection;
import java.sql.Date;
import java.util.List;
import java.util.Map;

public class Residence extends ClassMAPTable {
    private String id,idPersonne,idLot,motif,idActe;
    private Date dateDebut,dateFin;
    public Residence(){setNomTable("CM_RESIDENCE");}
    @Override public void construirePK(Connection c)throws Exception{preparePk("RSD","GETSEQCM_RESIDENCE");setId(makePK(c));}
    @Override public String getTuppleID(){return id;}
    @Override public String getAttributIDName(){return "id";}
    @Override public void controler(Connection c)throws Exception{super.controler(c);idPersonne=CommuneUtil.requis(idPersonne,"Personne");idLot=CommuneUtil.requis(idLot,"Lot");if(dateDebut==null)throw new CommuneException("Date de début obligatoire");ouvrir(idPersonne,idLot,dateDebut,motif,idActe,null,c);}

    public static void ouvrir(String personne,String lot,Date date,String motif,String acte,String u,Connection c)throws Exception{
        Map<String,Object> p=CommuneUtil.premier("SELECT ID,DATENAISSANCE,STATUTVITAL FROM CM_PERSONNE WHERE ID=? FOR UPDATE",c,personne);
        if(p==null)throw new CommuneException("Personne introuvable");
        if(!"vivant".equalsIgnoreCase(CommuneUtil.texte(p,"STATUTVITAL")))throw new CommuneException("Une personne décédée ne peut pas résider");
        if(date==null||date.after(new Date(System.currentTimeMillis())))throw new CommuneException("Date de résidence invalide");
        Date naissance=CommuneUtil.date(p,"DATENAISSANCE");if(naissance!=null&&date.before(naissance))throw new CommuneException("La résidence ne peut précéder la naissance");
        if(CommuneUtil.premier("SELECT L.ID FROM CM_LOT L JOIN CM_FOKOTANY F ON F.ID=L.IDFOKOTANY WHERE L.ID=? AND L.ACTIF=1 AND F.ACTIF=1 FOR UPDATE",c,lot)==null)throw new CommuneException("Lot introuvable ou inactif");
        Object overlap=CommuneUtil.valeur("SELECT COUNT(*) FROM CM_RESIDENCE WHERE IDPERSONNE=? AND (DATEFIN IS NULL OR DATEFIN>=?)",c,personne,date);
        if(((Number)overlap).intValue()>0)throw new CommuneException("Une résidence chevauche déjà cette période");
        String id="RSD"+String.format("%06d",((Number)CommuneUtil.valeur("SELECT GETSEQCM_RESIDENCE FROM DUAL",c)).longValue());
        CommuneUtil.executer("INSERT INTO CM_RESIDENCE(ID,IDPERSONNE,IDLOT,DATEDEBUT,DATEFIN,MOTIF,IDACTE) VALUES(?,?,?,?,NULL,?,?)",c,id,personne,lot,date,motif,acte);
        CommuneUtil.executer("UPDATE CM_PERSONNE SET ESTEXTERNE=0 WHERE ID=?",c,personne);
    }
    public static void cloturer(String personne,Date date,String u,Connection c)throws Exception{
        Map<String,Object> p=CommuneUtil.premier("SELECT ID FROM CM_PERSONNE WHERE ID=? FOR UPDATE",c,personne);if(p==null)throw new CommuneException("Personne introuvable");
        Map<String,Object> r=CommuneUtil.premier("SELECT ID,IDLOT,DATEDEBUT FROM CM_RESIDENCE WHERE IDPERSONNE=? AND DATEFIN IS NULL FOR UPDATE",c,personne);if(r==null)throw new CommuneException("Aucune résidence active");
        Date debut=CommuneUtil.date(r,"DATEDEBUT");if(date==null||date.after(new Date(System.currentTimeMillis()))||date.before(debut))throw new CommuneException("Date de clôture invalide");
        String lot=CommuneUtil.texte(r,"IDLOT");CommuneUtil.executer("UPDATE CM_RESIDENCE SET DATEFIN=? WHERE ID=?",c,date,CommuneUtil.texte(r,"ID"));
        CommuneUtil.executer("UPDATE CM_LOT SET IDCHEFFOYER=NULL WHERE ID=? AND IDCHEFFOYER=?",c,lot,personne);
    }
    public static void changerLot(String personne,String lot,Date date,String motif,String acte,String u,Connection c)throws Exception{
        Map<String,Object> active=CommuneUtil.premier("SELECT IDLOT,DATEDEBUT FROM CM_RESIDENCE WHERE IDPERSONNE=? AND DATEFIN IS NULL FOR UPDATE",c,personne);
        if(active!=null&&lot.equals(CommuneUtil.texte(active,"IDLOT")))throw new CommuneException("La personne habite déjà ce lot");
        if(active!=null){Date start=CommuneUtil.date(active,"DATEDEBUT");if(date.before(start))throw new CommuneException("La date ne peut précéder le début de la résidence active");CommuneUtil.executer("UPDATE CM_RESIDENCE SET DATEFIN=? WHERE IDPERSONNE=? AND DATEFIN IS NULL",c,date,personne);CommuneUtil.executer("UPDATE CM_LOT SET IDCHEFFOYER=NULL WHERE IDCHEFFOYER=?",c,personne);}
        ouvrir(personne,lot,date,motif,acte,u,c);
    }
    public static void deplacerAvecEnfants(String parent,String lot,Date date,String motif,String acte,String u,Connection c)throws Exception{
        Map<String,Object> current=CommuneUtil.premier("SELECT IDLOT FROM CM_RESIDENCE WHERE IDPERSONNE=? AND DATEFIN IS NULL FOR UPDATE",c,parent);
        List<Map<String,Object>> enfants=current==null?java.util.Collections.<Map<String,Object>>emptyList():CommuneUtil.lire("SELECT P.ID FROM CM_PERSONNE P JOIN CM_RESIDENCE R ON R.IDPERSONNE=P.ID AND R.DATEFIN IS NULL WHERE (P.IDPERE=? OR P.IDMERE=?) AND R.IDLOT=? AND P.DATENAISSANCE>ADD_MONTHS(?, -216) AND P.STATUTVITAL='vivant'",c,parent,parent,CommuneUtil.texte(current,"IDLOT"),date);
        changerLot(parent,lot,date,motif,acte,u,c);for(Map<String,Object> e:enfants)changerLot(CommuneUtil.texte(e,"ID"),lot,date,motif,acte,u,c);
    }
    public String getId(){return id;}public void setId(String v){id=v;}public String getIdPersonne(){return idPersonne;}public void setIdPersonne(String v){idPersonne=v;}public String getIdLot(){return idLot;}public void setIdLot(String v){idLot=v;}public Date getDateDebut(){return dateDebut;}public void setDateDebut(Date v){dateDebut=v;}public Date getDateFin(){return dateFin;}public void setDateFin(Date v){dateFin=v;}public String getMotif(){return motif;}public void setMotif(String v){motif=v;}public String getIdActe(){return idActe;}public void setIdActe(String v){idActe=v;}
}
