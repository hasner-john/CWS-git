package cinema.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Traduit les erreurs Oracle / framework en messages lisibles, et protege l'affichage JavaScript. */
public class CinemaErreur {

    public static String message(Throwable e) {
        String m = e.getMessage();
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
            if (t.getMessage() != null) m = t.getMessage();
        }
        if (m == null) return e.getClass().getSimpleName();
        Matcher x = Pattern.compile("ORA-20\\d\\d\\d: ([^\\n]*)").matcher(m);          // messages des triggers du script SQL
        if (x.find()) return x.group(1);
        if (m.contains("ORA-00001")) return "Doublon : cette place ou cette valeur existe deja";
        if (m.contains("ORA-02292")) return "Suppression impossible : des elements dependants existent";
        if (m.contains("ORA-02291")) return "Reference inexistante (client, caisse, mode de paiement, projection...)";
        if (m.contains("ORA-02290")) return "Valeur refusee par une contrainte de la base";
        if (m.contains("ORA-01400")) return "Une valeur obligatoire est manquante";
        if (m.contains("ORA-00054")) return "Ressource occupee par une autre operation, reessayer";
        return m;
    }

    /** Echappe un texte pour l'inserer dans une chaine JavaScript entre apostrophes (alert('...')). */
    public static String pourJs(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("'", "\\'").replace("\"", "\\\"")
                .replace("\r", " ").replace("\n", " ").replace("<", "\\u003c");
    }
}
