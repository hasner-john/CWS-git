<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageRecherche, user.UserEJB, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");
    String msg = request.getParameter("msg");

    PlaceCpl o = new PlaceCpl();
    o.setNomTable("CIN_PLACE_CPL");
    String[] listeCrt  = { "numero", "salleLib", "categorieLib" };
    String[] listeInt  = {};
    String[] libEntete = { "id", "salleLib", "numero", "ligne", "colonne", "categorieLib", "prix" };
    PageRecherche pr = new PageRecherche(o, request, listeCrt, listeInt, 4, libEntete, libEntete.length);
    pr.setTitre("Places");
    pr.setUtilisateur(u);
    pr.setLien(lien);
    pr.setApres("cinema/place-liste.jsp");
    String idSalleF = request.getParameter("idSalle");
    if (idSalleF != null && idSalleF.matches("[A-Za-z0-9_]+")) pr.setAWhere(" and IDSALLE = '" + idSalleF + "'");
    pr.getFormu().getChamp("numero").setLibelle("Num&eacute;ro");
    pr.getFormu().getChamp("salleLib").setLibelle("Salle");
    pr.getFormu().getChamp("categorieLib").setLibelle("Cat&eacute;gorie");
    pr.creerObjetPage(libEntete, null);

    pr.getTableau().setLibelleAffiche(new String[]{ "Id", "Salle", "Num&eacute;ro", "Ligne", "Colonne", "Cat&eacute;gorie", "Prix (Ar)" });
%>
<div class="content-wrapper">
  <section class="content-header"><h1><%= pr.getTitre() %></h1></section>
  <section class="content">
    <% if (msg != null) { %><div class="alert alert-info"><%= CinemaHtml.h(msg) %></div><% } %>
    <p><a href="<%= lien %>?but=cinema/salle-liste.jsp">&larr; Salles</a> (les places se g&eacute;n&egrave;rent et se r&eacute;gleent depuis la fiche d'une salle)</p>
    <form action="<%= pr.getLien() %>?but=<%= pr.getApres() %>" method="post" name="filtre">
      <% out.println(pr.getFormu().getHtmlEnsemble()); %>
    </form>
    <% out.println(pr.getTableauRecap().getHtml()); %>
    <br>
    <% out.println(pr.getTableau().getHtml());
       out.println(pr.getBasPage()); %>
  </section>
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
