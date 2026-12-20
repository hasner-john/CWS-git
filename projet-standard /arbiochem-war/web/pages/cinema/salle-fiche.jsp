<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageConsulte, user.UserEJB, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");
    String msg = request.getParameter("msg");

    SalleCpl o = new SalleCpl();
    o.setNomTable("CIN_SALLE_CPL");
    PageConsulte pc = new PageConsulte(o, request, u);
    pc.setTitre("Fiche d'une salle");
    SalleCpl base = (SalleCpl) pc.getBase();
    if (base == null || base.getTuppleID() == null) throw new Exception("Introuvable : id=" + request.getParameter("id"));
    String id = base.getTuppleID();
    pc.getChampByName("id").setLibelle("Id");
    pc.getChampByName("nom").setLibelle("Nom");
    pc.getChampByName("nbLigne").setLibelle("Lignes");
    pc.getChampByName("nbColonne").setLibelle("Colonnes");
    pc.getChampByName("nbPlaces").setLibelle("Places pr&eacute;vues");
    pc.getChampByName("nbPlacesCreees").setLibelle("Places cr&eacute;&eacute;es");

    pc.setOrdre(new String[]{ "id", "nom", "nbLigne", "nbColonne", "nbPlaces", "nbPlacesCreees" });
    String optCat = CinemaHtml.optionsCategories();
    String optLignes = CinemaHtml.optionsLignes(id);
%>
<div class="content-wrapper">
  <h1 class="box-title"><a href="<%= lien %>?but=cinema/salle-liste.jsp"><i class="fa fa-angle-left"></i></a> <%= pc.getTitre() %></h1>
  <% if (msg != null) { %><div class="alert alert-info"><%= CinemaHtml.h(msg) %></div><% } %>
  <div class="row m-0">
    <div class="col-md-3"></div>
    <div class="col-md-6">
      <div class="box-fiche"><div class="box"><div class="box-body">
        <% out.println(pc.getHtml()); %>
        <br>
        <div class="box-footer">

          <a class="btn btn-secondary pull-right" style="margin-right:10px" href="<%= lien %>?but=cinema/salle-saisie.jsp&acte=update&id=<%= CinemaHtml.h(id) %>">Modifier</a>
          <form method="post" action="<%= lien %>?but=apresTarif.jsp" style="display:inline" onsubmit="return confirm('Supprimer d&eacute;finitivement ?');">
            <input type="hidden" name="acte" value="delete"><input type="hidden" name="id" value="<%= CinemaHtml.h(id) %>">
            <input type="hidden" name="classe" value="cinema.Salle"><input type="hidden" name="nomtable" value="CIN_SALLE">
            <input type="hidden" name="bute" value="cinema/salle-liste.jsp">
            <button class="btn btn-danger pull-left" type="submit">Supprimer</button>
          </form>
        </div>
        <br>
      </div></div></div>
      <div class="box" style="margin-top:20px"><div class="box-body">
        <h4>Places de la salle</h4>
        <p><a href="<%= lien %>?but=cinema/place-liste.jsp&idSalle=<%= CinemaHtml.h(id) %>">Voir la liste des places</a></p>
        <form method="post" action="<%= lien %>?but=cinema/apresGenererPlaces.jsp" class="form-inline">
          <input type="hidden" name="idSalle" value="<%= CinemaHtml.h(id) %>">
          <label>G&eacute;n&eacute;rer les places manquantes (cat&eacute;gorie par d&eacute;faut)</label>
          <select class="form-control" name="idCategorie"><%= optCat %></select>
          <button class="btn btn-primary" type="submit">G&eacute;n&eacute;rer</button>
        </form>
        <hr>
        <form method="post" action="<%= lien %>?but=cinema/apresCategorieRangeeCinema.jsp" class="form-inline">
          <input type="hidden" name="idSalle" value="<%= CinemaHtml.h(id) %>">
          <label>Changer la cat&eacute;gorie d'une rang&eacute;e</label>
          <select class="form-control" name="ligne"><%= optLignes %></select>
          <select class="form-control" name="idCategorie"><%= optCat %></select>
          <button class="btn btn-warning" type="submit">Appliquer</button>
        </form>
      </div></div>
    </div>
  </div>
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
