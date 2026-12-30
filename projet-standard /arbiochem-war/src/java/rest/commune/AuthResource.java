package rest.commune;

import commune.ConstanteCommune;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.http.HttpSession;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.servlet.http.HttpServletRequest;
import utilitaire.UtilDB;
import utilitaire.Utilitaire;
import commune.CommuneUtil;

@Path("/commune/auth")
@CommuneApi
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource extends BaseResource {
 @javax.ws.rs.OPTIONS @Path("/login") public Response preflightLogin(){return preflight();}
 @javax.ws.rs.OPTIONS @Path("/logout") public Response preflightLogout(){return preflight();}
 @POST @Path("/login") @Consumes(MediaType.APPLICATION_JSON)
 public Response login(Map<String,Object> body){
   String login=body==null?null:text(body.get("login"));String password=body==null?null:text(body.get("password"));
   if(CommuneUtil.vide(login)||CommuneUtil.vide(password)||"%".equals(password))return Rest.error(400,"Identifiant et mot de passe obligatoires.");
   Connection c=null;try{c=new UtilDB().GetConn();Map<String,Object> u=CommuneUtil.premier("SELECT REFUSER,LOGINUSER,PWDUSER,NOMUSER,IDROLE FROM UTILISATEUR WHERE UPPER(LOGINUSER)=UPPER(?)",c,login.trim());if(u==null)return Rest.error(401,"Identifiant ou mot de passe incorrect.");
     Map<String,Object> pc=CommuneUtil.premier("SELECT NIVEAU,CROISSANTE FROM PARAMCRYPT WHERE IDUTILISATEUR=?",c,CommuneUtil.obj(u,"REFUSER"));if(pc==null)return Rest.error(401,"Identifiant ou mot de passe incorrect.");
     String encrypted=Utilitaire.cryptWord(password,Integer.parseInt(String.valueOf(CommuneUtil.obj(pc,"NIVEAU"))),"1".equals(String.valueOf(CommuneUtil.obj(pc,"CROISSANTE")))||Boolean.TRUE.equals(CommuneUtil.obj(pc,"CROISSANTE")));
     if(!String.valueOf(CommuneUtil.obj(u,"PWDUSER")).equals(encrypted))return Rest.error(401,"Identifiant ou mot de passe incorrect.");
     String role=String.valueOf(CommuneUtil.obj(u,"IDROLE")).toLowerCase();if(!ConstanteCommune.ROLES.contains(role))return Rest.error(403,"Rôle non autorisé pour le module Commune.");
     HttpSession s=request.getSession(true);CommuneSession session=new CommuneSession(String.valueOf(CommuneUtil.obj(u,"LOGINUSER")),((Number)CommuneUtil.obj(u,"REFUSER")).intValue(),String.valueOf(CommuneUtil.obj(u,"NOMUSER")),role);s.setAttribute("commune.session",session);s.setAttribute("login",session.login);s.setAttribute("ref",session.ref);s.setAttribute("nom",session.nom);s.setAttribute("role",session.role);
     Map<String,Object> data=new LinkedHashMap<String,Object>();data.put("login",session.login);data.put("nom",session.nom);data.put("role",session.role);data.put("message","Connexion réussie.");return Rest.ok(data);
   }catch(Exception e){return Rest.unexpected(e);}finally{if(c!=null)try{c.close();}catch(Exception ignored){}}
 }
 @POST @Path("/logout") public Response logout(){if(request!=null){HttpSession s=request.getSession(false);if(s!=null)s.invalidate();}Map<String,Object> data=new LinkedHashMap<String,Object>();data.put("message","Déconnexion réussie.");return Rest.ok(data);}
 @GET @Path("/session") public Response session(){HttpSession s=request==null?null:request.getSession(false);CommuneSession cs=CommuneSession.from(s);if(cs==null)return Rest.error(401,"Session absente.");Map<String,Object>d=new LinkedHashMap<String,Object>();d.put("login",cs.login);d.put("nom",cs.nom);d.put("role",cs.role);return Rest.ok(d);}
 private static String text(Object o){return o==null?null:String.valueOf(o);}
}
