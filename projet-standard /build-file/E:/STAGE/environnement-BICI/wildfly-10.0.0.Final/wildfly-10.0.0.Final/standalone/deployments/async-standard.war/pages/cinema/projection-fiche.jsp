<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageConsulte, user.UserEJB, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");
    String msg = request.getParameter("msg");

    ProjectionCpl o = new ProjectionCpl();
    o.setNomTable("CIN_PROJECTION_CPL");
    PageConsulte pc = new PageConsulte(o, request, u);
    pc.setTitre("Fiche d'une projection");
    ProjectionCpl base = (ProjectionCpl) pc.getBase();
    if (base == null || base.getTuppleID() == null) throw new Exception("Introuvable : id=" + request.getParameter("id"));
    String id = base.getTuppleID();
    pc.getChampByName("id").setLibelle("Id");
    pc.getChampByName("filmLib").setLibelle("Film");
    pc.getChampByName("salleLib").setLibelle("Salle");
    pc.getChampByName("daty").setLibelle("Date de d&eacute;but");
    pc.getChampByName("heureDebut").setLibelle("Heure de d&eacute;but");
    pc.getChampByName("datyFin").setLibelle("Date de fin");
    pc.getChampByName("heureFin").setLibelle("Heure de fin");
    pc.getChampByName("nbPlaces").setLibelle("Places");
    pc.getChampByName("nbLibres").setLibelle("Places libres");
    pc.getChampByName("idFilm").setVisible(false);
    pc.getChampByName("idSalle").setVisible(false);
    pc.getChampByName("dureeFilm").setVisible(false);
    pc.getChampByName("nbPlacesSalle").setVisible(false);
    pc.getChampByName("nbIndisponibles").setVisible(false);
    pc.getChampByName("avenir").setVisible(false);
    pc.setOrdre(new String[]{ "id", "filmLib", "salleLib", "daty", "heureDebut", "datyFin", "heureFin", "nbPlaces", "nbLibres" });

%>
<div class="content-wrapper">
  <h1 class="box-title"><a href="<%= lien %>?but=cinema/projection-liste.jsp"><i class="fa fa-angle-left"></i></a> <%= pc.getTitre() %></h1>
  <% if (msg != null) { %><div class="alert alert-info"><%= CinemaHtml.h(msg) %></div><% } %>
  <div class="row m-0">
    <div class="col-md-3"></div>
    <div class="col-md-6">
      <div class="box-fiche"><div class="box"><div class="box-body">
        <% out.println(pc.getHtml()); %>
        <br>
        <div class="box-footer">
          <a class="btn btn-primary pull-right" style="margin-right:10px" href="<%= lien %>?but=cinema/plan-salle.jsp&id=<%= CinemaHtml.h(id) %>">Plan de salle</a>
          <a class="btn btn-secondary pull-right" style="margin-right:10px" href="<%= lien %>?but=cinema/projection-saisie.jsp&acte=update&id=<%= CinemaHtml.h(id) %>">Modifier</a>
          <form method="post" action="<%= lien %>?but=apresTarif.jsp" style="display:inline" onsubmit="return confirm('Supprimer d&eacute;finitivement ?');">
            <input type="hidden" name="acte" value="delete"><input type="hidden" name="id" value="<%= CinemaHtml.h(id) %>">
            <input type="hidden" name="classe" value="cinema.Projection"><input type="hidden" name="nomtable" value="CIN_PROJECTION">
            <input type="hidden" name="bute" value="cinema/projection-liste.jsp">
            <button class="btn btn-danger pull-left" type="submit">Supprimer</button>
          </form>
        </div>
        <br>
      </div></div></div>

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
