package tn.isetrades.isetcare.data.repository

import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import tn.isetrades.isetcare.data.local.AppDatabase
import tn.isetrades.isetcare.data.versEntite
import tn.isetrades.isetcare.data.versModele
import tn.isetrades.isetcare.model.Utilisateur
import tn.isetrades.isetcare.network.ApiClient
import tn.isetrades.isetcare.network.Dtos
import tn.isetrades.isetcare.network.IsetCareApi

/**
 * AuthRepository : tout ce qui concerne l'identité de l'utilisateur.
 *  - connexion (POST /api/auth/login) et inscription (POST /api/auth/register) ;
 *  - session : le jeton JWT est stocké dans la table Room « utilisateurs » (ligne de l'utilisateur connecté) ;
 *  - déconnexion : suppression du jeton et du cache local.
 * Les données métier sont gérées par les autres Repositories.
 */
class AuthRepository(
    private val db: AppDatabase,
    private val prefs: SharedPreferences
) {
    private val userDao = db.userDao()

    /** Utilisateur connecté, observé par AuthViewModel (null = pas de session). */
    val utilisateurConnecte: Flow<Utilisateur?> =
        userDao.observerSession().map { it?.versModele() }

    // ------------------------------------------------------------------ Serveur
    fun serverUrl(): String = ApiClient.normaliser(prefs.getString(KEY_URL, ApiClient.DEFAULT_URL))

    fun setServerUrl(url: String) {
        prefs.edit().putString(KEY_URL, ApiClient.normaliser(url)).apply()
    }

    fun api(): IsetCareApi = ApiClient.get(serverUrl())

    // ------------------------------------------------------------------ Session

    /** Au démarrage : recharge le jeton enregistré dans Room pour les appels Retrofit. */
    suspend fun restaurerSession() {
        ApiClient.setToken(userDao.session()?.token)
    }

    suspend fun login(email: String, motDePasse: String): Resultat<Utilisateur> {
        val res = appelApi { api().login(Dtos.LoginRequest(email.trim().lowercase(), motDePasse)) }
        return ouvrirSession(res)
    }

    suspend fun register(
        prenom: String, nom: String, email: String, motDePasse: String,
        departement: String, fonction: String
    ): Resultat<Utilisateur> {
        val req = Dtos.RegisterRequest(
            nom.trim(), prenom.trim(), email.trim().lowercase(), motDePasse,
            departement.trim(), fonction.trim()
        )
        return ouvrirSession(appelApi { api().register(req) })
    }

    /** Jeton reçu -> profil (GET /api/mobile/moi) -> enregistrement de la session dans Room. */
    private suspend fun ouvrirSession(res: Resultat<Dtos.LoginResponse?>): Resultat<Utilisateur> {
        val token = when (res) {
            is Resultat.Erreur -> return res
            is Resultat.Succes -> res.donnees?.token
        } ?: return Resultat.Erreur("Réponse du serveur invalide.")

        ApiClient.setToken(token)
        return when (val profil = appelApi { api().moi() }) {
            is Resultat.Erreur -> {
                ApiClient.setToken(null)
                profil
            }
            is Resultat.Succes -> {
                val user = profil.donnees ?: run {
                    ApiClient.setToken(null)
                    return Resultat.Erreur("Profil introuvable.")
                }
                withContext(Dispatchers.IO) {
                    db.clearAllTables()                 // données d'un éventuel compte précédent
                    userDao.enregistrer(user.versEntite(token))
                }
                Resultat.Succes(user)
            }
        }
    }

    /** Déconnexion (ou jeton expiré) : plus de jeton, cache vidé -> retour à l'écran de connexion. */
    suspend fun logout() {
        ApiClient.setToken(null)
        withContext(Dispatchers.IO) { db.clearAllTables() }
    }

    companion object {
        private const val KEY_URL = "server_url"
    }
}
