package commune;

import java.sql.Connection;
import java.sql.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Operations on the occupants of a residential lot. */
public final class Foyer {
    private Foyer() { }
    public static int demenager(String idLot,String destination,Date date,String communeDestination,int agent,Connection c)throws Exception {
        if(date==null||date.after(new Date(System.currentTimeMillis())))throw new CommuneException("Date de demenagement invalide");
        Map<String,Object> origin=CommuneUtil.premier("SELECT L.ID,L.IDFOKOTANY,F.IDCOMMUNE FROM CM_LOT L JOIN CM_FOKOTANY F ON F.ID=L.IDFOKOTANY WHERE L.ID=? AND L.ACTIF=1 FOR UPDATE",c,idLot);
        if(origin==null)throw new CommuneException("Lot d'origine introuvable");
        Map<String,Object> target=destination==null?null:CommuneUtil.premier("SELECT L.ID,L.IDFOKOTANY,F.IDCOMMUNE FROM CM_LOT L JOIN CM_FOKOTANY F ON F.ID=L.IDFOKOTANY WHERE L.ID=? AND L.ACTIF=1 FOR UPDATE",c,destination);
        if(destination!=null&&target==null)throw new CommuneException("Lot de destination introuvable ou inactif");
        if(destination==null&&CommuneUtil.vide(communeDestination))throw new CommuneException("Commune de destination obligatoire");
        if(destination!=null&&destination.equals(idLot))throw new CommuneException("Le lot de destination est le lot d'origine");
        String type=destination==null?"EXTERNE_SORTANT":(CommuneUtil.texte(origin,"IDFOKOTANY").equals(CommuneUtil.texte(target,"IDFOKOTANY"))?"INTERNE_LOT":"INTERNE_FOKOTANY");
        List<Map<String,Object>> all=CommuneUtil.lire("SELECT P.ID,P.IDPERE,P.IDMERE,P.DATENAISSANCE FROM CM_PERSONNE P JOIN CM_RESIDENCE R ON R.IDPERSONNE=P.ID AND R.DATEFIN IS NULL WHERE R.IDLOT=? AND P.STATUTVITAL='vivant'",c,idLot);
        if(all.isEmpty())throw new CommuneException("Aucun occupant");List<String> moving=new ArrayList<String>();
        for(Map<String,Object> p:all){boolean minor=CommuneUtil.date(p,"DATENAISSANCE")!=null&&CommuneUtil.date(p,"DATENAISSANCE").after(Date.valueOf(date.toLocalDate().minusMonths(216)));boolean parentHere=false;if(minor){String father=CommuneUtil.texte(p,"IDPERE"),mother=CommuneUtil.texte(p,"IDMERE");for(Map<String,Object> q:all){String qid=CommuneUtil.texte(q,"ID");if(qid.equals(father)||qid.equals(mother)){parentHere=true;break;}}}if(!minor||!parentHere)moving.add(CommuneUtil.texte(p,"ID"));}
        CommuneUtil.premier("SELECT ID FROM CM_TYPE_ACTE WHERE ID='TADEMENAG' FOR UPDATE",c);int count=0;for(String person:moving){int year=Integer.parseInt(date.toString().substring(0,4));Map<String,Object> ctr=CommuneUtil.premier("SELECT DERNIER FROM CM_COMPTEUR_ACTE WHERE IDTYPEACTE='TADEMENAG' AND ANNEE=? FOR UPDATE",c,year);int num=ctr==null?1:((Number)CommuneUtil.obj(ctr,"DERNIER")).intValue()+1;if(ctr==null)CommuneUtil.executer("INSERT INTO CM_COMPTEUR_ACTE(IDTYPEACTE,ANNEE,DERNIER) VALUES('TADEMENAG',?,1)",c,year);else CommuneUtil.executer("UPDATE CM_COMPTEUR_ACTE SET DERNIER=? WHERE IDTYPEACTE='TADEMENAG' AND ANNEE=?",c,num,year);
            Object price=CommuneUtil.valeur("SELECT PRIX FROM (SELECT PRIX FROM CM_TARIF_ACTE WHERE IDTYPEACTE='TADEMENAG' AND DATEDEBUT<=? AND (DATEFIN IS NULL OR DATEFIN>=?) ORDER BY DATEDEBUT DESC) WHERE ROWNUM=1",c,date,date);if(price==null)throw new CommuneException("Aucun tarif en vigueur");String aid="ACG"+String.format("%06d",((Number)CommuneUtil.valeur("SELECT GETSEQCM_ACTE_DEMENAGEMENT FROM DUAL",c)).longValue());String numero="ACG-"+year+"-"+String.format("%06d",num);String newFkt=target==null?CommuneUtil.texte(origin,"IDFOKOTANY"):CommuneUtil.texte(target,"IDFOKOTANY");String newLot=destination==null?idLot:destination;
            CommuneUtil.executer("INSERT INTO CM_ACTE_DEMENAGEMENT(ID,NUMEROACTE,DATEACTE,IDPERSONNE,IDFOKOTANY,IDLOT,MONTANT,EXONERE,ETAT,IDAGENT,TYPEDEMENAGEMENT,IDLOTORIGINE,IDLOTDESTINATION,COMMUNEDESTINATION,DATEDEMENAGEMENT) VALUES(?,?,?,?,?,?,?,0,1,?,?,?,?,?,?)",c,aid,numero,date,person,newFkt,newLot,price,agent,type,idLot,destination,communeDestination,date);count++;}
        return count;
    }
}
