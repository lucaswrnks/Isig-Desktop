package service;

import com.google.gson.*;
import config.ApiConfig;
import model.*;
import util.HttpUtil;

import java.net.http.HttpResponse;
import java.util.*;

public class ApiService {

    private static final Gson gson = new GsonBuilder().create();

    // ── AUTH ──────────────────────────────────────────────────────────────────
    public static boolean login(String email, String password) {
        try {
            String body = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
            HttpResponse<String> res = HttpUtil.postPublic("/auth/login", body);
            if (res.statusCode() == 200) {
                JsonObject json = JsonParser.parseString(res.body()).getAsJsonObject();
                if (json.has("token"))
                    ApiConfig.token = json.get("token").getAsString();
                res.headers().allValues("set-cookie").forEach(c -> {
                    if (c.startsWith("token="))
                        ApiConfig.token = c.split("token=")[1].split(";")[0].trim();
                });
                if (json.has("role")) ApiConfig.userRole = json.get("role").getAsString();
                return true;
            }
        } catch (Exception e) { e.printStackTrace(); }
        return false;
    }

    // ── FORMATIONS ────────────────────────────────────────────────────────────
    public static List<Formation> getFormations() {
        try {
            HttpResponse<String> res = HttpUtil.get("/formations");
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Formation[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static boolean createFormation(Formation f) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("nom",         f.getNom());
            obj.addProperty("type",        f.getType());
            obj.addProperty("description", f.getDescription() != null ? f.getDescription() : "");
            obj.addProperty("duree",       f.getDuree() > 0 ? f.getDuree() : 2);
            return HttpUtil.post("/formations", obj.toString()).statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean updateFormation(Formation f) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("nom",         f.getNom());
            obj.addProperty("type",        f.getType());
            obj.addProperty("description", f.getDescription() != null ? f.getDescription() : "");
            obj.addProperty("duree",       f.getDuree() > 0 ? f.getDuree() : 2);
            return HttpUtil.put("/formations/" + f.getId(), obj.toString()).statusCode() == 200;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean deleteFormation(int id) {
        try { return HttpUtil.delete("/formations/" + id).statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    // ── CLASSES ───────────────────────────────────────────────────────────────
    public static List<Classe> getClasses() {
        try {
            HttpResponse<String> res = HttpUtil.get("/classes");
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Classe[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static List<Classe> getClassesByFormation(int idFormation) {
        try {
            HttpResponse<String> res = HttpUtil.get("/classes?id_formation=" + idFormation);
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Classe[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static boolean createClasse(Classe c) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("nom",          c.getNom());
            obj.addProperty("annee",        c.getAnnee());
            obj.addProperty("id_formation", c.getId_formation());
            return HttpUtil.post("/classes", obj.toString()).statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean updateClasse(Classe c) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("nom",          c.getNom());
            obj.addProperty("annee",        c.getAnnee());
            obj.addProperty("id_formation", c.getId_formation());
            return HttpUtil.put("/classes/" + c.getId(), obj.toString()).statusCode() == 200;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean deleteClasse(int id) {
        try { return HttpUtil.delete("/classes/" + id).statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    // ── ETUDIANTS ─────────────────────────────────────────────────────────────
    public static List<Etudiant> getEtudiants() {
        try {
            HttpResponse<String> res = HttpUtil.get("/etudiants");
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Etudiant[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static List<Etudiant> getEtudiantsByClasse(int idClasse) {
        try {
            HttpResponse<String> res = HttpUtil.get("/etudiants?id_classe=" + idClasse);
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Etudiant[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static List<Etudiant> getEtudiantsByFormation(int idFormation) {
        try {
            HttpResponse<String> res = HttpUtil.get("/etudiants?id_formation=" + idFormation);
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Etudiant[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static boolean createEtudiant(Etudiant e) {
        try {
            JsonObject obj = buildEtudiantJson(e);
            return HttpUtil.post("/etudiants", obj.toString()).statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean updateEtudiant(Etudiant e) {
        try {
            JsonObject obj = buildEtudiantJson(e);
            return HttpUtil.put("/etudiants/" + e.getId(), obj.toString()).statusCode() == 200;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    private static JsonObject buildEtudiantJson(Etudiant e) {
        JsonObject obj = new JsonObject();
        if (e.getNom()     != null) obj.addProperty("nom",     e.getNom());
        if (e.getPrenom()  != null) obj.addProperty("prenom",  e.getPrenom());
        if (e.getEmail()   != null) obj.addProperty("email",   e.getEmail());
        if (e.getPhone()   != null) obj.addProperty("phone",   e.getPhone());
        if (e.getAdresse() != null) obj.addProperty("adresse", e.getAdresse());
        if (e.getDob()     != null) obj.addProperty("dob",     e.getDob());
        if (e.getId_classe() > 0)
            obj.addProperty("id_classe", e.getId_classe());
        else
            obj.add("id_classe", JsonNull.INSTANCE);
        return obj;
    }

    public static boolean deleteEtudiant(int id) {
        try { return HttpUtil.delete("/etudiants/" + id).statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    // ── ENSEIGNANTS ───────────────────────────────────────────────────────────
    public static List<Enseignant> getEnseignants() {
        try {
            HttpResponse<String> res = HttpUtil.get("/enseignants");
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Enseignant[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static boolean createEnseignant(Enseignant e) {
        try {
            JsonObject obj = new JsonObject();
            if (e.getNom()     != null) obj.addProperty("nom",     e.getNom());
            if (e.getPrenom()  != null) obj.addProperty("prenom",  e.getPrenom());
            if (e.getEmail()   != null) obj.addProperty("email",   e.getEmail());
            if (e.getPhone()   != null) obj.addProperty("phone",   e.getPhone());
            if (e.getAdresse() != null) obj.addProperty("adresse", e.getAdresse());
            if (e.getDob()     != null) obj.addProperty("dob",     e.getDob());
            return HttpUtil.post("/enseignants", obj.toString()).statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean updateEnseignant(Enseignant e) {
        try {
            JsonObject obj = new JsonObject();
            if (e.getNom()     != null) obj.addProperty("nom",     e.getNom());
            if (e.getPrenom()  != null) obj.addProperty("prenom",  e.getPrenom());
            if (e.getEmail()   != null) obj.addProperty("email",   e.getEmail());
            if (e.getPhone()   != null) obj.addProperty("phone",   e.getPhone());
            if (e.getAdresse() != null) obj.addProperty("adresse", e.getAdresse());
            if (e.getDob()     != null) obj.addProperty("dob",     e.getDob());
            return HttpUtil.put("/enseignants/" + e.getId(), obj.toString()).statusCode() == 200;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean deleteEnseignant(int id) {
        try { return HttpUtil.delete("/enseignants/" + id).statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    // ── COURS ─────────────────────────────────────────────────────────────────
    public static List<Cours> getCours() {
        try {
            HttpResponse<String> res = HttpUtil.get("/cours");
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Cours[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static boolean createCours(Cours c) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("nom", c.getNom());
            obj.addProperty("id_enseignant", c.getId_enseignant());
            // Inclure les ids de classes si présents
            if (c.getClasses() != null && !c.getClasses().isEmpty()) {
                JsonArray arr = new JsonArray();
                c.getClasses().forEach(cl -> arr.add(cl.getId()));
                obj.add("classes", arr);
            }
            var res = HttpUtil.post("/cours", obj.toString());
            return res.statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean updateCours(Cours c) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("nom", c.getNom());
            obj.addProperty("id_enseignant", c.getId_enseignant());
            if (c.getClasses() != null && !c.getClasses().isEmpty()) {
                JsonArray arr = new JsonArray();
                c.getClasses().forEach(cl -> arr.add(cl.getId()));
                obj.add("classes", arr);
            }
            return HttpUtil.put("/cours/" + c.getId(), obj.toString()).statusCode() == 200;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean deleteCours(int id) {
        try { return HttpUtil.delete("/cours/" + id).statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    /** Lier/délier un cours à des classes : POST /api/cours/:id/classes avec {classes:[id,...]} */
    public static boolean updateCoursClasses(int coursId, java.util.List<model.Classe> classes) {
        try {
            JsonObject obj = new JsonObject();
            JsonArray arr = new JsonArray();
            if (classes != null) classes.forEach(c -> arr.add(c.getId()));
            obj.add("classes", arr);
            var res = HttpUtil.post("/cours/" + coursId + "/classes", obj.toString());
            return res.statusCode() == 200 || res.statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    /** Lier/délier une session à des classes */
    public static boolean updateSessionClasses(int sessionId, java.util.List<model.Classe> classes) {
        try {
            JsonObject obj = new JsonObject();
            JsonArray arr = new JsonArray();
            if (classes != null) classes.forEach(c -> arr.add(c.getId()));
            obj.add("classes", arr);
            var res = HttpUtil.post("/sessions/" + sessionId + "/classes", obj.toString());
            return res.statusCode() == 200 || res.statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    /** Récupère les stats : nb étudiants par formation */
    public static java.util.Map<String, Integer> getStatEtudiantsParFormation() {
        java.util.Map<String, Integer> map = new java.util.LinkedHashMap<>();
        try {
            var etudiants  = getEtudiants();
            var formations = getFormations();
            var classes    = getClasses();
            // Indexer classes par id
            java.util.Map<Integer, model.Classe> classeMap = new java.util.HashMap<>();
            classes.forEach(c -> classeMap.put(c.getId(), c));
            // Indexer formations par id
            java.util.Map<Integer, model.Formation> formMap = new java.util.HashMap<>();
            formations.forEach(f -> { formMap.put(f.getId(), f); map.put(f.getNom(), 0); });
            // Compter étudiants par formation
            for (model.Etudiant e : etudiants) {
                model.Classe cl = classeMap.get(e.getId_classe());
                if (cl != null) {
                    model.Formation f = formMap.get(cl.getId_formation());
                    if (f != null) map.merge(f.getNom(), 1, Integer::sum);
                }
            }
        } catch (Exception ex) { ex.printStackTrace(); }
        return map;
    }

    /** Récupère les stats : nb cours par formation (via les classes associées) */
    public static java.util.Map<String, Integer> getStatCoursParFormation() {
        java.util.Map<String, Integer> map = new java.util.LinkedHashMap<>();
        try {
            var cours      = getCours();
            var formations = getFormations();
            formations.forEach(f -> map.put(f.getNom(), 0));
            for (model.Cours c : cours) {
                if (c.getClasses() != null) {
                    java.util.Set<Integer> formationsSeen = new java.util.HashSet<>();
                    for (model.Classe cl : c.getClasses()) {
                        if (!formationsSeen.contains(cl.getId_formation())) {
                            formationsSeen.add(cl.getId_formation());
                            // Trouver le nom de la formation
                            String nom = formations.stream()
                                .filter(f -> f.getId() == cl.getId_formation())
                                .map(model.Formation::getNom).findFirst().orElse(null);
                            if (nom != null) map.merge(nom, 1, Integer::sum);
                        }
                    }
                }
            }
        } catch (Exception ex) { ex.printStackTrace(); }
        return map;
    }

    // ── NOTES ─────────────────────────────────────────────────────────────────
    public static List<Note> getNotes() {
        try {
            HttpResponse<String> res = HttpUtil.get("/notes");
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Note[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static boolean createNote(Note n) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("id_etudiant", n.getId_etudiant());
            obj.addProperty("id_cours",    n.getId_cours());
            obj.addProperty("note",        n.getNote());
            return HttpUtil.post("/notes", obj.toString()).statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean updateNote(Note n) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("id_etudiant", n.getId_etudiant());
            obj.addProperty("id_cours",    n.getId_cours());
            obj.addProperty("note",        n.getNote());
            return HttpUtil.put("/notes/" + n.getId(), obj.toString()).statusCode() == 200;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean deleteNote(int id) {
        try { return HttpUtil.delete("/notes/" + id).statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    // ── SALLES ────────────────────────────────────────────────────────────────
    public static List<Salle> getSalles() {
        try {
            HttpResponse<String> res = HttpUtil.get("/salles");
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Salle[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static boolean createSalle(Salle s) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("numero",         s.getNumero());
            obj.addProperty("description",    s.getDescription() != null ? s.getDescription() : "");
            obj.addProperty("nombre_chaises", s.getNombre_chaises());
            return HttpUtil.post("/salles", obj.toString()).statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean updateSalle(Salle s) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("numero",         s.getNumero());
            obj.addProperty("description",    s.getDescription() != null ? s.getDescription() : "");
            obj.addProperty("nombre_chaises", s.getNombre_chaises());
            return HttpUtil.put("/salles/" + s.getId(), obj.toString()).statusCode() == 200;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean deleteSalle(int id) {
        try { return HttpUtil.delete("/salles/" + id).statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    // ── CONTACTS ──────────────────────────────────────────────────────────────
    public static List<Contact> getContacts() {
        try {
            HttpResponse<String> res = HttpUtil.get("/contacts");
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Contact[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static boolean createContact(Contact c) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("nom",       c.getNom());
            obj.addProperty("email",     c.getEmail());
            obj.addProperty("telephone", c.getTelephone() != null ? c.getTelephone() : "");
            return HttpUtil.post("/contacts", obj.toString()).statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean updateContact(Contact c) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("nom",       c.getNom());
            obj.addProperty("email",     c.getEmail());
            obj.addProperty("telephone", c.getTelephone() != null ? c.getTelephone() : "");
            return HttpUtil.put("/contacts/" + c.getId(), obj.toString()).statusCode() == 200;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean deleteContact(int id) {
        try { return HttpUtil.delete("/contacts/" + id).statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    // ── SESSIONS ──────────────────────────────────────────────────────────────
    public static List<Session> getSessions() {
        try {
            HttpResponse<String> res = HttpUtil.get("/sessions");
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), Session[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static boolean createSession(Session s) {
        try {
            return HttpUtil.post("/sessions", buildSessionJson(s).toString()).statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean updateSession(Session s) {
        try {
            return HttpUtil.put("/sessions/" + s.getId(), buildSessionJson(s).toString()).statusCode() == 200;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    private static JsonObject buildSessionJson(Session s) {
        JsonObject obj = new JsonObject();
        obj.addProperty("titre",         s.getTitre());
        obj.addProperty("description",   s.getDescription() != null ? s.getDescription() : "");
        obj.addProperty("date_debut",    s.getDate_debut());
        obj.addProperty("date_fin",      s.getDate_fin());
        obj.addProperty("id_cours",      s.getId_cours());
        obj.addProperty("id_enseignant", s.getId_enseignant());
        obj.addProperty("capacite_max",  s.getCapacite_max());
        if (s.getId_salle() > 0) obj.addProperty("id_salle", s.getId_salle());
        return obj;
    }

    public static boolean deleteSession(int id) {
        try { return HttpUtil.delete("/sessions/" + id).statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean inscrireSession(int sessionId) {
        try { return HttpUtil.post("/sessions/" + sessionId + "/inscrire", "{}").statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean desinscrireSession(int sessionId) {
        try { return HttpUtil.delete("/sessions/" + sessionId + "/desinscrire").statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    // ── USERS ─────────────────────────────────────────────────────────────────
    public static List<User> getUsers() {
        try {
            HttpResponse<String> res = HttpUtil.get("/users");
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), User[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public static boolean createUser(String username, String email, String password,
                                     String nom, String prenom, String role) {
        try {
            JsonObject obj = new JsonObject();
            obj.addProperty("username", username);
            obj.addProperty("email",    email);
            obj.addProperty("password", password);
            obj.addProperty("nom",      nom);
            obj.addProperty("prenom",   prenom);
            obj.addProperty("role",     role);
            return HttpUtil.post("/auth/register", obj.toString()).statusCode() == 201;
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }

    public static boolean deleteUser(int id) {
        try { return HttpUtil.delete("/users/" + id).statusCode() == 200; }
        catch (Exception ex) { ex.printStackTrace(); return false; }
    }
    
 // ── AVIS ─────────────────────────────────────────────────────────────────
    public static List<AvisFormation> getAvisFormations() {
        try {
            HttpResponse<String> res = HttpUtil.get("/avis-formations");
            if (res.statusCode() == 200)
                return Arrays.asList(gson.fromJson(res.body(), AvisFormation[].class));
        } catch (Exception e) { e.printStackTrace(); }
        return new ArrayList<>();
    }
}
