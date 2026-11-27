package tn.isetrades.isetcare.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import tn.isetrades.isetcare.model.Equipement
import tn.isetrades.isetcare.model.Intervention
import tn.isetrades.isetcare.model.MaintenancePreventive
import tn.isetrades.isetcare.model.NotificationItem
import tn.isetrades.isetcare.model.Reclamation
import tn.isetrades.isetcare.model.Utilisateur


interface IsetCareApi {

    @POST("api/auth/login")
    suspend fun login(@Body identifiants: Dtos.LoginRequest): Response<Dtos.LoginResponse>

    @POST("api/auth/register")
    suspend fun register(@Body inscription: Dtos.RegisterRequest): Response<Dtos.LoginResponse>

    @GET("api/mobile/moi")
    suspend fun moi(): Response<Utilisateur>

    @GET("api/mobile/utilisateurs")
    suspend fun utilisateurs(): Response<List<Utilisateur>>

    @GET("api/mobile/equipements")
    suspend fun equipements(): Response<List<Equipement>>

    @GET("api/mobile/reclamations")
    suspend fun reclamations(): Response<List<Reclamation>>

    @GET("api/mobile/reclamations/{id}")
    suspend fun reclamation(@Path("id") id: Long): Response<Reclamation>

    @POST("api/mobile/reclamations")
    suspend fun creerReclamation(@Body reclamation: Dtos.NouvelleReclamation): Response<Reclamation>

    @PUT("api/mobile/reclamations/{id}")
    suspend fun modifierReclamation(
        @Path("id") id: Long,
        @Body modification: Dtos.ModificationReclamation
    ): Response<Reclamation>

    @DELETE("api/mobile/reclamations/{id}")
    suspend fun supprimerReclamation(@Path("id") id: Long): Response<Unit>

    @PUT("api/mobile/reclamations/{id}/affectation")
    suspend fun affecter(@Path("id") id: Long, @Body affectation: Dtos.Affectation): Response<Unit>

    @GET("api/mobile/interventions")
    suspend fun interventions(): Response<List<Intervention>>

    @POST("api/mobile/interventions")
    suspend fun creerIntervention(@Body intervention: Dtos.NouvelleIntervention): Response<Unit>

    @GET("api/mobile/maintenances")
    suspend fun maintenances(): Response<List<MaintenancePreventive>>

    @PUT("api/mobile/maintenances/{id}/realisation")
    suspend fun realiserMaintenance(@Path("id") id: Long, @Body realisation: Dtos.Realisation): Response<Unit>

    @GET("api/mobile/notifications")
    suspend fun notifications(): Response<List<NotificationItem>>

    @PUT("api/mobile/notifications/{id}/lue")
    suspend fun marquerLue(@Path("id") id: Long): Response<Unit>

    @DELETE("api/mobile/notifications/{id}")
    suspend fun supprimerNotification(@Path("id") id: Long): Response<Unit>

    @POST("api/ia/analyser")
    suspend fun analyser(@Body requete: Dtos.AnalyseRequest): Response<Dtos.AnalyseResult>
}
