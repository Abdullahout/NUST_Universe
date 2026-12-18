package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class LoginRequestDto(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class LoginResponseDto(
    val token: String,
    val role: String,
    val displayName: String,
    val assignedClubId: String? = null
)

@JsonClass(generateAdapter = true)
data class MenuItemDto(
    val id: String,
    val category: String,
    val itemName: String,
    val pricePkr: Int,
    val isAvailable: Boolean = true,
    val testerNote: String = ""
)

@JsonClass(generateAdapter = true)
data class CafeDto(
    val id: String,
    val shortCode: String,
    val name: String,
    val zone: String,
    val openHours: String,
    val priceTier: String,
    val overallRating: Double,
    val tasteScore: Double,
    val hygieneScore: Double,
    val valueScore: Double,
    val verifiedBy: String,
    val lastVerifiedDate: String,
    val reviewSummary: String,
    val bannerImageUrl: String = "",
    val menuItems: List<MenuItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class UpsertMenuItemRequestDto(
    val category: String,
    val itemName: String,
    val pricePkr: Int,
    val isAvailable: Boolean = true,
    val testerNote: String = ""
)

@JsonClass(generateAdapter = true)
data class SubmitVerifiedReviewRequestDto(
    val tasteScore: Double,
    val hygieneScore: Double,
    val valueScore: Double,
    val reviewSummary: String
)

@JsonClass(generateAdapter = true)
data class AnnouncementDto(
    val id: String,
    val title: String,
    val body: String,
    val publishedAt: String,
    val eventDate: String,
    val venue: String,
    val isPinned: Boolean = false,
    val actionUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class ClubDto(
    val id: String,
    val acronym: String,
    val name: String,
    val category: String,
    val description: String,
    val schoolOrOffice: String,
    val isActive: Boolean = true,
    val contactEmail: String = "",
    val announcements: List<AnnouncementDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CreateAnnouncementRequestDto(
    val title: String,
    val body: String,
    val eventDate: String,
    val venue: String,
    val isPinned: Boolean = false,
    val actionUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class MarcaDto(
    val id: String,
    val name: String,
    val zone: String,
    val summary: String,
    val bestTimeToVisit: String,
    val latitude: Double,
    val longitude: Double,
    val photoUrls: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DepartmentStatDto(
    val value: String = "",
    val label: String = ""
)

@JsonClass(generateAdapter = true)
data class DepartmentSectionDto(
    val heading: String = "",
    val body: String = ""
)

@JsonClass(generateAdapter = true)
data class DepartmentDto(
    val id: String,
    val shortCode: String,
    val name: String,
    val heroBadge: String = "",
    val heroTitle: String = "Welcome to NUST Universe",
    val bannerImageUrl: String = "",
    val stats: List<DepartmentStatDto> = emptyList(),
    val storyTitle: String = "",
    val storySubtitle: String = "",
    val sections: List<DepartmentSectionDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ShuttleSeatPredictionDto(
    val shuttleId: String,
    val busNumber: String = "",
    val name: String = "",
    val isActive: Boolean = false,
    val seatAvailable: Boolean = true,
    val availabilityLabel: String = "Yes",
    val pSeatAvailable: Double = 0.5,
    val confidencePercent: Int = 50,
    val confidence: String = "Low",
    val estimatedFreeSeats: Int = 6,
    val seatCapacity: Int = 13,
    val currentOrNextStop: String = "Campus Loop",
    val stopTemperature: Double = 0.35,
    val stopHeatLabel: String = "Warm",
    val modelStage: String = "Physics Prior",
    val trainingSamples: Int = 0
)

@JsonClass(generateAdapter = true)
data class ShuttlePredictionsResponseDto(
    val generatedAt: Long = 0L,
    val feedMode: String = "connecting",
    val lastTelemetryAt: Long? = null,
    val timeOfDayBusyness: Double = 0.3,
    val modelStage: String = "Physics Prior",
    val trainingSamples: Int = 0,
    val trainAccuracy: Double? = null,
    val terminalBaselineLoad: Double = 4.5,
    val predictions: List<ShuttleSeatPredictionDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ShuttleFeedbackRequestDto(
    val shuttleId: String,
    val busNumber: String,
    val occupancyLevel: String,
    val note: String = ""
)

@JsonClass(generateAdapter = true)
data class ShuttleFeedbackResponseDto(
    val ok: Boolean = true,
    val prediction: ShuttleSeatPredictionDto? = null
)

interface NustBackendApi {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequestDto): LoginResponseDto

    @GET("cafes")
    suspend fun getCafes(): List<CafeDto>

    @POST("cafes/{cafeId}/menu")
    suspend fun upsertMenuItem(
        @Header("Authorization") bearerToken: String,
        @Path("cafeId") cafeId: String,
        @Body request: UpsertMenuItemRequestDto
    ): MenuItemDto

    @POST("cafes/{cafeId}/reviews")
    suspend fun submitVerifiedReview(
        @Header("Authorization") bearerToken: String,
        @Path("cafeId") cafeId: String,
        @Body request: SubmitVerifiedReviewRequestDto
    ): CafeDto

    @GET("clubs")
    suspend fun getClubs(): List<ClubDto>

    @POST("clubs/{clubId}/announcements")
    suspend fun publishAnnouncement(
        @Header("Authorization") bearerToken: String,
        @Path("clubId") clubId: String,
        @Body request: CreateAnnouncementRequestDto
    ): AnnouncementDto

    @DELETE("clubs/{clubId}/announcements/{announcementId}")
    suspend fun deleteAnnouncement(
        @Header("Authorization") bearerToken: String,
        @Path("clubId") clubId: String,
        @Path("announcementId") announcementId: String
    )

    @GET("marcas")
    suspend fun getMarcas(): List<MarcaDto>

    @GET("departments")
    suspend fun getDepartments(): List<DepartmentDto>

    @GET("api/shuttles/predictions")
    suspend fun getShuttlePredictions(): ShuttlePredictionsResponseDto

    @POST("api/shuttles/feedback")
    suspend fun submitShuttleFeedback(
        @Header("X-Admin-Key") adminKey: String,
        @Body request: ShuttleFeedbackRequestDto
    ): ShuttleFeedbackResponseDto
}

object BackendApiFactory {
    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        return when (trimmed.lowercase()) {
            "https://ficer.org", "http://ficer.org", "https://www.ficer.org", "http://www.ficer.org" ->
                "https://nust.ficer.org"
            else -> trimmed
        }
    }

    fun createIfConfigured(baseUrl: String): NustBackendApi? {
        val trimmed = normalizeBaseUrl(baseUrl)
        if (trimmed.isBlank() || (!trimmed.startsWith("https://") && !trimmed.startsWith("http://"))) {
            return null
        }
        val normalized = "$trimmed/"
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
            redactHeader("X-Admin-Key")
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(NustBackendApi::class.java)
    }
}
