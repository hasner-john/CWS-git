<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageRecherche, user.UserEJB, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");
    String msg = request.getParameter("msg");

    RemiseCpl o = new RemiseCpl();
    o.setNomTable("CIN_REMISE_CPL");
    String[] listeCrt = { "id", "categorieReserveeLib", "categorieRemiseeLib" };
    String[] listeInt = {};
    String[] libEntete = { "id", "categorieReserveeLib", "nombre", "valeur", "categorieRemiseeLib" };
    PageRecherche pr = new PageRecherche(o, request, listeCrt, listeInt, 4, libEntete, libEntete.length);
    pr.setTitre("Remises");
    pr.setUtilisateur(u);
    pr.setLien(lien);
    pr.setApres("cinema/remise-liste.jsp");
    pr.getFormu().getChamp("categorieReserveeLib").setLibelle("Categorie declencheuse");
    pr.getFormu().getChamp("categorieRemiseeLib").setLibelle("Categorie remise");
    pr.creerObjetPage(libEntete, null);
    pr.getTableau().setLien(new String[]{ lien + "?but=cinema/remise-fiche.jsp" });
    pr.getTableau().setColonneLien(new String[]{ "id" });
    pr.getTableau().setAttLien(new String[]{ "id" });
    pr.getTableau().setLibelleAffiche(new String[]{ "Id", "Categorie achetee", "Nombre minimum", "Remise (%)", "Categorie remisee" });
%>
<div class="content-wrapper">
  <section class="content-header"><h1><%= pr.getTitre() %></h1> <a class="btn btn-primary pull-right" href="<%= lien %>?but=cinema/remise-saisie.jsp">Nouvelle remise</a></section>
  <section class="content">
    <% out.println(CinemaHtml.navigation(lien, "Remises")); %>
    <% if (msg != null) { %><div class="alert alert-info"><%= CinemaHtml.h(msg) %></div><% } %>
    <form action="<%= pr.getLien() %>?but=<%= pr.getApres() %>" method="post" name="filtre">
      <% out.println(pr.getFormu().getHtmlEnsemble()); %>
    </form>
    <% out.println(pr.getTableauRecap().getHtml()); %><br>
    <% out.println(pr.getTableau().getHtml()); out.println(pr.getBasPage()); %>
  </section>
</div>
<% } catch (Throwable e) { e.printStackTrace(); %>
<div class="content-wrapper"><section class="content"><div class="alert alert-danger"><%= CinemaHtml.h(CinemaErreur.message(e)) %></div></section></div>
<% } %>
