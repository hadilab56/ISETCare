package tn.isetrades.isetcare.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import tn.isetrades.isetcare.data.repository.AuthRepository
import tn.isetrades.isetcare.data.repository.EquipementRepository
import tn.isetrades.isetcare.data.repository.MaintenanceRepository
import tn.isetrades.isetcare.data.repository.NotificationRepository
import tn.isetrades.isetcare.data.repository.ReclamationRepository
import tn.isetrades.isetcare.data.repository.Resultat
import tn.isetrades.isetcare.data.repository.UtilisateurRepository
import tn.isetrades.isetcare.model.Equipement
import tn.isetrades.isetcare.model.EtatEquipement
import tn.isetrades.isetcare.model.MaintenancePreventive
import tn.isetrades.isetcare.model.NotificationItem
import tn.isetrades.isetcare.model.Priorite
import tn.isetrades.isetcare.model.Reclamation
import tn.isetrades.isetcare.model.Role
import tn.isetrades.isetcare.model.StatutReclamation
import tn.isetrades.isetcare.model.Utilisateur

// =====================================================================================
// Accueil : indicateurs calculés selon le rôle + parc filtré (recherche + état)
// =====================================================================================

data class Indicateur(val valeur: String, val libelle: String)

data class HomeUi(
    val utilisateur: Utilisateur,
    val indicateurs: List<Indicateur>,
    val equipements: List<Equipement>,
    val filtreEtat: EtatEquipement?
)

class HomeViewModel(
    auth: AuthRepository,
    private val equipements: EquipementRepository,
    private val reclamations: ReclamationRepository,
    private val utilisateurs: UtilisateurRepository
) : BaseViewModel() {

    private val recherche = MutableStateFlow("")
    private val filtreEtat = MutableStateFlow<EtatEquipement?>(null)

    val ui: LiveData<HomeUi?> = combine(
        auth.utilisateurConnecte, equipements.observerTous(), reclamations.observerToutes(),
        recherche, filtreEtat
    ) { user, eqs, recs, q, etat ->
        if (user == null) return@combine null
        HomeUi(user, indicateurs(user, eqs, recs), filtrer(eqs, q, etat), etat)
    }.asLiveData()

    fun rechercher(texte: String) { recherche.value = texte }
    fun filtrerEtat(etat: EtatEquipement?) { filtreEtat.value = etat }

    fun rafraichir() = synchroniser(
        { equipements.rafraichir() }, { reclamations.rafraichir() }, { utilisateurs.rafraichir() }
    )

    /** Recherche plein texte (code, nom, type, marque, modèle, salle) + filtre par état. */
    private fun filtrer(eqs: List<Equipement>, q: String, etat: EtatEquipement?): List<Equipement> {
        val texte = q.trim().lowercase()
        return eqs.filter { e ->
            (etat == null || e.etat == etat) &&
                (texte.isEmpty() || listOf(e.code, e.nom, e.type, e.marque, e.modele, e.salle)
                    .any { it.orEmpty().lowercase().contains(texte) })
        }
    }

    /** Indicateurs métier calculés : disponibilité du parc, délai moyen de résolution… */
    private fun indicateurs(u: Utilisateur, eqs: List<Equipement>, recs: List<Reclamation>): List<Indicateur> {
        val ouvertes = recs.count { it.statut != StatutReclamation.RESOLU }
        return if (u.role == Role.ADMINISTRATEUR) {
            val enService = eqs.count { it.etat == EtatEquipement.FONCTIONNEL }
            val dispo = if (eqs.isEmpty()) 0 else enService * 100 / eqs.size
            listOf(
                Indicateur("$dispo %", "Parc disponible"),
                Indicateur("${eqs.size - enService}", "En panne / maint."),
                Indicateur("$ouvertes", "Réclam. ouvertes")
            )
        } else {
            val resolues = recs.filter { it.statut == StatutReclamation.RESOLU && it.dateResolution > it.dateCreation }
            val delai = if (resolues.isEmpty()) "—"
                else "${resolues.map { (it.dateResolution - it.dateCreation) / 3_600_000.0 }.average().toInt()} h"
            listOf(
                Indicateur("${recs.size}", if (u.role == Role.TECHNICIEN) "Missions" else "Réclamations"),
                Indicateur("$ouvertes", "En cours"),
                Indicateur(delai, "Délai moyen")
            )
        }
    }
}

// =====================================================================================
// Suivi des réclamations : filtres dynamiques par statut et tri par priorité
// =====================================================================================

data class LigneReclamation(val reclamation: Reclamation, val equipement: Equipement?)

data class SuiviUi(
    val utilisateur: Utilisateur,
    val lignes: List<LigneReclamation>,
    val compteurs: Map<StatutReclamation?, Int>,
    val filtre: StatutReclamation?,
    val triPriorite: Boolean
)

class SuiviViewModel(
    auth: AuthRepository,
    private val reclamations: ReclamationRepository,
    private val equipements: EquipementRepository
) : BaseViewModel() {

    private val filtre = MutableStateFlow<StatutReclamation?>(null)
    private val triPriorite = MutableStateFlow(false)

    val ui: LiveData<SuiviUi?> = combine(
        auth.utilisateurConnecte, reclamations.observerToutes(), equipements.observerTous(), filtre, triPriorite
    ) { user, recs, eqs, f, tri ->
        if (user == null) return@combine null
        val parId = eqs.associateBy { it.id }
        val compteurs = mutableMapOf<StatutReclamation?, Int>(null to recs.size)
        StatutReclamation.values().forEach { s -> compteurs[s] = recs.count { it.statut == s } }
        var liste = recs.filter { f == null || it.statut == f }
        if (tri) liste = liste.sortedWith(
            compareByDescending<Reclamation> { (it.priorite ?: Priorite.MOYENNE).ordinal }
                .thenByDescending { it.dateCreation }
        )
        SuiviUi(user, liste.map { LigneReclamation(it, parId[it.equipementId]) }, compteurs, f, tri)
    }.asLiveData()

    fun filtrer(statut: StatutReclamation?) { filtre.value = statut }
    fun trierParPriorite(actif: Boolean) { triPriorite.value = actif }

    fun rafraichir() = synchroniser({ reclamations.rafraichir() }, { equipements.rafraichir() })
}

// =====================================================================================
// Agenda de maintenance préventive : état calculé (réalisée / en retard / rappel / planifiée)
// =====================================================================================

enum class EtatMaintenance(val label: String, val couleur: Int) {
    REALISEE("Réalisée", 0xFF1B7F6B.toInt()),
    EN_RETARD("En retard", 0xFFD64545.toInt()),
    RAPPEL("Bientôt", 0xFFE08A00.toInt()),
    PLANIFIEE("Planifiée", 0xFF2F6FED.toInt())
}

data class LigneMaintenance(
    val maintenance: MaintenancePreventive,
    val equipement: Equipement?,
    val technicien: Utilisateur?,
    val etat: EtatMaintenance
)

data class AgendaUi(val utilisateur: Utilisateur, val lignes: List<LigneMaintenance>, val enRetard: Int)

class AgendaViewModel(
    auth: AuthRepository,
    private val maintenances: MaintenanceRepository,
    private val equipements: EquipementRepository,
    private val utilisateurs: UtilisateurRepository
) : BaseViewModel() {

    val ui: LiveData<AgendaUi?> = combine(
        auth.utilisateurConnecte, maintenances.observerToutes(), equipements.observerTous(), utilisateurs.observerTous()
    ) { user, mps, eqs, users ->
        if (user == null) return@combine null
        val now = System.currentTimeMillis()
        val eqParId = eqs.associateBy { it.id }
        val userParId = users.associateBy { it.id }
        val lignes = mps.map { m ->
            LigneMaintenance(m, eqParId[m.equipementId], userParId[m.technicienId], etat(m, now))
        }.sortedWith(compareBy<LigneMaintenance> { it.etat == EtatMaintenance.REALISEE }.thenBy { it.maintenance.datePlanifiee })
        AgendaUi(user, lignes, lignes.count { it.etat == EtatMaintenance.EN_RETARD })
    }.asLiveData()

    private fun etat(m: MaintenancePreventive, now: Long): EtatMaintenance = when {
        m.realisee() -> EtatMaintenance.REALISEE
        m.datePlanifiee < now -> EtatMaintenance.EN_RETARD
        m.datePlanifiee - now <= m.rappelAvantJours * JOUR -> EtatMaintenance.RAPPEL
        else -> EtatMaintenance.PLANIFIEE
    }

    fun rafraichir() = synchroniser(
        { maintenances.rafraichir() }, { equipements.rafraichir() }, { utilisateurs.rafraichir() }
    )

    fun realiser(id: Long, rapport: String) = executer(
        { maintenances.realiser(id, rapport.ifBlank { "Maintenance réalisée." }) },
        "Maintenance enregistrée. La suivante est planifiée."
    )

    companion object {
        private const val JOUR = 24L * 60 * 60 * 1000
    }
}

// =====================================================================================
// Scan QR Code
// =====================================================================================

class ScanViewModel(private val equipements: EquipementRepository) : BaseViewModel() {

    private val _trouve = MutableLiveData<Event<Equipement>>()
    val trouve: LiveData<Event<Equipement>> = _trouve

    private val _statut = MutableLiveData<String>()
    val statut: LiveData<String> = _statut

    /** Recherche locale (Room) ; si absent, synchronise le parc puis réessaie. */
    fun chercher(code: String, ouvrir: Boolean) {
        val c = code.trim()
        if (c.isEmpty()) {
            _message.value = Event("Saisissez ou scannez un code.")
            return
        }
        viewModelScope.launch {
            var e = equipements.trouverParCode(c)
            if (e == null) {
                _chargement.value = true
                val r = equipements.rafraichir()
                _chargement.value = false
                if (r is Resultat.Erreur) _message.value = Event(r.message)
                e = equipements.trouverParCode(c)
            }
            _statut.value = if (e != null) "${e.code} reconnu" else "QR Code inconnu : $c"
            if (e == null && ouvrir) _message.value = Event("Équipement introuvable.")
            if (e != null && ouvrir) _trouve.value = Event(e)
        }
    }
}

// =====================================================================================
// Notifications
// =====================================================================================

class NotificationsViewModel(private val notifications: NotificationRepository) : BaseViewModel() {

    val liste: LiveData<List<NotificationItem>> = notifications.observerToutes().asLiveData()
    val nonLues: LiveData<Int> = notifications.observerNonLues().asLiveData()

    fun rafraichir() = synchroniser({ notifications.rafraichir() })

    fun marquerLue(id: Long) {
        viewModelScope.launch { notifications.marquerLue(id) }
    }

    fun supprimer(id: Long) = executer({ notifications.supprimer(id) }, "Notification supprimée.")
}
