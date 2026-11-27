package tn.isetrades.isetcare.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Base Room locale « isetcare.db » : cache hors connexion + session de l'utilisateur. */
@Database(
    entities = [
        UserEntity::class,
        EquipementEntity::class,
        ReclamationEntity::class,
        InterventionEntity::class,
        MaintenanceEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun equipementDao(): EquipementDao
    abstract fun reclamationDao(): ReclamationDao
    abstract fun interventionDao(): InterventionDao
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        fun creer(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "isetcare.db")
                // Simple cache du serveur : en cas de changement de schéma, on le reconstruit.
                .fallbackToDestructiveMigration()
                .build()
    }
}
