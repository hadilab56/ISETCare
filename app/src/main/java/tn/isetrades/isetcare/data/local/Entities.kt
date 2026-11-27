package tn.isetrades.isetcare.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Tables Room : copie locale des données du serveur (PostgreSQL).
 * L'interface observe ces tables ; les Repositories les remplissent après chaque appel API.
 * Les énumérations sont stockées par leur nom (String).
 */

/**
 * Utilisateur. La ligne de l'utilisateur connecté porte le jeton JWT (token != null) :
 * c'est elle qui maintient la session au redémarrage de l'application.
 */
@Entity(tableName = "utilisateurs")
data class UserEntity(
    @PrimaryKey val id: Long,
    val nom: String,
    val email: String,
    val role: String,
    val specialite: String?,
    val token: String? = null
)

@Entity(tableName = "equipements", indices = [Index("code")])
data class EquipementEntity(
    @PrimaryKey val id: Long,
    val code: String,
    val nom: String,
    val type: String,
    val marque: String,
    val modele: String,
    val inventaire: String,
    val numeroSerie: String,
    val salle: String,
    val etat: String,
    val dateAcquisition: Long,
    val coutAcquisition: Double
)

@Entity(tableName = "reclamations", indices = [Index("equipementId")])
data class ReclamationEntity(
    @PrimaryKey val id: Long,
    val numero: String,
    val equipementId: Long,
    val demandeurId: Long,
    val description: String,
    val photoUri: String?,
    val canal: String,
    val categorie: String,
    val priorite: String,
    val confiance: Double,
    val statut: String,
    val dateCreation: Long,
    val technicienId: Long,
    val dateAffectation: Long,
    val dateResolution: Long
)

@Entity(tableName = "interventions", indices = [Index("reclamationId"), Index("equipementId")])
data class InterventionEntity(
    @PrimaryKey val id: Long,
    val reclamationId: Long,
    val equipementId: Long,
    val technicienId: Long,
    val diagnostic: String,
    val action: String,
    val dateDebut: Long,
    val dateFin: Long,
    val resolu: Boolean,
    val cout: Double
)

@Entity(tableName = "maintenances")
data class MaintenanceEntity(
    @PrimaryKey val id: Long,
    val equipementId: Long,
    val technicienId: Long,
    val titre: String,
    val datePlanifiee: Long,
    val periodiciteJours: Int,
    val rappelAvantJours: Int,
    val rappelEnvoye: Boolean,
    val dateRealisation: Long,
    val rapport: String?
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: Long,
    val utilisateurId: Long,
    val type: String,
    val message: String,
    val date: Long,
    val reclamationId: Long,
    val equipementId: Long,
    val lu: Boolean
)
