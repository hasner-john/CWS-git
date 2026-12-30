package commune;
import java.sql.Connection;
import java.util.Map;
public final class Encaissement {
 private Encaissement(){}
 public static String encaisser(String idActe,double montant,String mode,String agent,Connection c)throws Exception{
  if(c==null)throw new CommuneException("Connexion transactionnelle obligatoire");if(montant<=0)throw new CommuneException("Le montant doit etre strictement positif");if(!("Especes".equalsIgnoreCase(mode)||"Mobile money".equalsIgnoreCase(mode)||"Cheque".equalsIgnoreCase(mode)))throw new CommuneException("Mode de paiement invalide");
  ActeBase act=ActeBase.charger(idActe,c);if(act==null)throw new CommuneException("Acte introuvable");Map<String,Object> locked=CommuneUtil.premier("SELECT ETAT FROM "+act.getNomTable()+" WHERE ID=? FOR UPDATE",c,idActe);if(locked==null||((Number)CommuneUtil.obj(locked,"ETAT")).intValue()!=11)throw new CommuneException("L’acte doit etre vise avant paiement");
  Map<String,Object> a=CommuneUtil.premier("SELECT IDTYPEACTE,RESTE FROM V_CM_ACTE_SOLDE WHERE ID=?",c,idActe);if(a==null)throw new CommuneException("Acte introuvable");double reste=((Number)CommuneUtil.obj(a,"RESTE")).doubleValue();double somme=Math.round(montant*100.0)/100.0;if(somme<=0||somme>reste)throw new CommuneException("Montant superieur au reste a payer ou invalide");
  String id="ECS"+String.format("%06d",((Number)CommuneUtil.valeur("SELECT GETSEQCM_ENCAISSEMENT FROM DUAL",c)).longValue());CommuneUtil.executer("INSERT INTO CM_ENCAISSEMENT(ID,IDACTE,IDTYPEACTE,MONTANT,DATYPAIEMENT,MODEPAIEMENT,NUMERORECU,IDFOKOTANY,IDLOT,IDAGENT) VALUES(?,?,?,?,SYSDATE,?,?,?,?,?)",c,id,idActe,CommuneUtil.obj(a,"IDTYPEACTE"),somme,mode,"REC-"+id,act.getIdFokotany(),act.getIdLot(),Integer.valueOf(agent));return id;
 }
}
