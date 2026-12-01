package tn.isetrades.isetcare.data.repository

import com.google.gson.Gson
import retrofit2.Response
import tn.isetrades.isetcare.data.remote.ErreurDto
import java.io.IOException

sealed class Resultat<out T> {
    data class Succes<T>(val data: T) : Resultat<T>()
    data class Erreur(val message: String, val code: Int = 0) : Resultat<Nothing>()
}

// appel retrofit protege : erreurs reseau (try/catch) + erreurs http (isSuccessful)
suspend fun <T> appel(requete: suspend () -> Response<T>): Resultat<T?> {
    val reponse = try {
        requete()
    } catch (e: IOException) {
        return Resultat.Erreur("Serveur injoignable. Vérifiez que l'API est démarrée.")
    } catch (e: Exception) {
        return Resultat.Erreur("Erreur : ${e.message}")
    }
    if (reponse.isSuccessful) return Resultat.Succes(reponse.body())

    val message = try {
        Gson().fromJson(reponse.errorBody()?.charStream(), ErreurDto::class.java)?.message
    } catch (e: Exception) {
        null
    }
    return Resultat.Erreur(message ?: when (reponse.code()) {
        401 -> "E-mail ou mot de passe incorrect."
        403 -> "Action non autorisée."
        404 -> "Introuvable."
        else -> "Erreur ${reponse.code()}"
    }, reponse.code())
}
