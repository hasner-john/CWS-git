package rest.commune;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.Provider;
import java.io.IOException;

@Provider
@CommuneApi
public class SecurityFilter implements ContainerRequestFilter,ContainerResponseFilter {
 @Context private HttpServletRequest request;
 public void filter(ContainerRequestContext context)throws IOException {
   String path=context.getUriInfo().getPath();
   if("OPTIONS".equalsIgnoreCase(context.getMethod())){context.abortWith(Response.noContent().header("Access-Control-Allow-Origin",origin()).header("Access-Control-Allow-Credentials","true").header("Access-Control-Allow-Methods","GET, POST, PUT, DELETE, OPTIONS").header("Access-Control-Allow-Headers","Content-Type, Accept, Authorization").header("Access-Control-Max-Age","600").header("Vary","Origin").build());return;}
   if(path.endsWith("/auth/login")||path.endsWith("/auth/logout"))return;
   HttpSession s=request==null?null:request.getSession(false);if(CommuneSession.from(s)==null)context.abortWith(Response.status(401).entity(Dto.error("Session Commune absente ou expirée.")).build());
 }
 public void filter(ContainerRequestContext req,ContainerResponseContext res)throws IOException {res.getHeaders().putSingle("Access-Control-Allow-Origin",origin());res.getHeaders().putSingle("Access-Control-Allow-Credentials","true");res.getHeaders().putSingle("Vary","Origin");res.getHeaders().putSingle("Access-Control-Allow-Headers","Content-Type, Accept, Authorization");}
 private String origin(){String o=request==null?null:request.getHeader("Origin");if("http://localhost:4200".equals(o)||"http://127.0.0.1:4200".equals(o))return o;return "http://localhost:4200";}
}
