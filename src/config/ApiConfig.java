package config;

public class ApiConfig {
    public static final String BASE_URL = "https://localhost:3001/api";
    public static String token       = null;
    public static String userRole    = null;
    public static String userNom     = null;
    public static String userPrenom  = null;
    public static int    userId      = 0;

    // Filtres de navigation (utilisés quand on navigue depuis Classes vers Etudiants)
    public static int    filtreIdClasse   = 0;
    public static String filtreNomClasse  = null;
    public static int    filtreIdFormation = 0;

    public static void resetFiltres() {
        filtreIdClasse    = 0;
        filtreNomClasse   = null;
        filtreIdFormation = 0;
    }
}
