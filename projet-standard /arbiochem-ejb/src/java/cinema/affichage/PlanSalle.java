package cinema.affichage;

import cinema.CinemaDb;
import cinema.service.CinemaErreur;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plan de salle d'une projection : grille CSS (ligne x colonne) reproduisant la disposition reelle,
 * ecran en haut, couloirs = positions sans place. Source : vue CIN_PROJECTION_PLACE_ETAT.
 * La selection cote navigateur n'est qu'une aide : le serveur recalcule disponibilite, prix et total.
 */
public class PlanSalle {
    private static final String[] COULEURS = {"#43a047", "#1e88e5", "#8e24aa", "#00acc1", "#7cb342", "#3949ab"};

    public static String html(String idProjection, String lien) throws Exception {
        if (CinemaDb.vide(idProjection)) throw new Exception("Projection non precisee");
        List<String[]> pj = CinemaDb.lignes(null,
                "select FILMLIB, SALLELIB, to_char(DEBUT_TS,'DD/MM/YYYY HH24:MI'), to_char(FIN_TS,'HH24:MI'), AVENIR, IDSALLE, NBLIBRES, NBPLACES "
              + "from CIN_PROJECTION_CPL where ID = ?", idProjection);
        if (pj.isEmpty()) throw new Exception("Projection introuvable : " + idProjection);
        String[] p = pj.get(0);
        boolean avenir = "1".equals(p[4]);
        List<String[]> dim = CinemaDb.lignes(null, "select NBLIGNE, NBCOLONNE from CIN_SALLE where ID = ?", p[5]);
        int nl = Integer.parseInt(dim.get(0)[0]);
        int nc = Integer.parseInt(dim.get(0)[1]);
        List<String[]> places = CinemaDb.lignes(null,
                "select IDPLACE, NUMERO, LIGNE, COLONNE, CATEGORIELIB, PRIXCATEGORIE, ETATPLACE, IDRESERVATION "
              + "from CIN_PROJECTION_PLACE_ETAT where IDPROJECTION = ?", idProjection);

        Map<String, String[]> grille = new LinkedHashMap<String, String[]>();
        Map<String, String> couleurs = new LinkedHashMap<String, String>();
        for (String[] pl : places) {
            grille.put(pl[2] + "," + pl[3], pl);
            if (!couleurs.containsKey(pl[4])) couleurs.put(pl[4], COULEURS[couleurs.size() % COULEURS.length]);
        }

        StringBuilder b = new StringBuilder();
        b.append("<style>")
         .append(".cin-plan{text-align:center;overflow-x:auto;padding:10px}")
         .append(".cin-ecran{margin:0 auto 22px;width:70%;min-width:240px;padding:6px;background:linear-gradient(#cfd8dc,#eceff1);color:#455a64;")
         .append("border-radius:50% 50% 0 0 / 100% 100% 0 0;letter-spacing:6px;font-weight:bold}")
         .append(".cin-grille{display:inline-grid;gap:6px;align-items:center;grid-template-columns:34px repeat(").append(nc).append(",44px)}")
         .append(".cin-rang{font-weight:bold;color:#607d8b}")
         .append(".seat{width:44px;height:38px;line-height:38px;text-align:center;border-radius:8px 8px 4px 4px;color:#fff;font-size:12px;user-select:none}")
         .append(".seat.libre{cursor:pointer}.seat.libre.sel{outline:3px solid #ffb300;transform:scale(1.08)}")
         .append(".seat.reserve{background:#fb8c00;cursor:pointer}.seat.paye{background:#b71c1c;cursor:not-allowed}.seat.vide{visibility:hidden}")
         .append(".cin-legende{margin:16px 0}.cin-legende span{display:inline-block;margin-right:14px}")
         .append(".cin-legende i{display:inline-block;width:14px;height:14px;border-radius:3px;margin-right:4px;vertical-align:middle}")
         .append("</style>");

        b.append("<div class=\"cin-plan\">");
        b.append("<h3>").append(CinemaHtml.h(p[0])).append("</h3>");
        b.append("<p>").append(CinemaHtml.h(p[1])).append(" &mdash; ").append(CinemaHtml.h(p[2])).append(" &rarr; ").append(CinemaHtml.h(p[3]))
         .append(" &mdash; <b>").append(CinemaHtml.h(p[6])).append("</b> place(s) libre(s) sur ").append(CinemaHtml.h(p[7])).append("</p>");

        b.append("<div class=\"cin-legende\">");
        for (Map.Entry<String, String> e : couleurs.entrySet())
            b.append("<span><i style=\"background:").append(e.getValue()).append("\"></i>").append(CinemaHtml.h(e.getKey())).append("</span>");
        b.append("<span><i style=\"background:#fb8c00\"></i>R&eacute;serv&eacute;e</span>")
         .append("<span><i style=\"background:#b71c1c\"></i>Pay&eacute;e</span>")
         .append("<span><i style=\"background:#fff;border:3px solid #ffb300\"></i>S&eacute;lectionn&eacute;e</span></div>");

        b.append("<div class=\"cin-ecran\">&Eacute;CRAN</div>");
        b.append("<div><div class=\"cin-grille\">");
        for (int l = 1; l <= nl; l++) {
            b.append("<div class=\"cin-rang\">").append(CinemaHtml.lettre(l)).append("</div>");
            for (int c = 1; c <= nc; c++) {
                String[] pl = grille.get(l + "," + c);
                if (pl == null) { b.append("<div class=\"seat vide\"></div>"); continue; }
                String etat = pl[6];
                String titre = pl[1] + " - " + pl[4] + " - " + pl[5] + " Ar";
                if ("PAYE".equals(etat)) {
                    b.append("<div class=\"seat paye\" title=\"").append(CinemaHtml.h(titre + " - payee")).append("\">").append(CinemaHtml.h(pl[1])).append("</div>");
                } else if ("RESERVE".equals(etat)) {
                    b.append("<div class=\"seat reserve\" data-res=\"").append(CinemaHtml.h(pl[7])).append("\" title=\"")
                     .append(CinemaHtml.h(titre + " - reservee (cliquer pour ouvrir la reservation)")).append("\">").append(CinemaHtml.h(pl[1])).append("</div>");
                } else {
                    b.append("<div class=\"seat libre\" data-id=\"").append(CinemaHtml.h(pl[0])).append("\" data-prix=\"").append(CinemaHtml.h(pl[5]))
                     .append("\" style=\"background:").append(couleurs.get(pl[4])).append("\" title=\"").append(CinemaHtml.h(titre + " - libre")).append("\">")
                     .append(CinemaHtml.h(pl[1])).append("</div>");
                }
            }
        }
        b.append("</div></div>");

        if (!avenir) {
            b.append("<div class=\"alert alert-warning\" style=\"margin-top:18px\">La s&eacute;ance a commenc&eacute; : plus de r&eacute;servation ni de vente.</div>");
        } else {
            b.append("<form method=\"post\" id=\"fPlan\" action=\"").append(CinemaHtml.h(lien)).append("?but=cinema/apresReservationCinema.jsp\" style=\"margin-top:18px;text-align:left;max-width:760px;display:inline-block\">")
             .append("<input type=\"hidden\" name=\"idProjection\" value=\"").append(CinemaHtml.h(idProjection)).append("\">")
             .append("<div id=\"cinPlaces\"></div>")
             .append("<p><b id=\"cinNb\">0</b> place(s) s&eacute;lectionn&eacute;e(s) &mdash; total indicatif <b id=\"cinTotal\">0</b> Ar ")
             .append("<small>(le prix est recalcul&eacute; par le serveur)</small></p>")
             .append("<div class=\"row\"><div class=\"col-md-4\"><label>Client inscrit (CLIENT.ID)</label><input class=\"form-control\" name=\"idClient\"></div>")
             .append("<div class=\"col-md-4\"><label>ou Nom</label><input class=\"form-control\" name=\"nom\"></div>")
             .append("<div class=\"col-md-4\"><label>T&eacute;l&eacute;phone</label><input class=\"form-control\" name=\"telephone\"></div></div>")
             .append("<div class=\"row\" style=\"margin-top:8px\"><div class=\"col-md-4\"><label>Dur&eacute;e de la r&eacute;servation (min)</label><input class=\"form-control\" name=\"duree\" value=\"60\"></div>")
             .append("<div class=\"col-md-4\"><label>Mode de paiement</label><select class=\"form-control\" name=\"idModePaiement\">").append(CinemaHtml.optionsModes()).append("</select></div>")
             .append("<div class=\"col-md-4\"><label>Caisse</label><select class=\"form-control\" name=\"idCaisse\">").append(CinemaHtml.optionsCaisses()).append("</select></div></div>")
             .append("<p style=\"margin-top:14px\">")
             .append("<button type=\"submit\" class=\"btn btn-primary\" onclick=\"return cinEnvoyer('apresReservationCinema.jsp')\">R&eacute;server</button> ")
             .append("<button type=\"submit\" class=\"btn btn-success\" onclick=\"return cinEnvoyer('apresVenteGuichetCinema.jsp')\">Vendre au guichet (paiement imm&eacute;diat)</button></p>")
             .append("<small>Vente au guichet : le client inscrit est facultatif (client de passage par d&eacute;faut).</small>")
             .append("</form>");
        }
        b.append("</div>");

        b.append("<script>(function(){var LIEN='").append(CinemaErreur.pourJs(lien)).append("';var sel={};")
         .append("var seats=document.querySelectorAll('.seat.libre');")
         .append("for(var i=0;i<seats.length;i++){(function(s){s.addEventListener('click',function(){")
         .append("if(document.getElementById('fPlan')==null)return;var id=s.getAttribute('data-id');")
         .append("if(sel[id]!==undefined){delete sel[id];s.classList.remove('sel');}else{sel[id]=parseFloat(s.getAttribute('data-prix'))||0;s.classList.add('sel');}")
         .append("var n=0,t=0;for(var k in sel){n++;t+=sel[k];}")
         .append("document.getElementById('cinNb').textContent=n;document.getElementById('cinTotal').textContent=t.toLocaleString('fr-FR');});})(seats[i]);}")
         .append("var res=document.querySelectorAll('.seat.reserve');")
         .append("for(var j=0;j<res.length;j++){(function(s){s.addEventListener('click',function(){")
         .append("location.href=LIEN+'?but=cinema/reservation-fiche.jsp&id='+encodeURIComponent(s.getAttribute('data-res'));});})(res[j]);}")
         .append("window.cinEnvoyer=function(page){var f=document.getElementById('fPlan');var ids=Object.keys(sel);")
         .append("if(ids.length==0){alert('Choisir au moins une place');return false;}")
         .append("var box=document.getElementById('cinPlaces');box.innerHTML='';")
         .append("ids.forEach(function(i){var x=document.createElement('input');x.type='hidden';x.name='places';x.value=i;box.appendChild(x);});")
         .append("if(page.indexOf('Reservation')>=0&&!f.idClient.value&&(!f.nom.value||!f.telephone.value)){alert('Client inscrit, ou nom et telephone');return false;}")
         .append("f.action=LIEN+'?but=cinema/'+page;return true;};})();</script>");
        return b.toString();
    }
}
