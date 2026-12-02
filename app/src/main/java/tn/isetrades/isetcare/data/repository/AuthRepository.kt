package tn.isetrades.isetcare.data.repository

import android.content.SharedPreferences
import tn.isetrades.isetcare.data.local.AppDatabase
import tn.isetrades.isetcare.data.local.UserEntity
import tn.isetrades.isetcare.data.remote.ApiClient
import tn.isetrades.isetcare.data.remote.LoginRequest
import tn.isetrades.isetcare.data.remote.RegisterRequest
import tn.isetrades.isetcare.data.remote.TokenResponse

// connexion, inscription, session (jeton dans la table Room "utilisateur")
class AuthRepository(private val db: AppDatabase, private val prefs: SharedPreferences) {

    val utilisateur = db.userDao().observer()

    fun serverUrl(): String = prefs.getString("server_url", null) ?: ApiClient.URL_PAR_DEFAUT

    fun setServerUrl(url: String) {
        var u = url.trim().ifEmpty { ApiClient.URL_PAR_DEFAUT }
        if (!u.startsWith("http")) u = "http://$u"
        if (!u.endsWith("/")) u += "/"
        prefs.edit().putString("server_url", u).apply()
    }

    fun api() = ApiClient.get(serverUrl())

    suspend fun restaurerSession() {
        ApiClient.token = db.userDao().session()?.token
    }

    suspend fun login(email: String, motDePasse: String) =
        ouvrirSession(appel { api().login(LoginRequest(email.trim().lowercase(), motDePasse)) })

    suspend fun register(prenom: String, nom: String, email: String, motDePasse: String, fonction: String) =
        ouvrirSession(appel { api().register(RegisterRequest(nom.trim(), prenom.trim(), email.trim().lowercase(), motDePasse, fonction)) })

    private suspend fun ouvrirSession(res: Resultat<TokenResponse?>): Resultat<Unit> {
        val token = when (res) {
            is Resultat.Erreur -> return res
            is Resultat.Succes -> res.data?.token
        } ?: return Resultat.Erreur("Réponse invalide du serveur.")

        ApiClient.token = token
        return when (val moi = appel { api().moi() }) {
            is Resultat.Erreur -> { ApiClient.token = null; moi }
            is Resultat.Succes -> {
                val u = moi.data ?: return Resultat.Erreur("Profil introuvable.")
                db.userDao().vider()
                db.userDao().enregistrer(UserEntity(u.id, u.nom ?: "", u.email ?: "", u.role ?: "", token))
                Resultat.Succes(Unit)
            }
        }
    }

    suspend fun logout() {
        ApiClient.token = null
        db.userDao().vider()
        db.reclamationDao().vider()
        db.interventionDao().vider()
        db.maintenanceDao().vider()
    }
}
