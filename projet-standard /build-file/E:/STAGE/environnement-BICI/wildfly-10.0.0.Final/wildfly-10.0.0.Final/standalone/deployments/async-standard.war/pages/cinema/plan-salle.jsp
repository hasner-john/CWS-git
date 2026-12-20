<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="user.UserEJB, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");
    String id = request.getParameter("id");
%>
<div class="content-wrapper">
  <h1 class="box-title"><a href="<%= lien %>?but=cinema/accueil-cinema.jsp"><i class="fa fa-angle-left"></i></a> Plan de salle
    <small><a href="<%= lien %>?but=cinema/projection-fiche.jsp&id=<%= CinemaHtml.h(id) %>">fiche de la projection</a></small></h1>
  <% out.println(PlanSalle.html(id, lien)); %>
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
