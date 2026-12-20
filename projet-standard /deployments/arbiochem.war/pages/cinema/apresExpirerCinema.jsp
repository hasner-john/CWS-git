<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="user.UserEJB, java.sql.Connection, utilitaire.UtilDB, cinema.service.*" %>
<%! static String enc(String s) throws Exception { return java.net.URLEncoder.encode(s, "UTF-8"); } %>
<%
    // Liberer les places des reservations dont la date limite est depassee (statut annulee).
    UserEJB u = (UserEJB) session.getValue("u");
    String lien = (String) session.getValue("lien");
    Connection c = null;
    String but = null;
    String erreur = null;
    try {
        if (!"POST".equalsIgnoreCase(request.getMethod())) throw new Exception("Methode POST obligatoire");
        CinemaService.verifierAdmin(u);
        String usr = CinemaService.idUtilisateur(u);
        c = new UtilDB().GetConn();
        c.setAutoCommit(false);
        int n = CinemaService.expirerEchues(usr, c, null);
        c.commit();
        but = "cinema/reservation-liste.jsp&msg=" + enc(n + " reservation(s) echue(s) liberee(s)");
    } catch (Throwable e) {
        e.printStackTrace();
        try { if (c != null) c.rollback(); } catch (Exception x) {}
        erreur = CinemaErreur.message(e);
    } finally {
        try { if (c != null) c.close(); } catch (Exception x) {}
    }
%>
<script>
<% if (erreur == null) { %>
document.location.replace("<%= CinemaErreur.pourJs(lien) %>?but=<%= but %>");
<% } else { %>
alert('<%= CinemaErreur.pourJs(erreur) %>');
history.back();
<% } %>
</script>
