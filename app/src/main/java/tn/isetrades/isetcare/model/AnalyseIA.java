package tn.isetrades.isetcare.model;

/** Résultat de l'analyse d'une réclamation : catégorie, priorité et confiance. */
public class AnalyseIA {
    public final String categorie;
    public final Priorite priorite;
    public final double confiance;
    /** "gemini" (IA du serveur), "regles" (mots-clés) ou "hors ligne" (analyse locale). */
    public final String source;
    public final String explication;

    public AnalyseIA(String categorie, Priorite priorite, double confiance) {
        this(categorie, priorite, confiance, "hors ligne", "");
    }

    public AnalyseIA(String categorie, Priorite priorite, double confiance, String source, String explication) {
        this.categorie = categorie;
        this.priorite = priorite;
        this.confiance = confiance;
        this.source = source;
        this.explication = explication == null ? "" : explication;
    }
}
