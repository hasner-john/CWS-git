<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageRecherche, user.UserEJB, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");
    String msg = request.getParameter("msg");

    PaiementCpl o = new PaiementCpl();
    o.setNomTable("CIN_PAIEMENT_CPL");
    String[] listeCrt  = { "id", "clientLib" };
    String[] listeInt  = {};
    String[] libEntete = { "id", "daty", "heure", "clientLib", "modePaiementLib", "montant", "nbBillets", "etatLib" };
    PageRecherche pr = new PageRecherche(o, request, listeCrt, listeInt, 4, libEntete, libEntete.length);
    pr.setTitre("Paiements");
    pr.setUtilisateur(u);
    pr.setLien(lien);
    pr.setApres("cinema/paiement-liste.jsp");
    String etatf = request.getParameter("etatf");
    StringBuilder aw = new StringBuilder();
    if ("ech".equals(etatf)) aw.append(" and ECHUE = 1");
    else if (etatf != null && etatf.matches("\\d+")) aw.append(" and ETAT = ").append(etatf);
    pr.setAWhere(aw.toString());
    pr.getFormu().getChamp("id").setLibelle("Id");
    pr.getFormu().getChamp("clientLib").setLibelle("Client");
    pr.creerObjetPage(libEntete, null);
    pr.getTableau().setLien(new String[]{ lien + "?but=cinema/paiement-fiche.jsp" });
    pr.getTableau().setColonneLien(new String[]{ "id" });
    pr.getTableau().setAttLien(new String[]{ "id" });
    pr.getTableau().setLibelleAffiche(new String[]{ "Id", "Date", "Heure", "Client", "Mode", "Montant (Ar)", "Billets", "&Eacute;tat" });
%>
<div class="content-wrapper">
  <section class="content-header"><h1><%= pr.getTitre() %></h1></section>
  <section class="content">
    <% out.println(CinemaHtml.navigation(lien, "Paiements")); %>
    <% if (msg != null) { %><div class="alert alert-info"><%= CinemaHtml.h(msg) %></div><% } %>
    <p>Filtres : <a href="<%= lien %>?but=cinema/paiement-liste.jsp">tous</a> |
      <a href="<%= lien %>?but=cinema/paiement-liste.jsp&etatf=11">valides</a> |
      <a href="<%= lien %>?but=cinema/paiement-liste.jsp&etatf=0">annul&eacute;s</a></p>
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
