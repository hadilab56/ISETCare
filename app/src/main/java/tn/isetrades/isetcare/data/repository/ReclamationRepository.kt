package tn.isetrades.isetcare.data.repository

import tn.isetrades.isetcare.data.local.AppDatabase
import tn.isetrades.isetcare.data.remote.InterventionRequest
import tn.isetrades.isetcare.data.remote.IsetCareApi
import tn.isetrades.isetcare.data.remote.RealisationRequest
import tn.isetrades.isetcare.data.remote.ReclamationRequest

// CRUD des reclamations : l'api (PostgreSQL) puis mise a jour du cache Room
class ReclamationRepository(db: AppDatabase, private val api: () -> IsetCareApi) {
    private val dao = db.reclamationDao()

    val reclamations = dao.observer()

    suspend fun trouver(id: Long) = dao.trouver(id)

    // GET
    suspend fun rafraichir(): Resultat<Unit> = when (val r = appel { api().reclamations() }) {
        is Resultat.Succes -> { dao.remplacer(r.data.orEmpty()); Resultat.Succes(Unit) }
        is Resultat.Erreur -> r
    }

    // POST
    suspend fun creer(req: ReclamationRequest): Resultat<Unit> = when (val r = appel { api().creer(req) }) {
        is Resultat.Succes -> { r.data?.let { dao.enregistrer(it) }; Resultat.Succes(Unit) }
        is Resultat.Erreur -> r
    }

    // PUT
    suspend fun modifier(id: Long, req: ReclamationRequest): Resultat<Unit> = when (val r = appel { api().modifier(id, req) }) {
        is Resultat.Succes -> { r.data?.let { dao.enregistrer(it) }; Resultat.Succes(Unit) }
        is Resultat.Erreur -> r
    }

    // DELETE
    suspend fun supprimer(id: Long): Resultat<Unit> = when (val r = appel { api().supprimer(id) }) {
        is Resultat.Succes -> { dao.supprimer(id); Resultat.Succes(Unit) }
        is Resultat.Erreur -> r
    }
}

class EquipementRepository(db: AppDatabase, private val api: () -> IsetCareApi) {
    private val dao = db.equipementDao()

    val equipements = dao.observer()

    suspend fun rafraichir(): Resultat<Unit> = when (val r = appel { api().equipements() }) {
        is Resultat.Succes -> { dao.remplacer(r.data.orEmpty()); Resultat.Succes(Unit) }
        is Resultat.Erreur -> r
    }
}

// partie technicien : interventions et maintenances preventives
class TechnicienRepository(db: AppDatabase, private val api: () -> IsetCareApi) {
    private val interventionDao = db.interventionDao()
    private val maintenanceDao = db.maintenanceDao()

    val interventions = interventionDao.observer()
    val maintenances = maintenanceDao.observer()

    suspend fun rafraichirInterventions(): Resultat<Unit> = when (val r = appel { api().interventions() }) {
        is Resultat.Succes -> { interventionDao.remplacer(r.data.orEmpty()); Resultat.Succes(Unit) }
        is Resultat.Erreur -> r
    }

    suspend fun rafraichirMaintenances(): Resultat<Unit> = when (val r = appel { api().maintenances() }) {
        is Resultat.Succes -> { maintenanceDao.remplacer(r.data.orEmpty()); Resultat.Succes(Unit) }
        is Resultat.Erreur -> r
    }

    // POST puis on recharge la liste
    suspend fun ajouterIntervention(req: InterventionRequest): Resultat<Unit> = when (val r = appel { api().ajouterIntervention(req) }) {
        is Resultat.Succes -> rafraichirInterventions()
        is Resultat.Erreur -> r
    }

    // PUT puis on recharge la liste
    suspend fun realiser(id: Long, rapport: String): Resultat<Unit> = when (val r = appel { api().realiser(id, RealisationRequest(rapport)) }) {
        is Resultat.Succes -> rafraichirMaintenances()
        is Resultat.Erreur -> r
    }
}
