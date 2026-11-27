package tn.isetrades.isetcare.data

import tn.isetrades.isetcare.data.local.EquipementEntity
import tn.isetrades.isetcare.data.local.InterventionEntity
import tn.isetrades.isetcare.data.local.MaintenanceEntity
import tn.isetrades.isetcare.data.local.NotificationEntity
import tn.isetrades.isetcare.data.local.ReclamationEntity
import tn.isetrades.isetcare.data.local.UserEntity
import tn.isetrades.isetcare.model.Equipement
import tn.isetrades.isetcare.model.EtatEquipement
import tn.isetrades.isetcare.model.Intervention
import tn.isetrades.isetcare.model.MaintenancePreventive
import tn.isetrades.isetcare.model.NotificationItem
import tn.isetrades.isetcare.model.Priorite
import tn.isetrades.isetcare.model.Reclamation
import tn.isetrades.isetcare.model.Role
import tn.isetrades.isetcare.model.StatutReclamation
import tn.isetrades.isetcare.model.Utilisateur

/*
 * Conversion entre les objets du serveur / de l'interface (package model)
 * et les tables Room (package data.local).
 */

inline fun <reified E : Enum<E>> enumOu(nom: String?, defaut: E): E =
    enumValues<E>().firstOrNull { it.name == nom } ?: defaut

// ---------------------------------------------------------------- Utilisateur
fun Utilisateur.versEntite(token: String? = null) = UserEntity(
    id = id, nom = nom.orEmpty(), email = email.orEmpty(),
    role = (role ?: Role.PERSONNEL).name, specialite = specialite, token = token
)

fun UserEntity.versModele() = Utilisateur().also {
    it.id = id
    it.nom = nom
    it.email = email
    it.role = enumOu(role, Role.PERSONNEL)
    it.specialite = specialite
}

// ---------------------------------------------------------------- Équipement
fun Equipement.versEntite() = EquipementEntity(
    id = id, code = code.orEmpty(), nom = nom.orEmpty(), type = type.orEmpty(),
    marque = marque.orEmpty(), modele = modele.orEmpty(), inventaire = inventaire.orEmpty(),
    numeroSerie = numeroSerie.orEmpty(), salle = salle.orEmpty(),
    etat = (etat ?: EtatEquipement.FONCTIONNEL).name,
    dateAcquisition = dateAcquisition, coutAcquisition = coutAcquisition
)

fun EquipementEntity.versModele() = Equipement(
    id, code, nom, type, marque, modele, inventaire, numeroSerie, salle, dateAcquisition, coutAcquisition
).also { it.etat = enumOu(etat, EtatEquipement.FONCTIONNEL) }

// ---------------------------------------------------------------- Réclamation
fun Reclamation.versEntite() = ReclamationEntity(
    id = id, numero = numero ?: "#$id", equipementId = equipementId, demandeurId = demandeurId,
    description = description.orEmpty(), photoUri = photoUri, canal = canal ?: "MOBILE",
    categorie = categorie ?: "Non classée", priorite = (priorite ?: Priorite.MOYENNE).name,
    confiance = confiance, statut = (statut ?: StatutReclamation.NOUVEAU).name,
    dateCreation = dateCreation, technicienId = technicienId,
    dateAffectation = dateAffectation, dateResolution = dateResolution
)

fun ReclamationEntity.versModele() = Reclamation().also {
    it.id = id
    it.numero = numero
    it.equipementId = equipementId
    it.demandeurId = demandeurId
    it.description = description
    it.photoUri = photoUri
    it.canal = canal
    it.categorie = categorie
    it.priorite = enumOu(priorite, Priorite.MOYENNE)
    it.confiance = confiance
    it.statut = enumOu(statut, StatutReclamation.NOUVEAU)
    it.dateCreation = dateCreation
    it.technicienId = technicienId
    it.dateAffectation = dateAffectation
    it.dateResolution = dateResolution
}

// ---------------------------------------------------------------- Intervention
fun Intervention.versEntite() = InterventionEntity(
    id = id, reclamationId = reclamationId, equipementId = equipementId, technicienId = technicienId,
    diagnostic = diagnostic.orEmpty(), action = action.orEmpty(), dateDebut = dateDebut,
    dateFin = dateFin, resolu = resolu, cout = cout
)

fun InterventionEntity.versModele() = Intervention().also {
    it.id = id
    it.reclamationId = reclamationId
    it.equipementId = equipementId
    it.technicienId = technicienId
    it.diagnostic = diagnostic
    it.action = action
    it.dateDebut = dateDebut
    it.dateFin = dateFin
    it.resolu = resolu
    it.cout = cout
}

// ---------------------------------------------------------------- Maintenance
fun MaintenancePreventive.versEntite() = MaintenanceEntity(
    id = id, equipementId = equipementId, technicienId = technicienId, titre = titre.orEmpty(),
    datePlanifiee = datePlanifiee, periodiciteJours = periodiciteJours,
    rappelAvantJours = rappelAvantJours, rappelEnvoye = rappelEnvoye,
    dateRealisation = dateRealisation, rapport = rapport
)

fun MaintenanceEntity.versModele() = MaintenancePreventive().also {
    it.id = id
    it.equipementId = equipementId
    it.technicienId = technicienId
    it.titre = titre
    it.datePlanifiee = datePlanifiee
    it.periodiciteJours = periodiciteJours
    it.rappelAvantJours = rappelAvantJours
    it.rappelEnvoye = rappelEnvoye
    it.dateRealisation = dateRealisation
    it.rapport = rapport
}

// ---------------------------------------------------------------- Notification
fun NotificationItem.versEntite() = NotificationEntity(
    id = id, utilisateurId = utilisateurId, type = type.orEmpty(), message = message.orEmpty(),
    date = date, reclamationId = reclamationId, equipementId = equipementId, lu = lu
)

fun NotificationEntity.versModele() = NotificationItem().also {
    it.id = id
    it.utilisateurId = utilisateurId
    it.type = type
    it.message = message
    it.date = date
    it.reclamationId = reclamationId
    it.equipementId = equipementId
    it.lu = lu
}
