package tn.isetrades.isetcare.ui.viewmodel

import android.content.Context
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import tn.isetrades.isetcare.AppContainer
import tn.isetrades.isetcare.IsetCareApp

/**
 * Fabrique des ViewModels : leur fournit les Repositories dont ils ont besoin
 * (injection par constructeur). [id] = équipement ou réclamation affiché(e) par l'écran.
 */
class ViewModelFactory(
    private val c: AppContainer,
    private val id: Long = 0L
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
        AuthViewModel::class.java -> AuthViewModel(c.authRepository)
        HomeViewModel::class.java -> HomeViewModel(
            c.authRepository, c.equipementRepository, c.reclamationRepository, c.utilisateurRepository
        )
        SuiviViewModel::class.java -> SuiviViewModel(
            c.authRepository, c.reclamationRepository, c.equipementRepository
        )
        AgendaViewModel::class.java -> AgendaViewModel(
            c.authRepository, c.maintenanceRepository, c.equipementRepository, c.utilisateurRepository
        )
        ScanViewModel::class.java -> ScanViewModel(c.equipementRepository)
        EquipementViewModel::class.java -> EquipementViewModel(
            id, c.authRepository, c.equipementRepository, c.reclamationRepository
        )
        ReclamationViewModel::class.java -> ReclamationViewModel(
            id, c.authRepository, c.reclamationRepository, c.equipementRepository, c.utilisateurRepository
        )
        SignalerViewModel::class.java -> SignalerViewModel(id, c.equipementRepository, c.reclamationRepository)
        InterventionViewModel::class.java -> InterventionViewModel(id, c.reclamationRepository, c.equipementRepository)
        NotificationsViewModel::class.java -> NotificationsViewModel(c.notificationRepository)
        else -> throw IllegalArgumentException("ViewModel inconnu : ${modelClass.name}")
    } as T

    companion object {
        fun de(context: Context, id: Long = 0L) =
            ViewModelFactory((context.applicationContext as IsetCareApp).container, id)
    }
}

/** Événement à consommer une seule fois (message, navigation), même après une rotation d'écran. */
class Event<out T>(private val contenu: T) {
    private var consomme = false
    fun prendre(): T? = if (consomme) null else contenu.also { consomme = true }
}

/** Observer qui ne réagit qu'aux événements pas encore consommés. */
class EventObserver<T>(private val action: (T) -> Unit) : Observer<Event<T>> {
    override fun onChanged(value: Event<T>) {
        value.prendre()?.let(action)
    }
}
