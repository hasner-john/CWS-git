package cinema;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import utilitaire.UtilDB;

/** Acces JDBC parametre. Si la connexion est null, une connexion temporaire (lecture) est ouverte. */
public class CinemaDb {

    public static boolean vide(String s) { return s == null || s.trim().isEmpty(); }

    public static List<String[]> lignes(Connection c, String sql, Object... p) throws Exception {
        boolean ouvert = false;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            if (c == null) { c = new UtilDB().GetConn(); ouvert = true; }
            ps = c.prepareStatement(sql);
            for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
            rs = ps.executeQuery();
            int n = rs.getMetaData().getColumnCount();
            List<String[]> res = new ArrayList<String[]>();
            while (rs.next()) {
                String[] l = new String[n];
                for (int i = 0; i < n; i++) l[i] = rs.getString(i + 1);
                res.add(l);
            }
            return res;
        } finally {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
            if (ouvert && c != null) c.close();
        }
    }

    public static String un(Connection c, String sql, Object... p) throws Exception {
        List<String[]> l = lignes(c, sql, p);
        return l.isEmpty() ? null : l.get(0)[0];
    }

    public static int entier(Connection c, String sql, Object... p) throws Exception {
        String v = un(c, sql, p);
        return v == null ? 0 : (int) Math.round(Double.parseDouble(v));
    }

    public static double decimal(Connection c, String sql, Object... p) throws Exception {
        String v = un(c, sql, p);
        return v == null ? 0 : Double.parseDouble(v);
    }

    public static int maj(Connection c, String sql, Object... p) throws Exception {
        PreparedStatement ps = null;
        try {
            ps = c.prepareStatement(sql);
            for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
            return ps.executeUpdate();
        } finally {
            if (ps != null) ps.close();
        }
    }

    /** Libelle de l'action ecrite dans HISTORIQUE (setActionValidation), appele par reflexion. */
    public static void actionHistorique(Object o, String label) {
        for (Class k = o.getClass(); k != null; k = k.getSuperclass()) {
            try {
                java.lang.reflect.Method m = k.getDeclaredMethod("setActionValidation", String.class);
                m.setAccessible(true);
                m.invoke(o, label);
                return;
            } catch (NoSuchMethodException e) {
                // remonter dans la hierarchie
            } catch (Exception e) {
                return;
            }
        }
    }
}
