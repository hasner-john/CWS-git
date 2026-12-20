<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageInsert, affichage.Liste, user.UserEJB, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");

    Remise o = new Remise();
    o.setNomTable("CIN_REMISE");
    PageInsert pi = new PageInsert(o, request, u);
    pi.setLien(lien);
    String acte = "update".equalsIgnoreCase(request.getParameter("acte")) ? "update" : "insert";
    String id = request.getParameter("id");
    pi.setTitre(acte.equals("update") ? "Modification d'une remise" : "Nouvelle remise");
    pi.getFormu().getChamp("idCategorieReservee").setLibelle("Categorie achetee (declencheuse)");
    pi.getFormu().getChamp("nombre").setLibelle("Nombre minimum de places");
    pi.getFormu().getChamp("valeur").setLibelle("Valeur de remise (%)");
    pi.getFormu().getChamp("idCategorieRemisee").setLibelle("Categorie beneficie de la remise");
    Liste[] liste = new Liste[2];
    liste[0] = new Liste("idCategorieReservee", new Categorie(), "nom", "id");
    liste[1] = new Liste("idCategorieRemisee", new Categorie(), "nom", "id");
    pi.getFormu().changerEnChamp(liste);
    pi.getFormu().setOrdre(new String[]{ "idCategorieReservee", "nombre", "valeur", "idCategorieRemisee" });
    pi.preparerDataFormu();
    pi.getFormu().makeHtmlInsertTabIndex();
%>
<div class="content-wrapper">
  <% out.println(CinemaHtml.navigation(lien, "Remises")); %>
  <h1><%= pi.getTitre() %></h1>
  <form action="<%= pi.getLien() %>?but=apresTarif.jsp" method="post" name="CIN_REMISE" id="CIN_REMISE">
    <% out.println(pi.getFormu().getHtmlInsert()); out.println(pi.getHtmlAddOnPopup()); %>
    <input name="acte" type="hidden" value="<%= acte %>">
    <% if (acte.equals("update") && id != null) { %><input name="id" type="hidden" value="<%= CinemaHtml.h(id) %>"><% } %>
    <input name="bute" type="hidden" value="cinema/remise-fiche.jsp">
    <input name="classe" type="hidden" value="cinema.Remise">
    <input name="nomtable" type="hidden" value="CIN_REMISE">
  </form>
</div>
<% } catch (Throwable e) { e.printStackTrace(); %>
<div class="content-wrapper"><section class="content"><div class="alert alert-danger"><%= CinemaHtml.h(CinemaErreur.message(e)) %></div></section></div>
<% } %>
