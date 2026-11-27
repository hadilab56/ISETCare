package tn.isetrades.isetcare.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/*
 * DAO Room. Les lectures renvoient des Flow : l'écran est mis à jour automatiquement
 * dès que le Repository écrit de nouvelles données dans la table.
 */

@Dao
interface UserDao {
    /** Utilisateur connecté (ligne qui porte le jeton), ou null si personne n'est connecté. */
    @Query("SELECT * FROM utilisateurs WHERE token IS NOT NULL LIMIT 1")
    fun observerSession(): Flow<UserEntity?>

    @Query("SELECT * FROM utilisateurs WHERE token IS NOT NULL LIMIT 1")
    suspend fun session(): UserEntity?

    @Query("SELECT * FROM utilisateurs")
    fun observerTous(): Flow<List<UserEntity>>

    @Query("SELECT * FROM utilisateurs WHERE role = 'TECHNICIEN' ORDER BY nom")
    fun observerTechniciens(): Flow<List<UserEntity>>

    @Upsert
    suspend fun enregistrer(user: UserEntity)

    /** Remplace la liste des utilisateurs en conservant la ligne de session (et son jeton). */
    @Transaction
    suspend fun remplacerTous(users: List<UserEntity>) {
        val session = session()
        supprimerTous()
        insererTous(users.map { u -> if (session != null && u.id == session.id) u.copy(token = session.token) else u })
        if (session != null && users.none { it.id == session.id }) enregistrer(session)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insererTous(users: List<UserEntity>)

    @Query("DELETE FROM utilisateurs")
    suspend fun supprimerTous()
}

@Dao
interface EquipementDao {
    @Query("SELECT * FROM equipements ORDER BY code")
    fun observerTous(): Flow<List<EquipementEntity>>

    @Query("SELECT * FROM equipements WHERE id = :id")
    fun observer(id: Long): Flow<EquipementEntity?>

    @Query("SELECT * FROM equipements WHERE id = :id")
    suspend fun trouver(id: Long): EquipementEntity?

    /** Recherche par contenu du QR Code (code ou n° d'inventaire), sans tenir compte de la casse. */
    @Query("SELECT * FROM equipements WHERE code = :code COLLATE NOCASE OR inventaire = :code COLLATE NOCASE LIMIT 1")
    suspend fun trouverParCode(code: String): EquipementEntity?

    @Transaction
    suspend fun remplacerTous(items: List<EquipementEntity>) {
        supprimerTous()
        insererTous(items)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insererTous(items: List<EquipementEntity>)

    @Query("DELETE FROM equipements")
    suspend fun supprimerTous()
}

@Dao
interface ReclamationDao {
    @Query("SELECT * FROM reclamations ORDER BY dateCreation DESC")
    fun observerToutes(): Flow<List<ReclamationEntity>>

    @Query("SELECT * FROM reclamations WHERE id = :id")
    fun observer(id: Long): Flow<ReclamationEntity?>

    @Query("SELECT * FROM reclamations WHERE equipementId = :equipementId ORDER BY dateCreation DESC")
    fun observerParEquipement(equipementId: Long): Flow<List<ReclamationEntity>>

    @Upsert
    suspend fun enregistrer(item: ReclamationEntity)

    @Query("DELETE FROM reclamations WHERE id = :id")
    suspend fun supprimer(id: Long)

    @Transaction
    suspend fun remplacerToutes(items: List<ReclamationEntity>) {
        supprimerToutes()
        insererToutes(items)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insererToutes(items: List<ReclamationEntity>)

    @Query("DELETE FROM reclamations")
    suspend fun supprimerToutes()
}

@Dao
interface InterventionDao {
    @Query("SELECT * FROM interventions ORDER BY dateDebut")
    fun observerToutes(): Flow<List<InterventionEntity>>

    @Query("SELECT * FROM interventions WHERE reclamationId = :reclamationId ORDER BY dateDebut")
    fun observerParReclamation(reclamationId: Long): Flow<List<InterventionEntity>>

    @Query("SELECT * FROM interventions WHERE equipementId = :equipementId")
    fun observerParEquipement(equipementId: Long): Flow<List<InterventionEntity>>

    @Transaction
    suspend fun remplacerToutes(items: List<InterventionEntity>) {
        supprimerToutes()
        insererToutes(items)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insererToutes(items: List<InterventionEntity>)

    @Query("DELETE FROM interventions")
    suspend fun supprimerToutes()
}

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenances ORDER BY datePlanifiee")
    fun observerToutes(): Flow<List<MaintenanceEntity>>

    @Query("SELECT * FROM maintenances WHERE id = :id")
    suspend fun trouver(id: Long): MaintenanceEntity?

    @Transaction
    suspend fun remplacerToutes(items: List<MaintenanceEntity>) {
        supprimerToutes()
        insererToutes(items)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insererToutes(items: List<MaintenanceEntity>)

    @Query("DELETE FROM maintenances")
    suspend fun supprimerToutes()
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY date DESC")
    fun observerToutes(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE lu = 0")
    fun observerNonLues(): Flow<Int>

    @Query("UPDATE notifications SET lu = 1 WHERE id = :id")
    suspend fun marquerLue(id: Long)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun supprimer(id: Long)

    @Transaction
    suspend fun remplacerToutes(items: List<NotificationEntity>) {
        supprimerToutes()
        insererToutes(items)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insererToutes(items: List<NotificationEntity>)

    @Query("DELETE FROM notifications")
    suspend fun supprimerToutes()
}
