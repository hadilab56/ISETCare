package tn.isetrades.isetcare.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import tn.isetrades.isetcare.data.repository.Resultat

/**
 * Socle commun des ViewModels : indicateur de chargement et messages à afficher (Toast).
 * Les coroutines sont lancées dans viewModelScope : elles s'arrêtent avec l'écran.
 */
abstract class BaseViewModel : ViewModel() {

    protected val _chargement = MutableLiveData(false)
    val chargement: LiveData<Boolean> = _chargement

    protected val _message = MutableLiveData<Event<String>>()
    val message: LiveData<Event<String>> = _message

    /** Lance plusieurs synchronisations API -> Room en parallèle ; affiche la première erreur. */
    protected fun synchroniser(vararg taches: suspend () -> Resultat<Unit>) {
        viewModelScope.launch {
            _chargement.value = true
            val resultats = taches.map { t -> async { t() } }.awaitAll()
            resultats.filterIsInstance<Resultat.Erreur>().firstOrNull()?.let {
                _message.value = Event(it.message)
            }
            _chargement.value = false
        }
    }

    /** Exécute une opération d'écriture (POST / PUT / DELETE) et informe l'utilisateur. */
    protected fun <T> executer(
        operation: suspend () -> Resultat<T>,
        messageSucces: String? = null,
        surSucces: (T) -> Unit = {}
    ) {
        viewModelScope.launch {
            _chargement.value = true
            when (val r = operation()) {
                is Resultat.Succes -> {
                    messageSucces?.let { _message.value = Event(it) }
                    surSucces(r.donnees)
                }
                is Resultat.Erreur -> _message.value = Event(r.message)
            }
            _chargement.value = false
        }
    }
}
