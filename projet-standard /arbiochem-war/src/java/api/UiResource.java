package api;

import faturefournisseur.DmdAchatLib;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.sql.Connection;
import java.lang.reflect.Method;
import java.sql.Date;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.ws.rs.GET;
import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import user.UserEJB;
import utilitaire.UtilDB;
import bean.ClassMAPTable;
import bean.ResultatEtSomme;
import faturefournisseur.DmdAchat;
import faturefournisseur.DmdAchatFille;
import vente.InsertionVente;
import vente.Vente;
import vente.VenteDetails;
import vente.VenteLib;

@Path("/ui")
@Produces(MediaType.APPLICATION_JSON)
public class UiResource {
    @Context private HttpServletRequest request;

    @GET
    @Path("/screens")
    public Response screens() {
        if (!authenticated()) return unauthorized();
        return Response.ok(UiScreenCatalog.all()).build();
    }

    @GET
    @Path("/screens/{module}")
    public Response metadata(@PathParam("module") String module) {
        if (!authenticated()) return unauthorized();
        Map<String, Object> definition = UiScreenCatalog.get(module);
        return definition == null ? notFound() : Response.ok(definition).build();
    }

    @GET
    @Path("/screens/{module}/records")
    public Response records(@PathParam("module") String module,
            @QueryParam("page") Integer page, @QueryParam("size") Integer size,
            @QueryParam("id") String id, @QueryParam("q") String query,
            @QueryParam("dateFrom") String dateFrom, @QueryParam("dateTo") String dateTo) {
        UserEJB user = currentUser();
        if (user == null) return unauthorized();
        Map<String, Object> definition = UiScreenCatalog.get(module);
        if (definition == null) return notFound();
        Connection connection = null;
        try {
            Object mapping;
            String[] criteria = new String[0];
            String[] values = new String[0];
            if ("vente".equals(module)) {
                VenteLib vente = new VenteLib();
                vente.setNomTable("VENTE_CPL");
                mapping = vente;
            } else {
                DmdAchatLib achat = new DmdAchatLib();
                achat.setNomTable("DMDACHATLIB_TRAITE");
                mapping = achat;
            }
            int requestedSize = size == null ? 25 : Math.max(1, Math.min(size.intValue(), 100));
            int requestedPage = page == null ? 0 : Math.max(0, page.intValue());
            connection = new UtilDB().GetConn();
            String filter = buildFilter(module, query == null || query.trim().isEmpty() ? id : query, dateFrom, dateTo);
            ResultatEtSomme paged = user.getDataPage((ClassMAPTable) mapping, criteria, values,
                    requestedPage + 1, filter, null, connection, requestedSize);
            Object[] rows = paged.getResultat();
            List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
            for (Object row : rows) items.add(toRow(row, (List<Map<String, Object>>) definition.get("fields")));
            Map<String, Object> result = new LinkedHashMap<String, Object>();
            result.put("items", items);
            result.put("page", requestedPage);
            result.put("size", requestedSize);
            double[] recap = paged.getSommeEtNombre();
            result.put("total", recap == null || recap.length == 0 ? items.size() : (int) recap[0]);
            return Response.ok(result).build();
        } catch (Exception e) {
            Map<String, Object> error = new LinkedHashMap<String, Object>();
            error.put("code", "READ_FAILED");
            error.put("message", "Impossible de lire les données de cet écran.");
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(error).build();
        } finally {
            if (connection != null) {
                try { connection.close(); } catch (Exception ignored) { }
            }
        }
    }

    private String buildFilter(String module, String query, String dateFrom, String dateTo) throws Exception {
        StringBuilder where = new StringBuilder();
        if (query != null && !query.trim().isEmpty()) {
            String term = query.trim();
            if (term.length() > 100) throw new IllegalArgumentException("La recherche est limitée à 100 caractères.");
            term = term.toUpperCase().replace("'", "''");
            String[] columns = "vente".equals(module)
                    ? new String[]{"id", "designation", "idClientLib", "numerofacture", "montantttc", "etatLib"}
                    : new String[]{"id", "fournisseurLib", "remarque", "idMagasinLib", "idCategorieLib", "idServiceLib", "traite", "idProvenanceLib", "etatlib"};
            where.append(" AND (");
            for (int i = 0; i < columns.length; i++) {
                if (i > 0) where.append(" OR ");
                where.append("UPPER(NVL(TO_CHAR(").append(columns[i]).append("), ' ')) LIKE '%")
                        .append(term).append("%'");
            }
            where.append(")");
        }
        if (dateFrom != null && !dateFrom.trim().isEmpty()) {
            String value = Date.valueOf(dateFrom.trim()).toString();
            where.append(" AND daty >= TO_DATE('").append(value).append("','YYYY-MM-DD')");
        }
        if (dateTo != null && !dateTo.trim().isEmpty()) {
            String value = Date.valueOf(dateTo.trim()).toString();
            where.append(" AND daty < TO_DATE('").append(value).append("','YYYY-MM-DD') + 1");
        }
        return where.toString();
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Path("/screens/{module}/records")
    public Response create(@PathParam("module") String module, Map<String, Object> body,
            @HeaderParam("X-APJ-Client") String clientHeader) {
        UserEJB user = currentUser();
        if (user == null) return unauthorized();
        if (!"angular-ui-v1".equals(clientHeader)) return Response.status(Response.Status.FORBIDDEN).build();
        if (UiScreenCatalog.get(module) == null) return notFound();
        try {
            Map<String, Object> data = object(body.get("data"));
            List<Map<String, Object>> lineValues = objects(body.get("lines"));
            if (lineValues.isEmpty()) return badRequest("Ajoutez au moins une ligne.");
            ClassMAPTable parent;
            ClassMAPTable[] children;
            String link;
            if ("vente".equals(module)) {
                InsertionVente vente = new InsertionVente();
                apply(vente, data, new String[]{"daty", "designation", "idClient", "idMagasin", "estPrevu", "modepaiement", "modelivraison", "fraislivraison", "remarque"});
                vente.setIdDevise("AR");
                VenteDetails[] details = new VenteDetails[lineValues.size()];
                for (int i = 0; i < details.length; i++) {
                    details[i] = new VenteDetails();
                    apply(details[i], lineValues.get(i), new String[]{"idProduit", "designation", "qte", "pu", "compte", "remise", "ristourne", "tva"});
                    details[i].setIdDevise("AR");
                    details[i].setTauxDeChange(1);
                }
                parent = vente;
                children = details;
                link = "idVente";
            } else {
                DmdAchat achat = new DmdAchat();
                apply(achat, data, new String[]{"daty", "fournisseur", "remarque", "dateLimite", "idMagasin", "idCategorie", "service", "idProvenance"});
                DmdAchatFille[] details = new DmdAchatFille[lineValues.size()];
                for (int i = 0; i < details.length; i++) {
                    details[i] = new DmdAchatFille();
                    apply(details[i], lineValues.get(i), new String[]{"idproduit", "designation", "quantite", "pu", "tva"});
                }
                parent = achat;
                children = details;
                link = "idmere";
            }
            ClassMAPTable created = (ClassMAPTable) user.createObjectMultiple(parent, link, children);
            Map<String, Object> result = new LinkedHashMap<String, Object>();
            result.put("id", created.getTuppleID());
            result.put("message", "Document créé.");
            return Response.status(Response.Status.CREATED).entity(result).build();
        } catch (Exception e) {
            return badRequest(safeMessage(e));
        }
    }

    @POST
    @Path("/screens/{module}/records/{id}/actions/{action}")
    public Response action(@PathParam("module") String module, @PathParam("id") String id,
            @PathParam("action") String action, @HeaderParam("X-APJ-Client") String clientHeader) {
        UserEJB user = currentUser();
        if (user == null) return unauthorized();
        if (!"angular-ui-v1".equals(clientHeader)) return Response.status(Response.Status.FORBIDDEN).build();
        if (UiScreenCatalog.get(module) == null) return notFound();
        if (!"validate".equals(action)) return notFound();
        try {
            ClassMAPTable mapping;
            if ("vente".equals(module)) {
                Vente vente = (Vente) new Vente().getById(id, "VENTE", null);
                if (vente == null) return notFound();
                vente.setFille(vente.getFille("Vente_Details", null, ""));
                mapping = vente;
            } else {
                DmdAchat achat = (DmdAchat) new DmdAchat().getById(id, "DMDACHAT", null);
                if (achat == null) return notFound();
                achat.setFille(achat.getFille("DMDACHATFILLE", null, ""));
                mapping = achat;
            }
            user.validerObject(mapping);
            Map<String, Object> result = new LinkedHashMap<String, Object>();
            result.put("id", id);
            result.put("message", "Action de validation effectuée.");
            return Response.ok(result).build();
        } catch (Exception e) {
            return badRequest(safeMessage(e));
        }
    }

    private Map<String, Object> toRow(Object row, List<Map<String, Object>> fields) throws Exception {
        Map<String, Object> values = new LinkedHashMap<String, Object>();
        PropertyDescriptor[] descriptors = Introspector.getBeanInfo(row.getClass()).getPropertyDescriptors();
        for (Map<String, Object> field : fields) {
            String name = (String) field.get("name");
            for (PropertyDescriptor descriptor : descriptors) {
                if (name.equals(descriptor.getName()) && descriptor.getReadMethod() != null) {
                    values.put(name, descriptor.getReadMethod().invoke(row));
                    break;
                }
            }
        }
        return values;
    }

    private void apply(Object target, Map<String, Object> values, String[] allowed) throws Exception {
        for (String name : values.keySet()) {
            boolean permitted = false;
            for (String field : allowed) if (field.equals(name)) permitted = true;
            if (!permitted) throw new IllegalArgumentException("Champ non exposé : " + name);
        }
        for (String name : allowed) {
            Object value = values.get(name);
            if (value == null || String.valueOf(value).trim().isEmpty()) continue;
            String setterName = "set" + Character.toUpperCase(name.charAt(0)) + name.substring(1);
            Method setter = null;
            for (Method method : target.getClass().getMethods()) {
                if (setterName.equals(method.getName()) && method.getParameterTypes().length == 1) { setter = method; break; }
            }
            if (setter == null) throw new IllegalArgumentException("Champ non applicable : " + name);
            Class<?> type = setter.getParameterTypes()[0];
            String text = String.valueOf(value);
            Object converted = value;
            if (Date.class.equals(type)) converted = Date.valueOf(text);
            else if (String.class.equals(type)) converted = text;
            else if (type == int.class || type == Integer.class) converted = Integer.valueOf(text);
            else if (type == double.class || type == Double.class) converted = Double.valueOf(text);
            else if (type == long.class || type == Long.class) converted = Long.valueOf(text);
            setter.invoke(target, converted);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> object(Object value) {
        if (!(value instanceof Map)) throw new IllegalArgumentException("Objet de formulaire manquant.");
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> objects(Object value) {
        if (!(value instanceof List)) throw new IllegalArgumentException("Lignes du document manquantes.");
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Object line : (List<?>) value) result.add(object(line));
        return result;
    }

    private Response badRequest(String message) {
        Map<String, Object> error = new LinkedHashMap<String, Object>();
        error.put("code", "BUSINESS_VALIDATION");
        error.put("message", message);
        return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
    }

    private String safeMessage(Exception e) {
        String message = e.getMessage();
        if (message == null || message.trim().isEmpty()) return "L'opération a échoué. Vérifiez les données et les droits.";
        if (message.contains("ORA-") || message.toLowerCase().contains("sql"))
            return "La base a refusé l'opération. Vérifiez les données et les contraintes, puis consultez le journal WildFly.";
        return message;
    }

    private boolean authenticated() { return currentUser() != null; }

    private UserEJB currentUser() {
        HttpSession session = request == null ? null : request.getSession(false);
        Object value = session == null ? null : session.getAttribute("u");
        return value instanceof UserEJB ? (UserEJB) value : null;
    }

    private Response unauthorized() {
        Map<String, Object> error = new LinkedHashMap<String, Object>();
        error.put("code", "UNAUTHENTICATED");
        error.put("message", "Session utilisateur absente ou expirée.");
        return Response.status(Response.Status.UNAUTHORIZED).entity(error).build();
    }

    private Response notFound() {
        Map<String, Object> error = new LinkedHashMap<String, Object>();
        error.put("code", "SCREEN_NOT_FOUND");
        error.put("message", "Écran non exposé.");
        return Response.status(Response.Status.NOT_FOUND).entity(error).build();
    }
}
