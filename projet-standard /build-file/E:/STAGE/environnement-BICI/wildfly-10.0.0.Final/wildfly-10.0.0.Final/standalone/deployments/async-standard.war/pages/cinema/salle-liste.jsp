<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageRecherche, user.UserEJB, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");
    String msg = request.getParameter("msg");

    SalleCpl o = new SalleCpl();
    o.setNomTable("CIN_SALLE_CPL");
    String[] listeCrt  = { "id", "nom" };
    String[] listeInt  = {};
    String[] libEntete = { "id", "nom", "nbLigne", "nbColonne", "nbPlaces", "nbPlacesCreees" };
    PageRecherche pr = new PageRecherche(o, request, listeCrt, listeInt, 4, libEntete, libEntete.length);
    pr.setTitre("Salles");
    pr.setUtilisateur(u);
    pr.setLien(lien);
    pr.setApres("cinema/salle-liste.jsp");

    pr.getFormu().getChamp("id").setLibelle("Id");
    pr.getFormu().getChamp("nom").setLibelle("Nom");
    pr.creerObjetPage(libEntete, null);
    pr.getTableau().setLien(new String[]{ lien + "?but=cinema/salle-fiche.jsp" });
    pr.getTableau().setColonneLien(new String[]{ "id" });
    pr.getTableau().setAttLien(new String[]{ "id" });
    pr.getTableau().setLibelleAffiche(new String[]{ "Id", "Nom", "Lignes", "Colonnes", "Places pr&eacute;vues", "Places cr&eacute;&eacute;es" });
%>
<div class="content-wrapper">
  <section class="content-header"><h1><%= pr.getTitre() %></h1> <a class="btn btn-primary pull-right" href="<%= lien %>?but=cinema/salle-saisie.jsp">Nouveau</a></section>
  <section class="content">
    <% out.println(CinemaHtml.navigation(lien, "Salles")); %>
    <% if (msg != null) { %><div class="alert alert-info"><%= CinemaHtml.h(msg) %></div><% } %>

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
