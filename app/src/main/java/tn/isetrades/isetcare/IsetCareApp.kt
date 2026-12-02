package tn.isetrades.isetcare

import android.app.Application
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import tn.isetrades.isetcare.data.local.AppDatabase
import tn.isetrades.isetcare.data.repository.AuthRepository
import tn.isetrades.isetcare.data.repository.EquipementRepository
import tn.isetrades.isetcare.data.repository.ReclamationRepository
import tn.isetrades.isetcare.data.repository.TechnicienRepository

class IsetCareApp : Application() {
    lateinit var auth: AuthRepository
    lateinit var reclamations: ReclamationRepository
    lateinit var equipements: EquipementRepository
    lateinit var technicien: TechnicienRepository

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.creer(this)
        auth = AuthRepository(db, getSharedPreferences("isetcare", Context.MODE_PRIVATE))
        reclamations = ReclamationRepository(db) { auth.api() }
        equipements = EquipementRepository(db) { auth.api() }
        technicien = TechnicienRepository(db) { auth.api() }
        // jeton enregistre -> session gardee au redemarrage
        runBlocking(Dispatchers.IO) { auth.restaurerSession() }
    }
}
