<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageConsulte, user.UserEJB, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");
    RemiseCpl o = new RemiseCpl();
    o.setNomTable("CIN_REMISE_CPL");
    PageConsulte pc = new PageConsulte(o, request, u);
    pc.setTitre("Fiche d'une remise");
    RemiseCpl base = (RemiseCpl) pc.getBase();
    if (base == null || base.getTuppleID() == null) throw new Exception("Remise introuvable");
    String id = base.getTuppleID();
    pc.getChampByName("categorieReserveeLib").setLibelle("Categorie achetee");
    pc.getChampByName("nombre").setLibelle("Nombre minimum");
    pc.getChampByName("valeur").setLibelle("Remise (%)");
    pc.getChampByName("categorieRemiseeLib").setLibelle("Categorie remise");
    pc.setOrdre(new String[]{ "id", "categorieReserveeLib", "nombre", "valeur", "categorieRemiseeLib" });
%>
<div class="content-wrapper">
  <% out.println(CinemaHtml.navigation(lien, "Remises")); %>
  <h1 class="box-title"><a href="<%= lien %>?but=cinema/remise-liste.jsp"><i class="fa fa-angle-left"></i></a> <%= pc.getTitre() %></h1>
  <div class="row m-0"><div class="col-md-3"></div><div class="col-md-6"><div class="box-fiche"><div class="box"><div class="box-body">
    <% out.println(pc.getHtml()); %>
    <div class="box-footer">
      <a class="btn btn-secondary pull-right" href="<%= lien %>?but=cinema/remise-saisie.jsp&acte=update&id=<%= CinemaHtml.h(id) %>">Modifier</a>
      <form method="post" action="<%= lien %>?but=apresTarif.jsp" style="display:inline" onsubmit="return confirm('Supprimer cette remise ?');">
        <input type="hidden" name="acte" value="delete">
        <input type="hidden" name="id" value="<%= CinemaHtml.h(id) %>">
        <input type="hidden" name="classe" value="cinema.Remise">
        <input type="hidden" name="nomtable" value="CIN_REMISE">
        <input type="hidden" name="bute" value="cinema/remise-liste.jsp">
        <button class="btn btn-danger" type="submit">Supprimer</button>
      </form>
    </div>
  </div></div></div></div>
</div>
<% } catch (Throwable e) { e.printStackTrace(); %>
<div class="content-wrapper"><section class="content"><div class="alert alert-danger"><%= CinemaHtml.h(CinemaErreur.message(e)) %></div></section></div>
<% } %>
