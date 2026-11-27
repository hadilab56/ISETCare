package tn.isetrades.isetcare.data.repository

import com.google.gson.Gson
import retrofit2.Response
import tn.isetrades.isetcare.network.Dtos
import java.io.IOException

/** Résultat d'une opération d'un Repository : succès avec une valeur, ou erreur lisible. */
sealed class Resultat<out T> {
    data class Succes<T>(val donnees: T) : Resultat<T>()
    data class Erreur(val message: String, val code: Int = 0) : Resultat<Nothing>()
}

/**
 * Exécute un appel Retrofit en toute sécurité :
 *  - try/catch sur les erreurs réseau (serveur injoignable, délai dépassé) ;
 *  - vérification de response.isSuccessful pour les erreurs HTTP 4xx / 5xx ;
 *  - lecture du message d'erreur renvoyé par le serveur ({"message": "..."}).
 * Sur 401 (jeton expiré), [surNonAutorise] est appelé pour fermer la session.
 */
suspend fun <T> appelApi(
    surNonAutorise: (suspend () -> Unit)? = null,
    appel: suspend () -> Response<T>
): Resultat<T?> {
    val reponse = try {
        appel()
    } catch (e: IOException) {
        return Resultat.Erreur(
            "Serveur injoignable. Vérifiez que le backend Spring Boot est démarré " +
                "et l'adresse du serveur (Paramètres du serveur sur l'écran de connexion)."
        )
    } catch (e: Exception) {
        return Resultat.Erreur("Erreur inattendue : ${e.message ?: e.javaClass.simpleName}")
    }

    if (reponse.isSuccessful) return Resultat.Succes(reponse.body())

    if (reponse.code() == 401 && surNonAutorise != null) {
        surNonAutorise()
        return Resultat.Erreur("Session expirée : reconnectez-vous.", 401)
    }
    val messageServeur = try {
        reponse.errorBody()?.charStream()?.let { Gson().fromJson(it, Dtos.Erreur::class.java)?.message }
    } catch (e: Exception) {
        null
    }
    val message = messageServeur ?: when (reponse.code()) {
        400 -> "Données invalides."
        401 -> "Adresse e-mail ou mot de passe incorrect."
        403 -> "Action non autorisée pour votre rôle."
        404 -> "Élément introuvable."
        409 -> "Conflit : l'opération n'est plus possible."
        in 500..599 -> "Erreur du serveur (${reponse.code()}). Réessayez plus tard."
        else -> "Erreur ${reponse.code()}."
    }
    return Resultat.Erreur(message, reponse.code())
}

/** Transforme un succès en Unit (pour les opérations qui ne renvoient rien d'utile). */
fun <T> Resultat<T>.sansValeur(): Resultat<Unit> = when (this) {
    is Resultat.Succes -> Resultat.Succes(Unit)
    is Resultat.Erreur -> this
}
