package tn.isetrades.isetcare.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// utilisateur connecte : le jeton JWT est garde ici (session)
@Entity(tableName = "utilisateur")
data class UserEntity(
    @PrimaryKey val id: Long,
    val nom: String,
    val email: String,
    val role: String,
    val token: String
) {
    val estDeclarant get() = role == "PROFESSEUR" || role == "PERSONNEL"
    val estTechnicien get() = role == "TECHNICIEN"
}

// meme format que l'API (/api/mobile/equipements)
@Entity(tableName = "equipements")
data class EquipementEntity(
    @PrimaryKey val id: Long = 0,
    val code: String? = null,
    val nom: String? = null,
    val inventaire: String? = null,   // contenu du qr code (ISETCARE:<reference>)
    val salle: String? = null,
    val etat: String? = null
) {
    override fun toString() = "$code - $nom (${salle ?: "?"})"   // affiche dans la liste deroulante
}

// meme format que l'API (/api/mobile/reclamations)
@Entity(tableName = "reclamations")
data class ReclamationEntity(
    @PrimaryKey val id: Long = 0,
    val numero: String? = null,
    val equipementId: Long = 0,
    val demandeurId: Long = 0,
    val description: String? = null,
    val categorie: String? = null,
    val priorite: String? = null,   // FAIBLE, MOYENNE, ELEVEE
    val statut: String? = null,     // NOUVEAU, EN_COURS, RESOLU
    val dateCreation: Long = 0
)

// meme format que l'API (/api/mobile/interventions)
@Entity(tableName = "interventions")
data class InterventionEntity(
    @PrimaryKey val id: Long = 0,
    val reclamationId: Long = 0,
    val technicienId: Long = 0,
    val diagnostic: String? = null,
    val action: String? = null,
    val dateDebut: Long = 0,
    val resolu: Boolean = false,
    val cout: Double = 0.0
)

// meme format que l'API (/api/mobile/maintenances)
@Entity(tableName = "maintenances")
data class MaintenanceEntity(
    @PrimaryKey val id: Long = 0,
    val equipementId: Long = 0,
    val titre: String? = null,
    val datePlanifiee: Long = 0,
    val dateRealisation: Long = 0,   // 0 = pas encore faite
    val rapport: String? = null
) {
    val realisee get() = dateRealisation > 0
}
