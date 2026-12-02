package tn.isetrades.isetcare.data.remote

import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import tn.isetrades.isetcare.data.local.EquipementEntity
import tn.isetrades.isetcare.data.local.InterventionEntity
import tn.isetrades.isetcare.data.local.MaintenanceEntity
import tn.isetrades.isetcare.data.local.ReclamationEntity
import java.util.concurrent.TimeUnit

// meme API que le site (Spring Boot) -> meme base PostgreSQL
interface IsetCareApi {
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<TokenResponse>

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<TokenResponse>

    @GET("api/mobile/moi")
    suspend fun moi(): Response<UserDto>

    @GET("api/mobile/equipements")
    suspend fun equipements(): Response<List<EquipementEntity>>

    @GET("api/mobile/reclamations")
    suspend fun reclamations(): Response<List<ReclamationEntity>>

    @POST("api/mobile/reclamations")
    suspend fun creer(@Body body: ReclamationRequest): Response<ReclamationEntity>

    @PUT("api/mobile/reclamations/{id}")
    suspend fun modifier(@Path("id") id: Long, @Body body: ReclamationRequest): Response<ReclamationEntity>

    @DELETE("api/mobile/reclamations/{id}")
    suspend fun supprimer(@Path("id") id: Long): Response<Unit>

    // technicien
    @GET("api/mobile/interventions")
    suspend fun interventions(): Response<List<InterventionEntity>>

    @POST("api/mobile/interventions")
    suspend fun ajouterIntervention(@Body body: InterventionRequest): Response<Unit>

    @GET("api/mobile/maintenances")
    suspend fun maintenances(): Response<List<MaintenanceEntity>>

    @PUT("api/mobile/maintenances/{id}/realisation")
    suspend fun realiser(@Path("id") id: Long, @Body body: RealisationRequest): Response<Unit>
}

data class LoginRequest(val email: String, val motDePasse: String)
data class RegisterRequest(val nom: String, val prenom: String, val email: String, val motDePasse: String, val fonction: String)
data class TokenResponse(val token: String?)
data class UserDto(val id: Long, val nom: String?, val email: String?, val role: String?)
data class ReclamationRequest(val equipementId: Long?, val description: String, val categorie: String, val priorite: String)
data class InterventionRequest(val reclamationId: Long, val diagnostic: String, val action: String, val cout: Double, val resolu: Boolean, val dateDebut: Long)
data class RealisationRequest(val rapport: String)
data class ErreurDto(val message: String?)

object ApiClient {
    // emulateur : 10.0.2.2 = le PC
    const val URL_PAR_DEFAUT = "http://10.0.2.2:8081/"

    @Volatile var token: String? = null
    private var api: IsetCareApi? = null
    private var url: String? = null

    fun get(baseUrl: String): IsetCareApi {
        if (api == null || url != baseUrl) {
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val req = chain.request().newBuilder()
                    token?.let { req.header("Authorization", "Bearer $it") }
                    chain.proceed(req.build())
                }
                .build()
            api = Retrofit.Builder().baseUrl(baseUrl).client(client)
                .addConverterFactory(GsonConverterFactory.create()).build()
                .create(IsetCareApi::class.java)
            url = baseUrl
        }
        return api!!
    }
}
