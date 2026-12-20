<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageInsert, affichage.Liste, user.UserEJB, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");

    Categorie o = new Categorie();
    o.setNomTable("CIN_CATEGORIE");
    PageInsert pi = new PageInsert(o, request, u);
    pi.setLien(lien);
    String acte = "update".equalsIgnoreCase(request.getParameter("acte")) ? "update" : "insert";
    String id = request.getParameter("id");
    pi.setTitre(acte.equals("update") ? "Modification d'une cat&eacute;gorie" : "Nouvelle cat&eacute;gorie");
    pi.getFormu().getChamp("nom").setLibelle("Nom");
    pi.getFormu().getChamp("prix").setLibelle("Prix (Ar)");

    pi.getFormu().setOrdre(new String[]{ "nom", "prix" });
    pi.preparerDataFormu();
    pi.getFormu().makeHtmlInsertTabIndex();
%>
<div class="content-wrapper">
  <h1><%= pi.getTitre() %></h1>
  <form action="<%= pi.getLien() %>?but=apresTarif.jsp" method="post" name="CIN_CATEGORIE" id="CIN_CATEGORIE">
    <% out.println(pi.getFormu().getHtmlInsert());
       out.println(pi.getHtmlAddOnPopup()); %>
    <input name="acte" type="hidden" value="<%= acte %>">
    <% if (acte.equals("update") && id != null) { %><input name="id" type="hidden" value="<%= CinemaHtml.h(id) %>"><% } %>
    <input name="bute" type="hidden" value="cinema/categorie-fiche.jsp">
    <input name="classe" type="hidden" value="cinema.Categorie">
    <input name="nomtable" type="hidden" value="CIN_CATEGORIE">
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
