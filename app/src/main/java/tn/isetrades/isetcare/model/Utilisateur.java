package tn.isetrades.isetcare.model;

/**
 * Utilisateur tel que renvoyé par le serveur. Le mot de passe n'est jamais
 * envoyé au téléphone : il reste chiffré (BCrypt) dans PostgreSQL.
 */
public class Utilisateur {
    public long id;
    public String nom;
    public String email;
    public Role role;
    /** Renseignée pour les techniciens uniquement. */
    public String specialite;

    public Utilisateur() {
    }

    public String prenom() {
        if (nom == null) return "";
        int i = nom.indexOf(' ');
        return i > 0 ? nom.substring(0, i) : nom;
    }
}
