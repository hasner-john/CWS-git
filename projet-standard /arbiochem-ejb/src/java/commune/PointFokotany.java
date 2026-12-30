package commune;
import bean.ClassMAPTable; import java.sql.Connection;
public class PointFokotany extends ClassMAPTable {
 private String id,idFokotany; private int ordre; private double latitude,longitude;
 public PointFokotany(){setNomTable("CM_POINT_FOKOTANY");}
 @Override public void construirePK(Connection c)throws Exception{preparePk("PFK","GETSEQCM_POINT_FOKOTANY");setId(makePK(c));}
 @Override public String getTuppleID(){return id;} @Override public String getAttributIDName(){return "id";}
 public static void remplacer(String f,double[][] pts,String u,Connection c)throws Exception{if(pts==null||pts.length<3)throw new CommuneException("Le contour doit contenir au moins 3 points");if(CommuneUtil.premier("SELECT ID FROM CM_FOKOTANY WHERE ID=? FOR UPDATE",c,f)==null)throw new CommuneException("Fokotany introuvable");for(double[]p:pts)if(p==null||p.length!=2||p[0]<-90||p[0]>90||p[1]<-180||p[1]>180)throw new CommuneException("Coordonnée de contour invalide");CommuneUtil.executer("DELETE FROM CM_POINT_FOKOTANY WHERE IDFOKOTANY=?",c,f);for(int i=0;i<pts.length;i++){String id="PFK"+String.format("%06d",((Number)CommuneUtil.valeur("SELECT GETSEQCM_POINT_FOKOTANY FROM DUAL",c)).longValue());CommuneUtil.executer("INSERT INTO CM_POINT_FOKOTANY(ID,IDFOKOTANY,ORDRE,LATITUDE,LONGITUDE) VALUES(?,?,?,?,?)",c,id,f,i+1,pts[i][0],pts[i][1]);}}
 public String getId(){return id;}public void setId(String v){id=v;}public String getIdFokotany(){return idFokotany;}public void setIdFokotany(String v){idFokotany=v;}public int getOrdre(){return ordre;}public void setOrdre(int v){ordre=v;}public double getLatitude(){return latitude;}public void setLatitude(double v){latitude=v;}public double getLongitude(){return longitude;}public void setLongitude(double v){longitude=v;}
}
