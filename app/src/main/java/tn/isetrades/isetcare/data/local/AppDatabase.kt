package tn.isetrades.isetcare.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM utilisateur LIMIT 1")
    fun observer(): Flow<UserEntity?>

    @Query("SELECT * FROM utilisateur LIMIT 1")
    suspend fun session(): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enregistrer(user: UserEntity)

    @Query("DELETE FROM utilisateur")
    suspend fun vider()
}

@Dao
interface EquipementDao {
    @Query("SELECT * FROM equipements ORDER BY code")
    fun observer(): Flow<List<EquipementEntity>>

    @Query("DELETE FROM equipements")
    suspend fun vider()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserer(items: List<EquipementEntity>)

    @Transaction
    suspend fun remplacer(items: List<EquipementEntity>) {
        vider()
        inserer(items)
    }
}

@Dao
interface ReclamationDao {
    @Query("SELECT * FROM reclamations ORDER BY dateCreation DESC")
    fun observer(): Flow<List<ReclamationEntity>>

    @Query("SELECT * FROM reclamations WHERE id = :id")
    suspend fun trouver(id: Long): ReclamationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enregistrer(item: ReclamationEntity)

    @Query("DELETE FROM reclamations WHERE id = :id")
    suspend fun supprimer(id: Long)

    @Query("DELETE FROM reclamations")
    suspend fun vider()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserer(items: List<ReclamationEntity>)

    @Transaction
    suspend fun remplacer(items: List<ReclamationEntity>) {
        vider()
        inserer(items)
    }
}

@Database(entities = [UserEntity::class, EquipementEntity::class, ReclamationEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun equipementDao(): EquipementDao
    abstract fun reclamationDao(): ReclamationDao

    companion object {
        fun creer(context: Context) =
            Room.databaseBuilder(context, AppDatabase::class.java, "isetcare.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
