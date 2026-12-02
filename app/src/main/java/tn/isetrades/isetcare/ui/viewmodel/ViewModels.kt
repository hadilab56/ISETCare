package tn.isetrades.isetcare.ui.viewmodel

import android.util.Patterns
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import tn.isetrades.isetcare.IsetCareApp
import tn.isetrades.isetcare.data.local.ReclamationEntity
import tn.isetrades.isetcare.data.remote.InterventionRequest
import tn.isetrades.isetcare.data.remote.ReclamationRequest
import tn.isetrades.isetcare.data.repository.AuthRepository
import tn.isetrades.isetcare.data.repository.EquipementRepository
import tn.isetrades.isetcare.data.repository.ReclamationRepository
import tn.isetrades.isetcare.data.repository.Resultat
import tn.isetrades.isetcare.data.repository.TechnicienRepository

// etat d'un ecran : chargement + message d'erreur
data class Etat(val chargement: Boolean = false, val erreur: String? = null)

// ------------------------------------------------------------------ connexion / inscription
class AuthViewModel(private val repo: AuthRepository) : ViewModel() {

    val authenticatedUser = repo.utilisateur.asLiveData()

    private val _etat = MutableLiveData(Etat())
    val etat: LiveData<Etat> = _etat

    fun serverUrl() = repo.serverUrl()

    fun login(email: String, motDePasse: String, serveur: String) {
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) return erreur("Adresse e-mail invalide.")
        if (motDePasse.isEmpty()) return erreur("Saisissez votre mot de passe.")
        repo.setServerUrl(serveur)
        lancer { repo.login(email, motDePasse) }
    }

    fun register(prenom: String, nom: String, email: String, motDePasse: String, confirmation: String, fonction: String) {
        if (prenom.isBlank() || nom.isBlank()) return erreur("Prénom et nom obligatoires.")
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) return erreur("Adresse e-mail invalide.")
        if (motDePasse.length < 8 || motDePasse.none { it.isDigit() } || motDePasse.none { it.isLetter() })
            return erreur("Mot de passe : 8 caractères minimum, avec lettres et chiffres.")
        if (motDePasse != confirmation) return erreur("Les mots de passe ne correspondent pas.")
        lancer { repo.register(prenom, nom, email, motDePasse, fonction) }
    }

    fun logout() {
        viewModelScope.launch { repo.logout() }
    }

    private fun erreur(message: String) {
        _etat.value = Etat(erreur = message)
    }

    private fun lancer(action: suspend () -> Resultat<Unit>) {
        _etat.value = Etat(chargement = true)
        viewModelScope.launch {
            _etat.value = when (val r = action()) {
                is Resultat.Succes -> Etat()
                is Resultat.Erreur -> Etat(erreur = r.message)
            }
        }
    }
}

// ------------------------------------------------------------------ liste des reclamations
class ReclamationsViewModel(
    private val reclamations: ReclamationRepository,
    private val equipements: EquipementRepository,
    private val technicien: TechnicienRepository,
    private val auth: AuthRepository
) : ViewModel() {

    // historique affiche dans le detail d'une reclamation
    val interventions = technicien.interventions.asLiveData()

    private val filtre = MutableStateFlow<String?>(null)   // null = tous les statuts
    private val recherche = MutableStateFlow("")

    // liste filtree (statut + recherche) - mise a jour automatique quand Room change
    val liste: LiveData<List<ReclamationEntity>> =
        combine(reclamations.reclamations, filtre, recherche) { liste, f, q ->
            liste.filter { (f == null || it.statut == f) && (q.isBlank() || it.description.orEmpty().contains(q, true)) }
        }.asLiveData()

    // compteurs par statut
    val compteurs: LiveData<Map<String, Int>> =
        reclamations.reclamations.combine(filtre) { liste, _ ->
            liste.groupingBy { it.statut ?: "" }.eachCount() + ("TOUS" to liste.size)
        }.asLiveData()

    private val _etat = MutableLiveData(Etat())
    val etat: LiveData<Etat> = _etat

    fun filtrer(statut: String?) { filtre.value = statut }
    fun rechercher(texte: String) { recherche.value = texte }

    fun rafraichir() = executer {
        equipements.rafraichir()
        technicien.rafraichirInterventions()
        reclamations.rafraichir()
    }

    fun supprimer(id: Long) = executer { reclamations.supprimer(id) }

    private fun executer(action: suspend () -> Resultat<Unit>) {
        _etat.value = Etat(chargement = true)
        viewModelScope.launch {
            val r = action()
            // jeton expire -> deconnexion (l'ecran revient a la connexion)
            if (r is Resultat.Erreur && r.code == 401) auth.logout()
            _etat.value = when (r) {
                is Resultat.Succes -> Etat()
                is Resultat.Erreur -> Etat(erreur = r.message)
            }
        }
    }
}

// ------------------------------------------------------------------ formulaire (creer / modifier)
class FormViewModel(
    private val reclamations: ReclamationRepository,
    equipements: EquipementRepository
) : ViewModel() {

    val equipements = equipements.equipements.asLiveData()

    private val _reclamation = MutableLiveData<ReclamationEntity?>()
    val reclamation: LiveData<ReclamationEntity?> = _reclamation

    private val _etat = MutableLiveData(Etat())
    val etat: LiveData<Etat> = _etat

    private val _termine = MutableLiveData(false)
    val termine: LiveData<Boolean> = _termine

    fun charger(id: Long) {
        if (id > 0) viewModelScope.launch { _reclamation.value = reclamations.trouver(id) }
    }

    // qr code scanne (ISETCARE:<reference> ou la reference seule) -> position de l'equipement dans la liste
    fun positionDuQr(contenu: String): Int {
        val code = contenu.trim()
        val reference = code.removePrefix("ISETCARE:").trim()
        return equipements.value.orEmpty().indexOfFirst {
            it.inventaire.equals(code, true) || it.code.equals(reference, true)
        }
    }

    fun enregistrer(id: Long, equipementId: Long?, description: String, categorie: String, priorite: String) {
        if (equipementId == null) return run { _etat.value = Etat(erreur = "Choisissez un équipement.") }
        if (description.trim().length < 10) return run { _etat.value = Etat(erreur = "Décrivez la panne (10 caractères minimum).") }
        val req = ReclamationRequest(equipementId, description.trim(), categorie, priorite)
        _etat.value = Etat(chargement = true)
        viewModelScope.launch {
            val r = if (id > 0) reclamations.modifier(id, req) else reclamations.creer(req)
            when (r) {
                is Resultat.Succes -> { _etat.value = Etat(); _termine.value = true }
                is Resultat.Erreur -> _etat.value = Etat(erreur = r.message)
            }
        }
    }
}

// ------------------------------------------------------------------ technicien : saisir une intervention
class InterventionViewModel(private val technicien: TechnicienRepository) : ViewModel() {

    private val _etat = MutableLiveData(Etat())
    val etat: LiveData<Etat> = _etat

    private val _termine = MutableLiveData(false)
    val termine: LiveData<Boolean> = _termine

    fun enregistrer(reclamationId: Long, diagnostic: String, action: String, cout: String, resolu: Boolean) {
        if (diagnostic.isBlank()) return run { _etat.value = Etat(erreur = "Le diagnostic est obligatoire.") }
        val montant = if (cout.isBlank()) 0.0 else cout.replace(',', '.').toDoubleOrNull()
        if (montant == null || montant < 0) return run { _etat.value = Etat(erreur = "Coût invalide.") }
        val req = InterventionRequest(reclamationId, diagnostic.trim(), action.trim(), montant, resolu, System.currentTimeMillis())
        _etat.value = Etat(chargement = true)
        viewModelScope.launch {
            when (val r = technicien.ajouterIntervention(req)) {
                is Resultat.Succes -> { _etat.value = Etat(); _termine.value = true }
                is Resultat.Erreur -> _etat.value = Etat(erreur = r.message)
            }
        }
    }
}

// ------------------------------------------------------------------ technicien : maintenances preventives
class MaintenancesViewModel(
    private val technicien: TechnicienRepository,
    equipements: EquipementRepository
) : ViewModel() {

    val liste = technicien.maintenances.asLiveData()
    val equipements = equipements.equipements.asLiveData()

    private val _etat = MutableLiveData(Etat())
    val etat: LiveData<Etat> = _etat

    fun rafraichir() = executer { technicien.rafraichirMaintenances() }

    fun realiser(id: Long, rapport: String) =
        executer { technicien.realiser(id, rapport.trim().ifEmpty { "Maintenance réalisée." }) }

    private fun executer(action: suspend () -> Resultat<Unit>) {
        _etat.value = Etat(chargement = true)
        viewModelScope.launch {
            _etat.value = when (val r = action()) {
                is Resultat.Succes -> Etat()
                is Resultat.Erreur -> Etat(erreur = r.message)
            }
        }
    }
}

// ------------------------------------------------------------------ fabrique
class ViewModelFactory(private val app: IsetCareApp) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
        AuthViewModel::class.java -> AuthViewModel(app.auth)
        ReclamationsViewModel::class.java -> ReclamationsViewModel(app.reclamations, app.equipements, app.technicien, app.auth)
        FormViewModel::class.java -> FormViewModel(app.reclamations, app.equipements)
        InterventionViewModel::class.java -> InterventionViewModel(app.technicien)
        MaintenancesViewModel::class.java -> MaintenancesViewModel(app.technicien, app.equipements)
        else -> throw IllegalArgumentException(modelClass.name)
    } as T
}
