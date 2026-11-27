package tn.isetrades.isetcare.ui.viewmodel

import android.util.Patterns
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import tn.isetrades.isetcare.data.repository.AuthRepository
import tn.isetrades.isetcare.data.repository.Resultat
import tn.isetrades.isetcare.model.Utilisateur

/** État de l'écran de connexion / inscription. */
sealed class AuthEtat {
    object Repos : AuthEtat()
    object Chargement : AuthEtat()
    data class Erreur(val message: String) : AuthEtat()
}

/**
 * AuthViewModel : connexion, inscription, déconnexion et session.
 * MainActivity et LoginActivity observent [authenticatedUser] pour décider de l'écran à afficher.
 */
class AuthViewModel(private val repo: AuthRepository) : ViewModel() {

    /** Utilisateur connecté (lu dans Room) ; null = pas de session. */
    val authenticatedUser: LiveData<Utilisateur?> = repo.utilisateurConnecte.asLiveData()

    private val _etat = MutableLiveData<AuthEtat>(AuthEtat.Repos)
    val etat: LiveData<AuthEtat> = _etat

    /** Erreurs de saisie de l'inscription, par champ (clé = nom du champ). */
    private val _erreursChamps = MutableLiveData<Map<String, String>>(emptyMap())
    val erreursChamps: LiveData<Map<String, String>> = _erreursChamps

    fun serverUrl(): String = repo.serverUrl()

    fun login(email: String, motDePasse: String, serverUrl: String) {
        if (email.isBlank() || motDePasse.isEmpty()) {
            _etat.value = AuthEtat.Erreur("Saisissez votre adresse e-mail et votre mot de passe.")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            _etat.value = AuthEtat.Erreur("Adresse e-mail invalide.")
            return
        }
        repo.setServerUrl(serverUrl)
        _etat.value = AuthEtat.Chargement
        viewModelScope.launch {
            _etat.value = when (val r = repo.login(email, motDePasse)) {
                is Resultat.Succes -> AuthEtat.Repos   // authenticatedUser change -> navigation
                is Resultat.Erreur -> AuthEtat.Erreur(
                    if (r.code == 401) "Adresse e-mail ou mot de passe incorrect." else r.message
                )
            }
        }
    }

    /** Validations propres au domaine avant l'envoi au serveur. */
    fun register(
        prenom: String, nom: String, email: String, motDePasse: String,
        confirmation: String, departement: String, fonction: String
    ) {
        val erreurs = mutableMapOf<String, String>()
        if (prenom.isBlank()) erreurs[CHAMP_PRENOM] = "Prénom obligatoire."
        if (nom.isBlank()) erreurs[CHAMP_NOM] = "Nom obligatoire."
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) erreurs[CHAMP_EMAIL] = "Adresse e-mail invalide."
        if (motDePasse.length < 8) erreurs[CHAMP_MDP] = "8 caractères minimum."
        else if (!motDePasse.any { it.isDigit() } || !motDePasse.any { it.isLetter() })
            erreurs[CHAMP_MDP] = "Le mot de passe doit contenir des lettres et des chiffres."
        if (confirmation != motDePasse) erreurs[CHAMP_CONFIRMATION] = "Les mots de passe ne correspondent pas."
        _erreursChamps.value = erreurs
        if (erreurs.isNotEmpty()) return

        _etat.value = AuthEtat.Chargement
        viewModelScope.launch {
            _etat.value = when (val r = repo.register(prenom, nom, email, motDePasse, departement, fonction)) {
                is Resultat.Succes -> AuthEtat.Repos
                is Resultat.Erreur -> AuthEtat.Erreur(r.message)
            }
        }
    }

    fun logout() {
        viewModelScope.launch { repo.logout() }
    }

    companion object {
        const val CHAMP_PRENOM = "prenom"
        const val CHAMP_NOM = "nom"
        const val CHAMP_EMAIL = "email"
        const val CHAMP_MDP = "mdp"
        const val CHAMP_CONFIRMATION = "confirmation"
    }
}
