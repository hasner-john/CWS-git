package api;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** RESTEasy is supplied by the WildFly 10 runtime. */
@ApplicationPath("/api/v1")
public class ApiApplication extends Application {
    @Override
    public Set<Class<?>> getClasses() {
        Set<Class<?>> resources = new HashSet<Class<?>>();
        resources.add(UiResource.class);
        resources.add(rest.commune.CommuneResource.class);
        resources.add(rest.commune.AuthResource.class);
        resources.add(rest.commune.LectureResource.class);
        resources.add(rest.commune.ActeResource.class);
        resources.add(rest.commune.ReceiptResource.class);
        resources.add(rest.commune.CorsResource.class);
        resources.add(rest.commune.SecurityFilter.class);
        return resources;
    }
}
