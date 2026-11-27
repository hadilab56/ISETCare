package tn.isetrades.isetcare.network;

import java.util.ArrayList;
import java.util.List;

import tn.isetrades.isetcare.model.Equipement;
import tn.isetrades.isetcare.model.Intervention;
import tn.isetrades.isetcare.model.MaintenancePreventive;
import tn.isetrades.isetcare.model.NotificationItem;
import tn.isetrades.isetcare.model.Reclamation;
import tn.isetrades.isetcare.model.Utilisateur;

/** Objets échangés avec l'API Spring Boot (voir MobileDtos côté serveur). */
public final class Dtos {

    private Dtos() {
    }

    public static class LoginRequest {
        public String email;
        public String motDePasse;

        public LoginRequest(String email, String motDePasse) {
            this.email = email;
            this.motDePasse = motDePasse;
        }
    }

    /** POST /api/auth/register : le compte créé est toujours un compte déclarant. */
    public static class RegisterRequest {
        public String nom;
        public String prenom;
        public String email;
        public String motDePasse;
        public String departement;
        public String fonction;

        public RegisterRequest(String nom, String prenom, String email, String motDePasse,
                               String departement, String fonction) {
            this.nom = nom;
            this.prenom = prenom;
            this.email = email;
            this.motDePasse = motDePasse;
            this.departement = departement;
            this.fonction = fonction;
        }
    }

    /** PUT /api/mobile/reclamations/{id} : correction tant que la réclamation est « Nouveau ». */
    public static class ModificationReclamation {
        public String description;
        public String categorie;
        public String priorite;

        public ModificationReclamation(String description, String categorie, String priorite) {
            this.description = description;
            this.categorie = categorie;
            this.priorite = priorite;
        }
    }

    public static class LoginResponse {
        public String token;
    }

    /** Réponse de GET /api/mobile/sync. */
    public static class Sync {
        public Utilisateur moi;
        public List<Utilisateur> utilisateurs = new ArrayList<>();
        public List<Equipement> equipements = new ArrayList<>();
        public List<Reclamation> reclamations = new ArrayList<>();
        public List<Intervention> interventions = new ArrayList<>();
        public List<MaintenancePreventive> maintenances = new ArrayList<>();
        public List<NotificationItem> notifications = new ArrayList<>();
    }

    public static class NouvelleReclamation {
        public long equipementId;
        public String description;
        public String photoUri;
        public String categorie;
        public String priorite;
        public Double confiance;
    }

    public static class Affectation {
        public long technicienId;

        public Affectation(long technicienId) {
            this.technicienId = technicienId;
        }
    }

    public static class NouvelleIntervention {
        public long reclamationId;
        public String diagnostic;
        public String action;
        public double cout;
        public boolean resolu;
        public long dateDebut;
    }

    public static class Realisation {
        public String rapport;

        public Realisation(String rapport) {
            this.rapport = rapport;
        }
    }

    public static class AnalyseRequest {
        public String description;
        public long equipementId;

        public AnalyseRequest(String description, long equipementId) {
            this.description = description;
            this.equipementId = equipementId;
        }
    }

    /** priorite : FAIBLE, MOYENNE ou ELEVEE. source : gemini ou regles. */
    public static class AnalyseResult {
        public String categorie;
        public String priorite;
        public double confiance;
        public String source;
        public String explication;
    }

    /** Corps des erreurs du serveur : {"message": "..."}. */
    public static class Erreur {
        public String message;
    }
}
