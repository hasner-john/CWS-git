<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="user.UserEJB, java.sql.Connection, utilitaire.UtilDB, cinema.service.*" %>
<%! static String enc(String s) throws Exception { return java.net.URLEncoder.encode(s, "UTF-8"); } %>
<%
    // Reserver des places (plan de salle). Une transaction : tout ou rien.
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
        int duree = 0;
        try { duree = Integer.parseInt(request.getParameter("duree")); } catch (Exception x) { duree = 0; }
        String idRes = CinemaService.reserver(usr, c, request.getParameter("idProjection"), request.getParameter("idClient"),
                request.getParameter("nom"), request.getParameter("telephone"), request.getParameterValues("places"), duree);
        c.commit();
        but = "cinema/reservation-fiche.jsp&id=" + enc(idRes);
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
