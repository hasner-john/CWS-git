package commune;

import bean.ClassEtat;
import java.sql.Connection;
import java.sql.Date;
import java.util.Map;
import java.lang.reflect.Method;

/** Common APJ state machine for civil-registry acts. State 1 is draft, 11 visa, 0 cancelled. */
public abstract class ActeBase extends ClassEtat {
    private String id,numeroActe,idPersonne,idFokotany,idLot,motifExoneration,observations;
    private Date dateActe;
    private double montant;
    private int exonere,idAgent;
    protected ActeBase(String table){setNomTable(table);}
    protected abstract String typeActe();
    protected abstract String prefixe();
    protected boolean exigeResidence(){return false;}
    protected boolean accepteDecede(){return false;}
    protected void verifierSpecifique(Connection c)throws Exception { }
    protected void verifierAvantVisa(Connection c)throws Exception { verifierPersonne(c); }
    protected void appliquerEffets(String u,Connection c)throws Exception { }
    protected void verifierPersonne(Connection c)throws Exception {Map<String,Object> p=CommuneUtil.premier("SELECT STATUTVITAL FROM CM_PERSONNE WHERE ID=? FOR UPDATE",c,idPersonne);if(p==null)throw new CommuneException("Personne introuvable");if(!accepteDecede()&&"decede".equalsIgnoreCase(CommuneUtil.texte(p,"STATUTVITAL")))throw new CommuneException("Une personne decedee ne peut pas recevoir cet acte");}
    protected void fixerLieu(Connection c)throws Exception {Map<String,Object> r=CommuneUtil.premier("SELECT IDLOT,IDFOKOTANY FROM V_CM_PERSONNE_LOT WHERE ID=?",c,idPersonne);if(r!=null){if(idLot==null)idLot=CommuneUtil.texte(r,"IDLOT");if(idFokotany==null)idFokotany=CommuneUtil.texte(r,"IDFOKOTANY");}if(exigeResidence()&&idLot==null)throw new CommuneException("Cette personne n'a pas de residence active");}
    @Override public void construirePK(Connection c)throws Exception {preparePk(prefixe(),"GETSEQ"+getNomTable());setId(makePK(c));}
    @Override public String getTuppleID(){return id;}
    @Override public String getAttributIDName(){return "id";}
    @Override public String getValColLibelle(){return numeroActe;}
    @Override public void controler(Connection c)throws Exception {super.controler(c);if(dateActe==null)dateActe=new Date(System.currentTimeMillis());if(dateActe.after(new Date(System.currentTimeMillis())))throw new CommuneException("La date de l'acte ne peut pas etre future");setEtat(ConstanteCommune.ETAT_CREE);if(idPersonne!=null)verifierPersonne(c);fixerLieu(c);verifierSpecifique(c);if(exonere==1){if(CommuneUtil.vide(motifExoneration))throw new CommuneException("Motif d'exoneration obligatoire");montant=0;}else{Object p=CommuneUtil.valeur("SELECT PRIX FROM (SELECT PRIX FROM CM_TARIF_ACTE WHERE IDTYPEACTE=? AND DATEDEBUT<=? AND (DATEFIN IS NULL OR DATEFIN>=?) ORDER BY DATEDEBUT DESC) WHERE ROWNUM=1",c,typeActe(),dateActe,dateActe);if(p==null)throw new CommuneException("Aucun tarif en vigueur");montant=((Number)p).doubleValue();}numeroter(c);}
    private void numeroter(Connection c)throws Exception {int year=Integer.parseInt(dateActe.toString().substring(0,4));CommuneUtil.premier("SELECT ID FROM CM_TYPE_ACTE WHERE ID=? FOR UPDATE",c,typeActe());Map<String,Object> counter=CommuneUtil.premier("SELECT DERNIER FROM CM_COMPTEUR_ACTE WHERE IDTYPEACTE=? AND ANNEE=? FOR UPDATE",c,typeActe(),year);int next=counter==null?1:((Number)CommuneUtil.obj(counter,"DERNIER")).intValue()+1;if(counter==null)CommuneUtil.executer("INSERT INTO CM_COMPTEUR_ACTE(IDTYPEACTE,ANNEE,DERNIER) VALUES(?,?,1)",c,typeActe(),year);else CommuneUtil.executer("UPDATE CM_COMPTEUR_ACTE SET DERNIER=? WHERE IDTYPEACTE=? AND ANNEE=?",c,next,typeActe(),year);numeroActe=prefixe()+"-"+year+"-"+String.format("%06d",next);}
    protected void exigerCree(Connection c)throws Exception {Map<String,Object>a=CommuneUtil.premier("SELECT ETAT FROM "+getNomTable()+" WHERE ID=? FOR UPDATE",c,id);if(a==null||((Number)CommuneUtil.obj(a,"ETAT")).intValue()!=ConstanteCommune.ETAT_CREE)throw new CommuneException("Seul un acte cree peut etre modifie ou vise");}
    @Override public int updateObject(String u,Connection c)throws Exception {exigerCree(c);return super.updateObject(u,c);}
    @Override public Object validerObject(String u,Connection c)throws Exception {exigerCree(c);verifierAvantVisa(c);Object result=super.validerObject(u,c);appliquerEffets(u,c);return result;}
    @Override public void controleAnnuler(Connection c)throws Exception {exigerCree(c);super.controleAnnuler(c);}
    public static ActeBase charger(String id)throws Exception{return charger(id,null);}
    public static ActeBase charger(String id,Connection c)throws Exception {if(id==null)return null;String[][] map={{"ACR","ActeResidence"},{"ACC","ActeCertification"},{"ACL","ActeLegalisation"},{"ACN","ActeNaissance"},{"ACD","ActeDeces"},{"ACG","ActeDemenagement"},{"ACM","ActeMariage"},{"ACV","ActeDivorce"}};for(String[] row:map)if(id.startsWith(row[0])){ActeBase act=(ActeBase)Class.forName("commune."+row[1]).newInstance();Map<String,Object> data=CommuneUtil.premier("SELECT * FROM "+act.getNomTable()+" WHERE ID=?",c,id);if(data==null)return null;for(Map.Entry<String,Object> e:data.entrySet()){String field=e.getKey().toLowerCase(java.util.Locale.ROOT);String setter="set"+Character.toUpperCase(field.charAt(0))+field.substring(1);Object value=e.getValue();for(Method m:act.getClass().getMethods())if(m.getName().equalsIgnoreCase(setter)&&m.getParameterTypes().length==1){Class<?> target=m.getParameterTypes()[0];if(value instanceof java.sql.Timestamp&&target==Date.class)value=new Date(((java.sql.Timestamp)value).getTime());if(value instanceof Number){Number n=(Number)value;if(target==int.class||target==Integer.class)value=n.intValue();else if(target==double.class||target==Double.class)value=n.doubleValue();else if(target==long.class||target==Long.class)value=n.longValue();}if(value==null||target.isAssignableFrom(value.getClass())||target.isPrimitive())try{m.invoke(act,value);}catch(Exception ignored){}break;}}return act;}return null;}
    public static Object delivrer(String id,double verse,String mode,String u,Connection c)throws Exception {ActeBase a=charger(id,c);if(a==null)throw new CommuneException("Acte inconnu");a.validerObject(u,c);if(verse>0)Encaissement.encaisser(id,verse,mode,u,c);return a;}
    public String getId(){return id;} public void setId(String v){id=v;} public String getNumeroActe(){return numeroActe;} public void setNumeroActe(String v){numeroActe=v;} public Date getDateActe(){return dateActe;} public void setDateActe(Date v){dateActe=v;} public String getIdPersonne(){return idPersonne;} public void setIdPersonne(String v){idPersonne=v;} public String getIdFokotany(){return idFokotany;} public void setIdFokotany(String v){idFokotany=v;} public String getIdLot(){return idLot;} public void setIdLot(String v){idLot=v;} public double getMontant(){return montant;} public void setMontant(double v){montant=v;} public int getExonere(){return exonere;} public void setExonere(int v){exonere=v;} public String getMotifExoneration(){return motifExoneration;} public void setMotifExoneration(String v){motifExoneration=v;} public int getIdAgent(){return idAgent;} public void setIdAgent(int v){idAgent=v;} public String getObservations(){return observations;} public void setObservations(String v){observations=v;}
}
