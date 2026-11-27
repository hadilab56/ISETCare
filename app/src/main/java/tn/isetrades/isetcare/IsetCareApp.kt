package tn.isetrades.isetcare

import android.app.Application
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import tn.isetrades.isetcare.data.local.AppDatabase
import tn.isetrades.isetcare.data.repository.ApiContexte
import tn.isetrades.isetcare.data.repository.AuthRepository
import tn.isetrades.isetcare.data.repository.EquipementRepository
import tn.isetrades.isetcare.data.repository.MaintenanceRepository
import tn.isetrades.isetcare.data.repository.NotificationRepository
import tn.isetrades.isetcare.data.repository.ReclamationRepository
import tn.isetrades.isetcare.data.repository.UtilisateurRepository

/**
 * Conteneur de dépendances (injection manuelle) : une seule base Room et une seule
 * instance de chaque Repository pour toute l'application. Les ViewModels les reçoivent
 * par leur constructeur via [tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory].
 */
class AppContainer(context: Context) {
    private val db = AppDatabase.creer(context)
    private val prefs = context.getSharedPreferences("isetcare", Context.MODE_PRIVATE)

    val authRepository = AuthRepository(db, prefs)

    /** Un 401 sur n'importe quel appel ferme la session (jeton expiré). */
    private val ctx = ApiContexte(
        api = { authRepository.api() },
        surNonAutorise = { authRepository.logout() }
    )

    val utilisateurRepository = UtilisateurRepository(db, ctx)
    val equipementRepository = EquipementRepository(db, ctx)
    val reclamationRepository = ReclamationRepository(db, ctx, equipementRepository)
    val maintenanceRepository = MaintenanceRepository(db, ctx)
    val notificationRepository = NotificationRepository(db, ctx)
}

class IsetCareApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Le jeton enregistré dans Room est rechargé avant le premier appel réseau.
        runBlocking(Dispatchers.IO) { container.authRepository.restaurerSession() }
    }
}
