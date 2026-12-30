package commune;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class ConstanteCommune {
    public static final int ETAT_ANNULE = 0;
    public static final int ETAT_CREE = 1;
    public static final int ETAT_VISE = 11;
    public static final int AGE_MARIAGE = 18;
    public static final Set<String> ROLES = new HashSet<String>(Arrays.asList("dg", "maire", "etatcivil", "caisse", "lecteur", "cheffkt"));
    private ConstanteCommune() { }
}
