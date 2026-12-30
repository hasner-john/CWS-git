package rest.commune;
import javax.ws.rs.core.Response;
import java.util.logging.Level;
import java.util.logging.Logger;
public final class Rest {
 private static final Logger LOG=Logger.getLogger("rest.commune");
 private Rest(){}
 public static Response ok(Object data){return Response.ok(Dto.ok(data)).build();}
 public static Response created(String message,Object data){return Response.status(201).entity(Dto.ok(message,data)).build();}
 public static Response error(int status,String message){return Response.status(status).entity(Dto.error(message)).build();}
 public static Response unexpected(){return error(500,"Erreur serveur. Consultez server.log.");}
 public static Response unexpected(Throwable cause){LOG.log(Level.SEVERE,"Erreur REST Commune",cause);return unexpected();}
}
