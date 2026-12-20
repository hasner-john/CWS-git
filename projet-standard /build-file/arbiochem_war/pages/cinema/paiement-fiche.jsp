<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ page import="affichage.PageConsulte, user.UserEJB, java.util.*, cinema.*, cinema.affichage.*, cinema.service.*" %>
<% try {
    UserEJB u = (UserEJB) session.getValue("u");
    CinemaService.verifierAdmin(u);
    String lien = (String) session.getValue("lien");
    String msg = request.getParameter("msg");

    PaiementCpl o = new PaiementCpl();
    o.setNomTable("CIN_PAIEMENT_CPL");
    PageConsulte pc = new PageConsulte(o, request, u);
    pc.setTitre("Fiche d'un paiement");
    PaiementCpl p = (PaiementCpl) pc.getBase();
    if (p == null || p.getTuppleID() == null) throw new Exception("Paiement introuvable : id=" + request.getParameter("id"));
    String id = p.getTuppleID();
    int etat = p.getEtat();

    pc.getChampByName("id").setLibelle("Id");
    pc.getChampByName("daty").setLibelle("Date");
    pc.getChampByName("heure").setLibelle("Heure");
    pc.getChampByName("clientLib").setLibelle("Client");
    pc.getChampByName("modePaiementLib").setLibelle("Mode de paiement");
    pc.getChampByName("montant").setLibelle("Montant (Ar)");
    pc.getChampByName("nbBillets").setLibelle("Billets");
    pc.getChampByName("detail").setLibelle("D&eacute;tail");
    pc.getChampByName("idMvtEntree").setLibelle("Mouvement de caisse (entr&eacute;e)");
    pc.getChampByName("idMvtSortie").setLibelle("Mouvement de caisse (sortie)");
    pc.getChampByName("etatLib").setLibelle("&Eacute;tat");
    String[] masques = { "idModePaiement", "idCaisse", "idTiers", "idCaissier", "etat", "idVente", "idAvoir" };
    for (String m : masques) pc.getChampByName(m).setVisible(false);
    pc.setOrdre(new String[]{ "id", "daty", "heure", "clientLib", "modePaiementLib", "montant", "nbBillets", "detail",
        "idMvtEntree", "idMvtSortie", "etatLib" });

    List<String[]> reservations = CinemaDb.lignes(null, "select distinct b.IDRESERVATION from CIN_PAIEMENT_BILLET pb join CIN_BILLET b on b.ID = pb.IDBILLET where pb.IDPAIEMENT = ? and b.IDRESERVATION is not null", id);
%>
<div class="content-wrapper">
  <h1 class="box-title"><a href="<%= lien %>?but=cinema/paiement-liste.jsp"><i class="fa fa-angle-left"></i></a> <%= pc.getTitre() %></h1>
  <% if (msg != null) { %><div class="alert alert-info"><%= CinemaHtml.h(msg) %></div><% } %>
  <div class="row m-0"><div class="col-md-3"></div><div class="col-md-6">
    <div class="box-fiche"><div class="box"><div class="box-body">
      <% out.println(pc.getHtml()); %>
      <% for (String[] r : reservations) { %>
        <p>R&eacute;servation : <a href="<%= lien %>?but=cinema/reservation-fiche.jsp&id=<%= CinemaHtml.h(r[0]) %>"><%= CinemaHtml.h(r[0]) %></a></p>
      <% } %>
      <% if (p.getIdVente() != null) { %>
        <p>Facture client : <a href="<%= lien %>?but=vente/vente-arbiochem-fiche.jsp&id=<%= CinemaHtml.h(p.getIdVente()) %>"><b><%= CinemaHtml.h(p.getIdVente()) %></b></a></p>
      <% } %>
      <% if (p.getIdAvoir() != null) { %><p>Avoir de remboursement : <b><%= CinemaHtml.h(p.getIdAvoir()) %></b></p><% } %>
      <div class="box-footer">
      <% if (etat == 11) { %>
        <form method="post" action="<%= lien %>?but=cinema/apresAnnulerPaiementCinema.jsp"
              onsubmit="return confirm('Annuler ce paiement ? Une sortie de caisse sera cr&eacute;&eacute;e et les billets seront supprim&eacute;s.');">
          <input type="hidden" name="id" value="<%= CinemaHtml.h(id) %>">
          <button class="btn btn-danger" type="submit">Annuler le paiement</button>
        </form>
      <% } else if (etat == 0) { %>
        <p><i>Paiement annul&eacute; : un avoir a &eacute;t&eacute; &eacute;mis, une sortie de caisse enregistr&eacute;e et les billets ont &eacute;t&eacute; supprim&eacute;s.</i></p>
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
