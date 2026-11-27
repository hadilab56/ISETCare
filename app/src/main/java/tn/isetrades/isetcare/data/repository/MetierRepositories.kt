package tn.isetrades.isetcare.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tn.isetrades.isetcare.ai.IncidentClassifier
import tn.isetrades.isetcare.data.enumOu
import tn.isetrades.isetcare.data.local.AppDatabase
import tn.isetrades.isetcare.data.versEntite
import tn.isetrades.isetcare.data.versModele
import tn.isetrades.isetcare.model.AnalyseIA
import tn.isetrades.isetcare.model.Equipement
import tn.isetrades.isetcare.model.Intervention
import tn.isetrades.isetcare.model.MaintenancePreventive
import tn.isetrades.isetcare.model.NotificationItem
import tn.isetrades.isetcare.model.Priorite
import tn.isetrades.isetcare.model.Reclamation
import tn.isetrades.isetcare.model.Utilisateur
import tn.isetrades.isetcare.network.Dtos
import tn.isetrades.isetcare.network.IsetCareApi

/*
 * Repositories métier : chacun est la « source de vérité unique » de ses entités.
 *  - Lecture : l'interface observe la table Room (Flow), disponible hors connexion.
 *  - rafraichir() : GET sur l'API puis remplacement du cache Room -> l'écran se met à jour seul.
 *  - Écriture : POST / PUT / DELETE sur l'API puis mise à jour du cache.
 * Tous les appels sont des fonctions suspend lancées depuis viewModelScope.
 */

/** Contexte commun : accès à l'API et fermeture de session sur 401. */
class ApiContexte(
    val api: () -> IsetCareApi,
    val surNonAutorise: suspend () -> Unit
)

// =====================================================================================
class UtilisateurRepository(db: AppDatabase, private val ctx: ApiContexte) {
    private val dao = db.userDao()

    fun observerTous(): Flow<List<Utilisateur>> = dao.observerTous().map { l -> l.map { it.versModele() } }
    fun observerTechniciens(): Flow<List<Utilisateur>> =
        dao.observerTechniciens().map { l -> l.map { it.versModele() } }

    /** GET /api/mobile/utilisateurs */
    suspend fun rafraichir(): Resultat<Unit> {
        val res = appelApi(ctx.surNonAutorise) { ctx.api().utilisateurs() }
        if (res is Resultat.Succes) dao.remplacerTous(res.donnees.orEmpty().map { it.versEntite() })
        return res.sansValeur()
    }
}

// =====================================================================================
class EquipementRepository(db: AppDatabase, private val ctx: ApiContexte) {
    private val dao = db.equipementDao()

    fun observerTous(): Flow<List<Equipement>> = dao.observerTous().map { l -> l.map { it.versModele() } }
    fun observer(id: Long): Flow<Equipement?> = dao.observer(id).map { it?.versModele() }

    /** Recherche par contenu du QR Code (code ou n° d'inventaire). */
    suspend fun trouverParCode(code: String): Equipement? =
        dao.trouverParCode(code.trim())?.versModele()

    suspend fun trouver(id: Long): Equipement? = dao.trouver(id)?.versModele()

    /** GET /api/mobile/equipements */
    suspend fun rafraichir(): Resultat<Unit> {
        val res = appelApi(ctx.surNonAutorise) { ctx.api().equipements() }
        if (res is Resultat.Succes) dao.remplacerTous(res.donnees.orEmpty().map { it.versEntite() })
        return res.sansValeur()
    }
}

// =====================================================================================
class ReclamationRepository(
    db: AppDatabase,
    private val ctx: ApiContexte,
    private val equipements: EquipementRepository
) {
    private val dao = db.reclamationDao()
    private val interventionDao = db.interventionDao()

    fun observerToutes(): Flow<List<Reclamation>> = dao.observerToutes().map { l -> l.map { it.versModele() } }
    fun observer(id: Long): Flow<Reclamation?> = dao.observer(id).map { it?.versModele() }
    fun observerParEquipement(equipementId: Long): Flow<List<Reclamation>> =
        dao.observerParEquipement(equipementId).map { l -> l.map { it.versModele() } }

    fun observerInterventions(reclamationId: Long): Flow<List<Intervention>> =
        interventionDao.observerParReclamation(reclamationId).map { l -> l.map { it.versModele() } }

    fun observerInterventionsEquipement(equipementId: Long): Flow<List<Intervention>> =
        interventionDao.observerParEquipement(equipementId).map { l -> l.map { it.versModele() } }

    fun observerToutesInterventions(): Flow<List<Intervention>> =
        interventionDao.observerToutes().map { l -> l.map { it.versModele() } }

    /** GET /api/mobile/reclamations + GET /api/mobile/interventions */
    suspend fun rafraichir(): Resultat<Unit> {
        val recs = appelApi(ctx.surNonAutorise) { ctx.api().reclamations() }
        if (recs is Resultat.Erreur) return recs
        dao.remplacerToutes((recs as Resultat.Succes).donnees.orEmpty().map { it.versEntite() })

        val ints = appelApi(ctx.surNonAutorise) { ctx.api().interventions() }
        if (ints is Resultat.Succes) interventionDao.remplacerToutes(ints.donnees.orEmpty().map { it.versEntite() })
        return ints.sansValeur()
    }

    /** GET /api/mobile/reclamations/{id} */
    suspend fun rafraichirUne(id: Long): Resultat<Unit> {
        val res = appelApi(ctx.surNonAutorise) { ctx.api().reclamation(id) }
        if (res is Resultat.Succes) res.donnees?.let { dao.enregistrer(it.versEntite()) }
        if (res is Resultat.Erreur && res.code == 404) dao.supprimer(id)
        return res.sansValeur()
    }

    /**
     * POST /api/ia/analyser : suggestion de l'IA (Gemini sur le serveur).
     * Sans connexion, l'analyse par mots-clés du téléphone prend le relais (IncidentClassifier).
     */
    suspend fun analyser(equipementId: Long, description: String): AnalyseIA {
        val res = appelApi(ctx.surNonAutorise) { ctx.api().analyser(Dtos.AnalyseRequest(description, equipementId)) }
        val r = (res as? Resultat.Succes)?.donnees
        if (r != null && r.categorie != null) {
            return AnalyseIA(r.categorie, enumOu(r.priorite, Priorite.MOYENNE), r.confiance, r.source, r.explication)
        }
        val eq = equipements.trouver(equipementId)
        return IncidentClassifier.analyser(description, if (eq == null) "" else "${eq.type} ${eq.nom}")
    }

    /** POST /api/mobile/reclamations (catégorie et priorité validées dans la pop-up IA). */
    suspend fun creer(equipementId: Long, description: String, photoUri: String?, choix: AnalyseIA?): Resultat<Reclamation> {
        val req = Dtos.NouvelleReclamation().apply {
            this.equipementId = equipementId
            this.description = description.trim()
            this.photoUri = photoUri
            if (choix != null) {
                categorie = choix.categorie
                priorite = choix.priorite.name
                confiance = choix.confiance
            }
        }
        return when (val res = appelApi(ctx.surNonAutorise) { ctx.api().creerReclamation(req) }) {
            is Resultat.Erreur -> res
            is Resultat.Succes -> {
                val r = res.donnees ?: return Resultat.Erreur("Réponse du serveur invalide.")
                dao.enregistrer(r.versEntite())
                equipements.rafraichir()          // l'état de l'équipement change côté serveur
                Resultat.Succes(r)
            }
        }
    }

    /** PUT /api/mobile/reclamations/{id} : le déclarant corrige sa réclamation (statut Nouveau). */
    suspend fun modifier(id: Long, description: String, categorie: String?, priorite: Priorite?): Resultat<Unit> {
        val req = Dtos.ModificationReclamation(description.trim(), categorie, priorite?.name)
        val res = appelApi(ctx.surNonAutorise) { ctx.api().modifierReclamation(id, req) }
        if (res is Resultat.Succes) res.donnees?.let { dao.enregistrer(it.versEntite()) }
        return res.sansValeur()
    }

    /** DELETE /api/mobile/reclamations/{id} */
    suspend fun supprimer(id: Long): Resultat<Unit> {
        val res = appelApi(ctx.surNonAutorise) { ctx.api().supprimerReclamation(id) }
        if (res is Resultat.Succes) {
            dao.supprimer(id)
            equipements.rafraichir()
        }
        return res.sansValeur()
    }

    /** PUT /api/mobile/reclamations/{id}/affectation (administrateur). */
    suspend fun affecter(reclamationId: Long, technicienId: Long): Resultat<Unit> {
        val res = appelApi(ctx.surNonAutorise) { ctx.api().affecter(reclamationId, Dtos.Affectation(technicienId)) }
        if (res is Resultat.Succes) rafraichirUne(reclamationId)
        return res.sansValeur()
    }

    /** POST /api/mobile/interventions (technicien affecté). */
    suspend fun enregistrerIntervention(
        reclamationId: Long, diagnostic: String, action: String,
        cout: Double, resolu: Boolean, dateDebut: Long
    ): Resultat<Unit> {
        val req = Dtos.NouvelleIntervention().apply {
            this.reclamationId = reclamationId
            this.diagnostic = diagnostic.trim()
            this.action = action.trim()
            this.cout = cout
            this.resolu = resolu
            this.dateDebut = dateDebut
        }
        val res = appelApi(ctx.surNonAutorise) { ctx.api().creerIntervention(req) }
        if (res is Resultat.Succes) {
            rafraichir()
            equipements.rafraichir()
        }
        return res.sansValeur()
    }
}

// =====================================================================================
class MaintenanceRepository(db: AppDatabase, private val ctx: ApiContexte) {
    private val dao = db.maintenanceDao()

    fun observerToutes(): Flow<List<MaintenancePreventive>> =
        dao.observerToutes().map { l -> l.map { it.versModele() } }

    suspend fun trouver(id: Long): MaintenancePreventive? = dao.trouver(id)?.versModele()

    /** GET /api/mobile/maintenances */
    suspend fun rafraichir(): Resultat<Unit> {
        val res = appelApi(ctx.surNonAutorise) { ctx.api().maintenances() }
        if (res is Resultat.Succes) dao.remplacerToutes(res.donnees.orEmpty().map { it.versEntite() })
        return res.sansValeur()
    }

    /** PUT /api/mobile/maintenances/{id}/realisation — le serveur planifie la suivante. */
    suspend fun realiser(id: Long, rapport: String): Resultat<Unit> {
        val res = appelApi(ctx.surNonAutorise) { ctx.api().realiserMaintenance(id, Dtos.Realisation(rapport.trim())) }
        if (res is Resultat.Succes) rafraichir()
        return res.sansValeur()
    }
}

// =====================================================================================
class NotificationRepository(db: AppDatabase, private val ctx: ApiContexte) {
    private val dao = db.notificationDao()

    fun observerToutes(): Flow<List<NotificationItem>> = dao.observerToutes().map { l -> l.map { it.versModele() } }
    fun observerNonLues(): Flow<Int> = dao.observerNonLues()

    /** GET /api/mobile/notifications */
    suspend fun rafraichir(): Resultat<Unit> {
        val res = appelApi(ctx.surNonAutorise) { ctx.api().notifications() }
        if (res is Resultat.Succes) dao.remplacerToutes(res.donnees.orEmpty().map { it.versEntite() })
        return res.sansValeur()
    }

    /** Marquée lue tout de suite dans Room (affichage immédiat), puis PUT sur le serveur. */
    suspend fun marquerLue(id: Long): Resultat<Unit> {
        dao.marquerLue(id)
        return appelApi(ctx.surNonAutorise) { ctx.api().marquerLue(id) }.sansValeur()
    }

    /** DELETE /api/mobile/notifications/{id} */
    suspend fun supprimer(id: Long): Resultat<Unit> {
        val res = appelApi(ctx.surNonAutorise) { ctx.api().supprimerNotification(id) }
        if (res is Resultat.Succes) dao.supprimer(id)
        return res.sansValeur()
    }
}
