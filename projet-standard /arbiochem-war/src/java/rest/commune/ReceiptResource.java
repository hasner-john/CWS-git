package rest.commune;
import commune.CommuneUtil;
import java.util.Map;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
@Path("/commune/recus")
@CommuneApi
public class ReceiptResource extends BaseResource {
 @GET @Path("/{id}/apercu") @Produces(MediaType.TEXT_HTML)
 public Response apercu(@PathParam("id") String id){try{if("cheffkt".equals(role())&&CommuneUtil.premier("SELECT ID FROM CM_ENCAISSEMENT WHERE ID=? AND IDFOKOTANY IN (SELECT IDFOKOTANY FROM CM_USER_FOKOTANY WHERE REFUSER=?)",null,id,refuserId())==null)return Response.status(403).entity("Acces refuse").type(MediaType.TEXT_PLAIN).build();Map<String,Object> r=CommuneUtil.premier("SELECT E.*,A.NUMEROACTE,T.VAL TYPEACTE,P.NOM,P.PRENOMS FROM CM_ENCAISSEMENT E JOIN V_CM_ACTE A ON A.ID=E.IDACTE JOIN CM_TYPE_ACTE T ON T.ID=E.IDTYPEACTE LEFT JOIN CM_PERSONNE P ON P.ID=A.IDPERSONNE WHERE E.ID=?",null,id);if(r==null)return Response.status(404).entity("Recu introuvable").type(MediaType.TEXT_PLAIN).build();String html="<!doctype html><html><meta charset=\"utf-8\"><title>Recu "+CommuneUtil.h(r.get("NUMERORECU"))+"</title><style>body{font:16px Arial;max-width:700px;margin:40px auto}</style><h1>Republique de Madagascar</h1><h2>Recu "+CommuneUtil.h(r.get("NUMERORECU"))+"</h2><p>Date : "+CommuneUtil.h(r.get("DATYPAIEMENT"))+"</p><p>Payeur : "+CommuneUtil.h(String.valueOf(r.get("NOM"))+" "+String.valueOf(r.get("PRENOMS")))+"</p><p>Objet : "+CommuneUtil.h(r.get("TYPEACTE"))+" "+CommuneUtil.h(r.get("NUMEROACTE"))+"</p><p>Montant : "+CommuneUtil.h(r.get("MONTANT"))+"</p><p>Mode : "+CommuneUtil.h(r.get("MODEPAIEMENT"))+"</p><button onclick=\"print()\">Imprimer</button></html>";return Response.ok(html,MediaType.TEXT_HTML).build();}catch(Exception e){return Rest.unexpected(e);}}
}
