<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageConsulte, user.UserEJB, java.util.*, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");
    String msg = request.getParameter("msg");

    ReservationCpl o = new ReservationCpl();
    o.setNomTable("CIN_RESERVATION_CPL");
    PageConsulte pc = new PageConsulte(o, request, u);
    pc.setTitre("Fiche d'une r&eacute;servation");
    ReservationCpl r = (ReservationCpl) pc.getBase();
    if (r == null || r.getTuppleID() == null) throw new Exception("R&eacute;servation introuvable : id=" + request.getParameter("id"));
    String id = r.getTuppleID();
    int etat = r.getEtat();
    boolean echue = r.getEchue() == 1;

    pc.getChampByName("id").setLibelle("Id");
    pc.getChampByName("filmLib").setLibelle("Film");
    pc.getChampByName("salleLib").setLibelle("Salle");
    pc.getChampByName("clientLib").setLibelle("Client");
    pc.getChampByName("telephoneLib").setLibelle("T&eacute;l&eacute;phone");
    pc.getChampByName("nbBillets").setLibelle("Billets");
    pc.getChampByName("total").setLibelle("Total (Ar)");
    pc.getChampByName("datyReservation").setLibelle("Date de r&eacute;servation");
    pc.getChampByName("heureReservation").setLibelle("Heure de r&eacute;servation");
    pc.getChampByName("datyExpiration").setLibelle("Date limite");
    pc.getChampByName("heureExpiration").setLibelle("Heure limite");
    pc.getChampByName("etatLib").setLibelle("&Eacute;tat");
    String[] masques = { "idProjection", "idClient", "nom", "telephone", "echue", "etat" };
    for (String m : masques) pc.getChampByName(m).setVisible(false);
    pc.setOrdre(new String[]{ "id", "filmLib", "salleLib", "clientLib", "telephoneLib", "nbBillets", "total",
        "datyReservation", "heureReservation", "datyExpiration", "heureExpiration", "etatLib" });

    List<String[]> billets = CinemaDb.lignes(null, "select NUMERO, PRIX, ETATLIB from CIN_BILLET_CPL where IDRESERVATION = ? order by LIGNE, COLONNE", id);
    List<String[]> paiements = CinemaDb.lignes(null, "select distinct pb.IDPAIEMENT from CIN_PAIEMENT_BILLET pb join CIN_BILLET b on b.ID = pb.IDBILLET where b.IDRESERVATION = ?", id);
    List<String[]> factures = CinemaDb.lignes(null, "select ID, ETAT from VENTE where IDORIGINE = ?", id);
%>
<div class="content-wrapper">
  <h1 class="box-title"><a href="<%= lien %>?but=cinema/reservation-liste.jsp"><i class="fa fa-angle-left"></i></a> <%= pc.getTitre() %></h1>
  <% if (msg != null) { %><div class="alert alert-info"><%= CinemaHtml.h(msg) %></div><% } %>
  <div class="row m-0"><div class="col-md-3"></div><div class="col-md-6">
    <div class="box-fiche"><div class="box"><div class="box-body">
      <% out.println(pc.getHtml()); %>
      <h4>Billets</h4>
      <table class="table table-condensed">
        <tr><th>Place</th><th>Prix (Ar)</th><th>&Eacute;tat</th></tr>
        <% for (String[] b : billets) { %><tr><td><%= CinemaHtml.h(b[0]) %></td><td><%= CinemaHtml.h(b[1]) %></td><td><%= CinemaHtml.h(b[2]) %></td></tr><% } %>
        <% if (billets.isEmpty()) { %><tr><td colspan="3"><i>aucun billet</i></td></tr><% } %>
      </table>
      <% for (String[] p : paiements) { %>
        <p>Paiement : <a href="<%= lien %>?but=cinema/paiement-fiche.jsp&id=<%= CinemaHtml.h(p[0]) %>"><%= CinemaHtml.h(p[0]) %></a></p>
      <% } %>
      <% for (String[] f : factures) { %>
        <p>Facture client : <a href="<%= lien %>?but=vente/vente-arbiochem-fiche.jsp&id=<%= CinemaHtml.h(f[0]) %>"><b><%= CinemaHtml.h(f[0]) %></b></a> (&eacute;tat <%= CinemaHtml.h(f[1]) %>)</p>
      <% } %>
      <div class="box-footer">
      <% if (etat == 1 && !echue) { %>
        <form method="post" action="<%= lien %>?but=cinema/apresPaiementCinema.jsp" class="form-inline" style="margin-bottom:10px">
          <input type="hidden" name="idReservation" value="<%= CinemaHtml.h(id) %>">
          <select class="form-control" name="idModePaiement"><%= CinemaHtml.optionsModes() %></select>
          <select class="form-control" name="idCaisse"><%= CinemaHtml.optionsCaisses() %></select>
          <button class="btn btn-success" type="submit">Payer</button>
        </form>
        <form method="post" action="<%= lien %>?but=cinema/apresAnnulerReservationCinema.jsp" onsubmit="return confirm('Annuler cette r&eacute;servation ? Les places seront lib&eacute;r&eacute;es.');">
          <input type="hidden" name="id" value="<%= CinemaHtml.h(id) %>">
          <button class="btn btn-danger" type="submit">Annuler la r&eacute;servation</button>
        </form>
      <% } else if (etat == 1 && echue) { %>
        <div class="alert alert-warning">D&eacute;lai d&eacute;pass&eacute; : cette r&eacute;servation sera lib&eacute;r&eacute;e (statut annul&eacute;e).</div>
        <form method="post" action="<%= lien %>?but=cinema/apresExpirerCinema.jsp"><button class="btn btn-warning" type="submit">Lib&eacute;rer maintenant</button></form>
      <% } else if (etat == 11) { %>
        <p><i>R&eacute;servation pay&eacute;e : elle ne s'annule que par l'annulation de son paiement.</i></p>
      <% } %>
      </div>
    </div></div></div>
  </div></div>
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
