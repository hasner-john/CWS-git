<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageInsert, affichage.Liste, user.UserEJB, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");

    Projection o = new Projection();
    o.setNomTable("CIN_PROJECTION");
    PageInsert pi = new PageInsert(o, request, u);
    pi.setLien(lien);
    String acte = "update".equalsIgnoreCase(request.getParameter("acte")) ? "update" : "insert";
    String id = request.getParameter("id");
    pi.setTitre(acte.equals("update") ? "Modification d'une projection" : "Nouvelle projection");
    pi.getFormu().getChamp("idFilm").setLibelle("Film");
    pi.getFormu().getChamp("idSalle").setLibelle("Salle");
    pi.getFormu().getChamp("daty").setLibelle("Date de d&eacute;but");
    pi.getFormu().getChamp("heureDebut").setLibelle("Heure de d&eacute;but (HH:MM)");
    pi.getFormu().getChamp("datyFin").setLibelle("Date de fin");
    pi.getFormu().getChamp("heureFin").setLibelle("Heure de fin (HH:MM)");
    Liste[] liste = new Liste[2];
    liste[0] = new Liste("idFilm", new Film(), "titre", "id");
    liste[1] = new Liste("idSalle", new Salle(), "nom", "id");
    pi.getFormu().changerEnChamp(liste);
    pi.getFormu().setOrdre(new String[]{ "idFilm", "idSalle", "daty", "heureDebut", "datyFin", "heureFin" });
    pi.preparerDataFormu();
    pi.getFormu().makeHtmlInsertTabIndex();
%>
<div class="content-wrapper">
  <h1><%= pi.getTitre() %></h1>
  <form action="<%= pi.getLien() %>?but=apresTarif.jsp" method="post" name="CIN_PROJECTION" id="CIN_PROJECTION">
    <% out.println(pi.getFormu().getHtmlInsert());
       out.println(pi.getHtmlAddOnPopup()); %>
    <input name="acte" type="hidden" value="<%= acte %>">
    <% if (acte.equals("update") && id != null) { %><input name="id" type="hidden" value="<%= CinemaHtml.h(id) %>"><% } %>
    <input name="bute" type="hidden" value="cinema/projection-fiche.jsp">
    <input name="classe" type="hidden" value="cinema.Projection">
    <input name="nomtable" type="hidden" value="CIN_PROJECTION">
  </form>
</div>
<% } catch (Throwable e) { e.printStackTrace(); %>
<div class="content-wrapper"><section class="content">
  <div class="alert alert-danger"><%= CinemaHtml.h(CinemaErreur.message(e)) %></div>
  <details><summary>D&eacute;tail technique (&agrave; retirer en production)</summary><pre><%
    java.io.StringWriter sw = new java.io.StringWriter();
    e.printStackTrace(new java.io.PrintWriter(sw));
    out.print(CinemaHtml.h(sw.toString()));
  %></pre></details>
</section></div>
<% } %>
