package api;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Explicit allow-list and server-owned UI metadata for the first sales/purchase screens. */
final class UiScreenCatalog {
    private UiScreenCatalog() { }

    static List<Map<String, Object>> all() {
        return Arrays.asList(summary("vente", "Ventes"), summary("achat", "Demandes d'achat"));
    }

    static Map<String, Object> get(String key) {
        if ("vente".equals(key)) return screen("vente", "Ventes", "vente.VenteLib", "VENTE_CPL",
                new String[]{"id", "daty", "designation", "idClientLib", "numerofacture", "montantttc", "montantpaye", "montantreste", "etatLib"},
                new String[]{"id", "daty", "designation", "idClientLib", "numerofacture", "montantttc", "montantpaye", "montantreste", "etatLib"},
                "ventes", "Factures client", new String[]{"daty", "designation", "idClient", "idMagasin", "estPrevu", "modepaiement", "modelivraison", "fraislivraison", "remarque"},
                new String[]{"idProduit", "designation", "qte", "pu", "compte", "remise", "ristourne", "tva"});
        if ("achat".equals(key)) return screen("achat", "Demandes d'achat", "faturefournisseur.DmdAchatLib", "DMDACHATLIB_TRAITE",
                new String[]{"id", "daty", "fournisseurLib", "remarque", "idMagasinLib", "idCategorieLib", "idServiceLib", "traite", "idProvenanceLib", "etatlib"},
                new String[]{"id", "daty", "fournisseurLib", "remarque", "idMagasinLib", "idCategorieLib", "idServiceLib", "traite", "idProvenanceLib", "etatlib"},
                "achats", "Demandes d'achat", new String[]{"daty", "fournisseur", "remarque", "dateLimite", "idMagasin", "idCategorie", "service", "idProvenance"},
                new String[]{"idproduit", "designation", "quantite", "pu", "tva"});
        return null;
    }

    private static Map<String, Object> summary(String id, String label) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("id", id);
        result.put("label", label);
        result.put("metadataUrl", "/api/v1/ui/screens/" + id);
        return result;
    }

    private static Map<String, Object> screen(String id, String label, String className, String table,
            String[] properties, String[] columns, String collection, String heading,
            String[] formProperties, String[] lineProperties) {
        Map<String, Object> result = summary(id, label);
        result.put("schemaVersion", 1);
        result.put("collection", collection);
        result.put("heading", heading);
        result.put("dataUrl", "/api/v1/ui/screens/" + id + "/records");
        // className/table are kept server-side: clients cannot choose a Java class or SQL table.
        List<Map<String, Object>> fields = new ArrayList<Map<String, Object>>();
        for (String property : properties) {
            Map<String, Object> field = new LinkedHashMap<String, Object>();
            field.put("name", property);
            field.put("label", labelFor(property));
            field.put("type", typeFor(property));
            field.put("readOnly", true);
            fields.add(field);
        }
        result.put("fields", fields);
        result.put("formFields", fieldsFor(formProperties, id));
        result.put("lineFields", fieldsFor(lineProperties, id + "-line"));
        result.put("createUrl", "/api/v1/ui/screens/" + id + "/records");
        result.put("validateAction", "validate");
        List<Map<String, Object>> tableColumns = new ArrayList<Map<String, Object>>();
        for (String property : columns) {
            Map<String, Object> column = new LinkedHashMap<String, Object>();
            column.put("field", property);
            column.put("label", labelFor(property));
            tableColumns.add(column);
        }
        result.put("columns", tableColumns);
        result.put("actions", new ArrayList<Object>());
        return result;
    }

    private static List<Map<String, Object>> fieldsFor(String[] properties, String group) {
        List<Map<String, Object>> fields = new ArrayList<Map<String, Object>>();
        for (String property : properties) {
            Map<String, Object> field = new LinkedHashMap<String, Object>();
            field.put("name", property);
            field.put("label", labelFor(property));
            field.put("type", typeFor(property));
            field.put("readOnly", false);
            field.put("required", isRequired(group, property));
            fields.add(field);
        }
        return fields;
    }

    private static boolean isRequired(String group, String property) {
        if ("vente".equals(group)) return "daty".equals(property) || "idClient".equals(property) || "idMagasin".equals(property);
        if ("achat".equals(group)) return "daty".equals(property) || "fournisseur".equals(property) || "idMagasin".equals(property);
        if ("vente-line".equals(group)) return "idProduit".equals(property) || "qte".equals(property);
        return "achat-line".equals(group) && ("idproduit".equals(property) || "quantite".equals(property));
    }

    private static String typeFor(String property) {
        if ("daty".equalsIgnoreCase(property) || "dateLimite".equals(property)) return "date";
        if (property.toLowerCase().contains("montant") || "qte".equals(property) || "quantite".equals(property)
                || "pu".equals(property) || "tva".equals(property) || "remise".equals(property)
                || "ristourne".equals(property) || "fraislivraison".equals(property) || "estPrevu".equals(property)) return "number";
        return "text";
    }

    private static String labelFor(String property) {
        Map<String, String> labels = new LinkedHashMap<String, String>();
        labels.put("id", "Identifiant"); labels.put("daty", "Date");
        labels.put("designation", "Désignation"); labels.put("idClientLib", "Client");
        labels.put("numerofacture", "N° facture"); labels.put("montantttc", "Montant TTC");
        labels.put("montantpaye", "Montant payé"); labels.put("montantreste", "Reste à payer");
        labels.put("etatLib", "État"); labels.put("fournisseurLib", "Fournisseur");
        labels.put("remarque", "Remarque"); labels.put("idMagasinLib", "Magasin");
        labels.put("idCategorieLib", "Catégorie"); labels.put("idServiceLib", "Service");
        labels.put("traite", "Traitement"); labels.put("idProvenanceLib", "Provenance");
        labels.put("etatlib", "État");
        labels.put("idClient", "Client (ID)"); labels.put("fournisseur", "Fournisseur (ID)");
        labels.put("idMagasin", "Magasin (ID)"); labels.put("idCategorie", "Catégorie (ID)");
        labels.put("service", "Service"); labels.put("idProvenance", "Provenance (ID)");
        labels.put("dateLimite", "Date limite"); labels.put("idProduit", "Produit (ID)");
        labels.put("idproduit", "Produit (ID)"); labels.put("qte", "Quantité");
        labels.put("quantite", "Quantité"); labels.put("pu", "Prix unitaire");
        labels.put("compte", "Compte de vente"); labels.put("remise", "Remise");
        labels.put("ristourne", "Ristourne"); labels.put("tva", "TVA");
        labels.put("estPrevu", "Prévision"); labels.put("modepaiement", "Mode de paiement (ID)");
        labels.put("modelivraison", "Mode de livraison"); labels.put("fraislivraison", "Frais de livraison");
        String label = labels.get(property);
        return label == null ? property : label;
    }
}
