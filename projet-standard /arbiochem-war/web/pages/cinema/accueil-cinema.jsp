<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageRecherche, user.UserEJB, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");
    String msg = request.getParameter("msg");

    ProjectionCpl o = new ProjectionCpl();
    o.setNomTable("CIN_PROJECTION_CPL");
    String[] listeCrt  = { "id", "filmLib", "salleLib" };
    String[] listeInt  = {};
    String[] libEntete = { "id", "filmLib", "salleLib", "daty", "heureDebut", "heureFin", "nbLibres", "nbPlaces" };
    PageRecherche pr = new PageRecherche(o, request, listeCrt, listeInt, 4, libEntete, libEntete.length);
    pr.setTitre("Projections");
    pr.setUtilisateur(u);
    pr.setLien(lien);
    pr.setApres("cinema/accueil-cinema.jsp");
    if (!"1".equals(request.getParameter("tout"))) pr.setAWhere(" and AVENIR = 1");
    pr.getFormu().getChamp("id").setLibelle("Id");
    pr.getFormu().getChamp("filmLib").setLibelle("Film");
    pr.getFormu().getChamp("salleLib").setLibelle("Salle");
    pr.creerObjetPage(libEntete, null);
    pr.getTableau().setLien(new String[]{ lien + "?but=cinema/plan-salle.jsp" });
    pr.getTableau().setColonneLien(new String[]{ "filmLib" });
    pr.getTableau().setAttLien(new String[]{ "id" });
    pr.getTableau().setLibelleAffiche(new String[]{ "Id", "Film (voir le plan)", "Salle", "Date", "D&eacute;but", "Fin", "Places libres", "Places" });
%>
<div class="content-wrapper">
  <section class="content-header"><h1><%= pr.getTitre() %></h1></section>
  <section class="content">
    <% out.println(CinemaHtml.navigation(lien, "Accueil")); %>
    <% if (msg != null) { %><div class="alert alert-info"><%= CinemaHtml.h(msg) %></div><% } %>
    <p>Afficher : <a href="<%= lien %>?but=cinema/accueil-cinema.jsp">projections &agrave; venir</a> | <a href="<%= lien %>?but=cinema/accueil-cinema.jsp&tout=1">toutes</a></p>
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
