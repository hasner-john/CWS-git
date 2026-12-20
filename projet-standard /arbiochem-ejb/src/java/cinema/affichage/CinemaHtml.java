package cinema.affichage;

import cinema.CinemaDb;
import cinema.ConstanteCinema;

/** Petits utilitaires d'affichage : echappement HTML et listes d'options. */
public class CinemaHtml {

    public static String navigation(String lien, String actif) {
        String[][] pages = {
            {"cinema/accueil-cinema.jsp", "Accueil"},
            {"cinema/projection-liste.jsp", "Projections"},
            {"cinema/reservation-liste.jsp", "Reservations"},
            {"cinema/salle-liste.jsp", "Salles"},
            {"cinema/film-liste.jsp", "Films"},
            {"cinema/categorie-liste.jsp", "Categories"},
            {"cinema/remise-liste.jsp", "Remises"},
            {"cinema/paiement-liste.jsp", "Paiements"}
        };
        StringBuilder s = new StringBuilder("<div class=\"btn-group cinema-nav\" style=\"margin-bottom:15px\">");
        for (String[] p : pages) {
            String cls = p[1].equals(actif) ? "btn btn-primary" : "btn btn-default";
            s.append("<a class=\"").append(cls).append("\" href=\"").append(h(lien))
             .append("?but=").append(p[0]).append("\">").append(h(p[1])).append("</a>");
        }
        s.append("</div>");
        return s.toString();
    }

    public static String h(Object o) {
        if (o == null) return "";
        return String.valueOf(o).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    public static String lettre(int l) {
        StringBuilder s = new StringBuilder();
        while (l > 0) {
            int r = (l - 1) % 26;
            s.insert(0, (char) ('A' + r));
            l = (l - 1) / 26;
        }
        return s.toString();
    }

    /** Requete a deux colonnes (valeur, libelle) -> balises option. Une erreur donne une liste vide. */
    public static String options(String sql, String selected, boolean avecVide, Object... p) {
        StringBuilder s = new StringBuilder();
        if (avecVide) s.append("<option value=\"\">-- choisir --</option>");
        try {
            for (String[] r : CinemaDb.lignes(null, sql, p)) {
                s.append("<option value=\"").append(h(r[0])).append("\"")
                 .append(r[0].equals(selected) ? " selected" : "").append(">").append(h(r[1])).append("</option>");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return s.toString();
    }

    public static String optionsModes() {
        return options("select ID, VAL from MODEPAIEMENT order by VAL", ConstanteCinema.ID_MODE_PAIEMENT_DEFAUT, true);
    }

    public static String optionsCaisses() {
        return options("select ID, VAL from CAISSE order by VAL", ConstanteCinema.ID_CAISSE, true);
    }

    public static String optionsCategories() {
        return options("select ID, NOM || ' (' || PRIX || ')' from CIN_CATEGORIE order by NOM", "", true);
    }

    public static String optionsLignes(String idSalle) throws Exception {
        int n = CinemaDb.entier(null, "select NBLIGNE from CIN_SALLE where ID = ?", idSalle);
        StringBuilder s = new StringBuilder();
        for (int l = 1; l <= n; l++)
            s.append("<option value=\"").append(l).append("\">Rangee ").append(lettre(l)).append(" (ligne ").append(l).append(")</option>");
        return s.toString();
    }
}
