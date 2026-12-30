package rest.commune;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.OPTIONS;
import javax.ws.rs.Path;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
@Path("/commune")
public class CorsResource {
 @Context private HttpServletRequest request;
 @OPTIONS @Path("{path: .*}")
 public Response preflight(){String origin=request==null?null:request.getHeader("Origin");if(!"http://localhost:4200".equals(origin)&&!"http://127.0.0.1:4200".equals(origin))origin="http://localhost:4200";return Response.noContent().header("Access-Control-Allow-Origin",origin).header("Access-Control-Allow-Credentials","true").header("Access-Control-Allow-Methods","GET, POST, PUT, DELETE, OPTIONS").header("Access-Control-Allow-Headers","Content-Type, Accept, Authorization").header("Access-Control-Max-Age","600").header("Vary","Origin").build();}
}
