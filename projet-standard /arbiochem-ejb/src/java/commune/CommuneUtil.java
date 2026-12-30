package commune;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import utilitaire.UtilDB;

public final class CommuneUtil {
    public interface SqlWork<T> { T run(Connection c) throws Exception; }
    private CommuneUtil() { }

    public static <T> T transaction(SqlWork<T> work) throws Exception {
        Connection c = new UtilDB().GetConn();
        try {
            c.setAutoCommit(false);
            try { T value = work.run(c); c.commit(); return value; }
            catch (Exception e) { try { c.rollback(); } catch (SQLException ignored) { } throw e; }
        } finally { try { c.close(); } catch (SQLException ignored) { } }
    }

    public static <T> T lecture(Connection c, SqlWork<T> work) throws Exception {
        if (c != null) return work.run(c);
        Connection owned = new UtilDB().GetConn();
        try { return work.run(owned); } finally { try { owned.close(); } catch (SQLException ignored) { } }
    }

    public static List<Map<String,Object>> lire(String sql, Connection c, Object... args) throws Exception {
        return lecture(c, x -> {
            PreparedStatement st = x.prepareStatement(sql);
            try { bind(st,args); ResultSet rs = st.executeQuery(); try {
                List<Map<String,Object>> rows = new ArrayList<Map<String,Object>>();
                ResultSetMetaData md = rs.getMetaData();
                while (rs.next()) { Map<String,Object> row = new LinkedHashMap<String,Object>(); for(int i=1;i<=md.getColumnCount();i++) row.put(md.getColumnLabel(i).toUpperCase(Locale.ROOT),rs.getObject(i)); rows.add(row); }
                return rows;
            } finally { rs.close(); } } finally { st.close(); }
        });
    }
    public static Map<String,Object> premier(String sql, Connection c, Object... args) throws Exception { List<Map<String,Object>> rows=lire(sql,c,args); return rows.isEmpty()?null:rows.get(0); }
    public static Object valeur(String sql, Connection c, Object... args) throws Exception { Map<String,Object> row=premier(sql,c,args); return row==null||row.isEmpty()?null:row.values().iterator().next(); }
    public static int executer(String sql, Connection c, Object... args) throws Exception {
        return lecture(c,x->{PreparedStatement st=x.prepareStatement(sql);try{bind(st,args);return st.executeUpdate();}finally{st.close();}});
    }
    private static void bind(PreparedStatement st,Object[] args)throws SQLException { if(args!=null)for(int i=0;i<args.length;i++)st.setObject(i+1,args[i]); }
    public static String texte(Map<String,Object> row,String key){Object v=obj(row,key);return v==null?null:String.valueOf(v);}
    public static double nombre(Map<String,Object> row,String key){Object v=obj(row,key);return v==null?0:((Number)v).doubleValue();}
    public static Date date(Map<String,Object> row,String key){Object v=obj(row,key);return v instanceof Date?(Date)v:null;}
    public static boolean has(Map<String,Object> row,String key){return row!=null&&row.containsKey(key.toUpperCase(Locale.ROOT));}
    public static Object obj(Map<String,Object> row,String key){return row==null?null:row.get(key.toUpperCase(Locale.ROOT));}
    public static boolean vide(String v){return v==null||v.trim().isEmpty();}
    public static String nul(String v){return vide(v)?null:v.trim();}
    public static String requis(String v,String nom)throws CommuneException{if(vide(v))throw new CommuneException(nom+" obligatoire");return v.trim();}
    public static String jour(Date d){return d==null?null:d.toString();}
    public static Date jourSql(String d)throws CommuneException{if(vide(d))return null;try{return Date.valueOf(d.trim());}catch(IllegalArgumentException e){throw new CommuneException("Date invalide (format yyyy-MM-dd)");}}
    public static String fr(double n){return String.format(Locale.FRANCE,"%.2f",n);}
    /** SQL scope fragment for a chef de fokotany; bind the session REFUSER as parameter. */
    public static String PERIM(String alias){if(alias==null||!alias.matches("[A-Za-z][A-Za-z0-9_]*"))throw new IllegalArgumentException("Alias SQL invalide");return " AND "+alias+".ID IN (SELECT IDFOKOTANY FROM CM_USER_FOKOTANY WHERE REFUSER=?)";}
    public static String perim(String alias){return PERIM(alias);}
    public static String h(Object v){if(v==null)return "";String s=String.valueOf(v);return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;");}
}
