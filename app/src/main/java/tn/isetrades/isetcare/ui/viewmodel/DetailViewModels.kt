package tn.isetrades.isetcare.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import tn.isetrades.isetcare.ai.ReplacementAdvisor
import tn.isetrades.isetcare.data.repository.AuthRepository
import tn.isetrades.isetcare.data.repository.EquipementRepository
import tn.isetrades.isetcare.data.repository.ReclamationRepository
import tn.isetrades.isetcare.data.repository.Resultat
import tn.isetrades.isetcare.data.repository.UtilisateurRepository
import tn.isetrades.isetcare.model.AnalyseIA
import tn.isetrades.isetcare.model.Equipement
import tn.isetrades.isetcare.model.EvaluationRemplacement
import tn.isetrades.isetcare.model.Intervention
import tn.isetrades.isetcare.model.Priorite
import tn.isetrades.isetcare.model.Reclamation
import tn.isetrades.isetcare.model.Role
import tn.isetrades.isetcare.model.StatutReclamation
import tn.isetrades.isetcare.model.Utilisateur

// =====================================================================================
// Fiche équipement : historique + aide à la décision Réparer / Surveiller / Remplacer
// =====================================================================================

data class EquipementUi(
    val utilisateur: Utilisateur,
    val equipement: Equipement,
    val evaluation: EvaluationRemplacement,
    val dernieresReclamations: List<Reclamation>,
    val peutSignaler: Boolean
)

class EquipementViewModel(
    private val equipementId: Long,
    auth: AuthRepository,
    private val equipements: EquipementRepository,
    private val reclamations: ReclamationRepository
) : BaseViewModel() {

    val ui: LiveData<EquipementUi?> = combine(
        auth.utilisateurConnecte,
        equipements.observer(equipementId),
        reclamations.observerParEquipement(equipementId),
        reclamations.observerInterventionsEquipement(equipementId)
    ) { user, e, recs, ints ->
        if (user == null || e == null) return@combine null
        EquipementUi(user, e, evaluer(e, recs, ints), recs.take(5), user.role?.isDemandeur == true)
    }.asLiveData()

    /** Règle métier : pannes sur 12 mois et coût cumulé comparé au coût de remplacement. */
    private fun evaluer(e: Equipement, recs: List<Reclamation>, ints: List<Intervention>): EvaluationRemplacement {
        val ilYaUnAn = System.currentTimeMillis() - 365L * 24 * 60 * 60 * 1000
        return ReplacementAdvisor.evaluer(
            recs.count { it.dateCreation >= ilYaUnAn },
            ints.size,
            ints.sumOf { it.cout },
            e.coutAcquisition
        )
    }

    fun rafraichir() = synchroniser({ equipements.rafraichir() }, { reclamations.rafraichir() })
}

// =====================================================================================
// Détail d'une réclamation : suivi, affectation (admin), modification / suppression (déclarant)
// =====================================================================================

data class ReclamationUi(
    val utilisateur: Utilisateur,
    val reclamation: Reclamation,
    val equipement: Equipement?,
    val technicien: Utilisateur?,
    val demandeur: Utilisateur?,
    val interventions: List<Intervention>,
    val peutAffecter: Boolean,
    val peutIntervenir: Boolean,
    val peutModifier: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReclamationViewModel(
    private val reclamationId: Long,
    auth: AuthRepository,
    private val reclamations: ReclamationRepository,
    private val equipements: EquipementRepository,
    private val utilisateurs: UtilisateurRepository
) : BaseViewModel() {

    private val reclamation = reclamations.observer(reclamationId)

    /** Équipement de la réclamation (change si la réclamation est rechargée). */
    private val equipement = reclamation.flatMapLatest { r ->
        if (r == null) flowOf(null) else equipements.observer(r.equipementId)
    }

    val ui: LiveData<ReclamationUi?> = combine(
        auth.utilisateurConnecte, reclamation, equipement,
        utilisateurs.observerTous(), reclamations.observerInterventions(reclamationId)
    ) { user, r, e, users, ints ->
        if (user == null || r == null) return@combine null
        val parId = users.associateBy { it.id }
        val ouverte = r.statut != StatutReclamation.RESOLU
        ReclamationUi(
            utilisateur = user, reclamation = r, equipement = e,
            technicien = parId[r.technicienId], demandeur = parId[r.demandeurId], interventions = ints,
            peutAffecter = ouverte && user.role == Role.ADMINISTRATEUR,
            peutIntervenir = ouverte && user.role == Role.TECHNICIEN && r.technicienId == user.id,
            // Règle métier : modifiable / supprimable seulement tant qu'elle n'est pas prise en charge
            peutModifier = r.statut == StatutReclamation.NOUVEAU &&
                (user.role == Role.ADMINISTRATEUR || (user.role?.isDemandeur == true && r.demandeurId == user.id))
        )
    }.asLiveData()

    val techniciens: LiveData<List<Utilisateur>> = utilisateurs.observerTechniciens().asLiveData()

    private val _fermer = MutableLiveData<Event<Unit>>()
    val fermer: LiveData<Event<Unit>> = _fermer

    fun rafraichir() = synchroniser({ reclamations.rafraichirUne(reclamationId) }, { utilisateurs.rafraichir() })

    fun affecter(technicienId: Long) =
        executer({ reclamations.affecter(reclamationId, technicienId) }, "Technicien affecté et notifié.")

    fun modifier(description: String, priorite: Priorite?) {
        if (description.trim().length < 10) {
            _message.value = Event("Décrivez la panne en au moins 10 caractères.")
            return
        }
        executer({ reclamations.modifier(reclamationId, description, null, priorite) }, "Réclamation modifiée.")
    }

    fun supprimer() = executer({ reclamations.supprimer(reclamationId) }, "Réclamation supprimée.") {
        _fermer.value = Event(Unit)
    }
}

// =====================================================================================
// Signaler une panne : analyse IA puis création
// =====================================================================================

class SignalerViewModel(
    equipementId: Long,
    private val equipements: EquipementRepository,
    private val reclamations: ReclamationRepository
) : BaseViewModel() {

    val equipement: LiveData<Equipement?> = equipements.observer(equipementId).asLiveData()

    private val _suggestion = MutableLiveData<Event<AnalyseIA>>()
    val suggestion: LiveData<Event<AnalyseIA>> = _suggestion

    private val _creee = MutableLiveData<Event<Reclamation>>()
    val creee: LiveData<Event<Reclamation>> = _creee

    /** Texte du bouton pendant une opération (null = libre). */
    private val _occupe = MutableLiveData<String?>(null)
    val occupe: LiveData<String?> = _occupe

    private var photoUri: String? = null
    fun choisirPhoto(uri: String?) { photoUri = uri }

    /** Validation de la description puis analyse IA (serveur, ou hors ligne). */
    fun analyser(description: String): Boolean {
        val e = equipement.value ?: return false
        if (description.trim().length < 10) return false
        _occupe.value = "Analyse IA en cours…"
        viewModelScope.launch {
            val a = reclamations.analyser(e.id, description.trim())
            _occupe.value = null
            _suggestion.value = Event(a)
        }
        return true
    }

    fun envoyer(description: String, choix: AnalyseIA) {
        val e = equipement.value ?: return
        _occupe.value = "Envoi…"
        viewModelScope.launch {
            when (val r = reclamations.creer(e.id, description, photoUri, choix)) {
                is Resultat.Succes -> _creee.value = Event(r.donnees)
                is Resultat.Erreur -> _message.value = Event(r.message)
            }
            _occupe.value = null
        }
    }
}

// =====================================================================================
// Saisie d'une intervention (technicien)
// =====================================================================================

data class InterventionUi(val reclamation: Reclamation, val equipement: Equipement?)

@OptIn(ExperimentalCoroutinesApi::class)
class InterventionViewModel(
    private val reclamationId: Long,
    private val reclamations: ReclamationRepository,
    private val equipements: EquipementRepository
) : BaseViewModel() {

    val ui: LiveData<InterventionUi?> = reclamations.observer(reclamationId).flatMapLatest { r ->
        if (r == null) flowOf(null) else equipements.observer(r.equipementId).map { InterventionUi(r, it) }
    }.asLiveData()

    private val _termine = MutableLiveData<Event<Unit>>()
    val termine: LiveData<Event<Unit>> = _termine

    /** Validations métier : diagnostic et action obligatoires, coût positif. */
    fun enregistrer(diagnostic: String, action: String, coutTexte: String, resolu: Boolean, debut: Long): Map<String, String> {
        val erreurs = mutableMapOf<String, String>()
        if (diagnostic.isBlank()) erreurs["diagnostic"] = "Diagnostic obligatoire."
        if (action.isBlank()) erreurs["action"] = "Action obligatoire."
        val cout = if (coutTexte.isBlank()) 0.0 else coutTexte.replace(',', '.').toDoubleOrNull()
        if (cout == null || cout < 0) erreurs["cout"] = "Coût invalide."
        if (erreurs.isNotEmpty()) return erreurs

        executer(
            { reclamations.enregistrerIntervention(reclamationId, diagnostic, action, cout!!, resolu, debut) },
            if (resolu) "Intervention enregistrée : réclamation résolue." else "Intervention enregistrée."
        ) { _termine.value = Event(Unit) }
        return erreurs
    }
}
