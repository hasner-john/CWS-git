package rest.commune;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.OPTIONS;
import javax.ws.rs.Path;
import commune.AccesRefuseException;
public abstract class BaseResource {
 @Context protected HttpServletRequest request;
 @OPTIONS @Path("{path: .*}") public Response preflight(){String origin=request==null?null:request.getHeader("Origin");if(!"http://localhost:4200".equals(origin)&&!"http://127.0.0.1:4200".equals(origin))origin="http://localhost:4200";return Response.noContent().header("Access-Control-Allow-Origin",origin).header("Access-Control-Allow-Credentials","true").header("Access-Control-Allow-Methods","GET, POST, PUT, DELETE, OPTIONS").header("Access-Control-Allow-Headers","Content-Type, Accept, Authorization").header("Access-Control-Max-Age","600").header("Vary","Origin").build();}
 protected CommuneSession communeSession(){HttpSession s=request==null?null:request.getSession(false);return CommuneSession.from(s);}
 protected Response refuser(){return Response.status(Response.Status.UNAUTHORIZED).entity(Dto.error("Session Commune absente ou expirée.")).build();}
 protected Response interdire(){return Response.status(Response.Status.FORBIDDEN).entity(Dto.error("Accès refusé pour ce rôle.")).build();}
 protected boolean aRole(String...roles){CommuneSession s=communeSession();if(s==null)return false;for(String r:roles)if(r.equals(s.role))return true;return false;}
 protected int refuserId(){CommuneSession s=communeSession();return s==null?0:s.ref;}
 protected String role(){CommuneSession s=communeSession();return s==null?null:s.role;}
}
