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
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class RequestOtpRequestDto(
    val email: String
)

@JsonClass(generateAdapter = true)
data class RequestOtpResponseDto(
    val ok: Boolean = false,
    val email: String = "",
    val isExistingUser: Boolean = false,
    val inferredDepartment: String = "NUST",
    val inferredBatch: String = "",
    val deliveryMode: String = "",
    val message: String = ""
)

@JsonClass(generateAdapter = true)
data class VerifyOtpRequestDto(
    val email: String,
    val code: String,
    val handle: String = "",
    val department: String = "NUST",
    val acceptedTerms: Boolean = false
)

@JsonClass(generateAdapter = true)
data class StudentUserDto(
    val id: String = "",
    val handle: String = "",
    val emailMasked: String = "",
    val department: String = "NUST",
    val batch: String = "",
    val bio: String = "",
    val trustTier: String = "NEW",
    val approvedPostsCount: Int = 0,
    val postsCount: Int = 0,
    val pendingPostsCount: Int = 0,
    val commentsCount: Int = 0,
    val reactionsReceived: Int = 0,
    val createdAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class VerifyOtpResponseDto(
    val ok: Boolean = false,
    val token: String = "",
    val user: StudentUserDto? = null
)

@JsonClass(generateAdapter = true)
data class UpdateProfileRequestDto(
    val bio: String? = null,
    val department: String? = null
)

@JsonClass(generateAdapter = true)
data class UpdateProfileResponseDto(
    val ok: Boolean = false,
    val user: StudentUserDto? = null
)

@JsonClass(generateAdapter = true)
data class CommunityBoardDto(
    val id: String,
    val name: String,
    val title: String,
    val description: String = "",
    val colorHex: String = "#0D5E6E",
    val postCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class CommunityPostDto(
    val id: String,
    val communityId: String = "NUST",
    val communityName: String = "c/NUST",
    val authorId: String = "",
    val authorHandle: String = "nustian",
    val authorDepartment: String = "NUST",
    val authorBatch: String = "",
    val authorTrustTier: String = "NEW",
    val flair: String = "Discussion",
    val title: String = "",
    val body: String = "",
    val imageUrl: String = "",
    val status: String = "PUBLISHED",
    val isPinned: Boolean = false,
    val reactionCounts: Map<String, Int> = emptyMap(),
    val totalReactions: Int = 0,
    val viewerReaction: String? = null,
    val commentCount: Int = 0,
    val canDelete: Boolean = false,
    val createdAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class PostsFeedResponseDto(
    val communityId: String = "NUST",
    val sort: String = "hot",
    val posts: List<CommunityPostDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CommunityCommentDto(
    val id: String,
    val postId: String = "",
    val parentCommentId: String? = null,
    val authorId: String = "",
    val authorHandle: String = "nustian",
    val authorDepartment: String = "NUST",
    val authorBatch: String = "",
    val authorTrustTier: String = "NEW",
    val body: String = "",
    val createdAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class PostDetailResponseDto(
    val post: CommunityPostDto,
    val comments: List<CommunityCommentDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BlockedUserDto(
    val id: String,
    val handle: String = "user",
    val department: String = "NUST"
)

@JsonClass(generateAdapter = true)
data class BlockUserRequestDto(
    val userId: String
)

@JsonClass(generateAdapter = true)
data class BlockedUsersResponseDto(
    val ok: Boolean = false,
    val blockedUsers: List<BlockedUserDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CafeReviewDto(
    val id: String,
    val cafeId: String = "",
    val authorId: String = "",
    val authorHandle: String = "nustian",
    val authorDepartment: String = "NUST",
    val tasteScore: Double = 0.0,
    val hygieneScore: Double = 0.0,
    val valueScore: Double = 0.0,
    val overallRating: Double = 0.0,
    val comment: String = "",
    val canDelete: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class CafeReviewsResponseDto(
    val reviewCount: Int = 0,
    val overallRating: Double = 0.0,
    val tasteScore: Double = 0.0,
    val hygieneScore: Double = 0.0,
    val valueScore: Double = 0.0,
    val reviews: List<CafeReviewDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class UpsertCafeReviewRequestDto(
    val tasteScore: Double,
    val hygieneScore: Double,
    val valueScore: Double,
    val comment: String = ""
)

@JsonClass(generateAdapter = true)
data class UpsertCafeReviewResponseDto(
    val ok: Boolean = false,
    val review: CafeReviewDto? = null
)

@JsonClass(generateAdapter = true)
data class ProfileBundleResponseDto(
    val user: StudentUserDto,
    val posts: List<CommunityPostDto> = emptyList(),
    val comments: List<CommunityCommentDto> = emptyList(),
    val blockedUsers: List<BlockedUserDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CreatePostRequestDto(
    val communityId: String,
    val flair: String,
    val title: String,
    val body: String,
    val imageBase64: String? = null,
    val imageFilename: String? = null
)

@JsonClass(generateAdapter = true)
data class CreatePostResponseDto(
    val ok: Boolean = false,
    val status: String = "PENDING_REVIEW",
    val message: String = "",
    val post: CommunityPostDto? = null
)

@JsonClass(generateAdapter = true)
data class ReactPostRequestDto(
    val reaction: String
)

@JsonClass(generateAdapter = true)
data class ReactPostResponseDto(
    val ok: Boolean = false,
    val post: CommunityPostDto? = null
)

@JsonClass(generateAdapter = true)
data class CreateCommentRequestDto(
    val body: String,
    val parentCommentId: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateCommentResponseDto(
    val ok: Boolean = false,
    val comment: CommunityCommentDto? = null
)

@JsonClass(generateAdapter = true)
data class ReportPostRequestDto(
    val reason: String
)

@JsonClass(generateAdapter = true)
data class SimpleStatusResponseDto(
    val ok: Boolean = false,
    val hidden: Boolean = false,
    val message: String = ""
)

@JsonClass(generateAdapter = true)
data class AppVersionResponseDto(
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "2.01",
    val downloadUrl: String = "https://nust.ficer.org/downloads/latest.apk",
    val releaseNotes: String = "",
    val forceUpdate: Boolean = false
)

interface CommunityApi {
    @GET("api/app-version")
    suspend fun getAppVersion(): AppVersionResponseDto

    @POST("api/auth/request-otp")
    suspend fun requestOtp(@Body request: RequestOtpRequestDto): RequestOtpResponseDto

    @POST("api/auth/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequestDto): VerifyOtpResponseDto

    @GET("api/auth/me")
    suspend fun getMyProfile(@Header("Authorization") bearer: String): ProfileBundleResponseDto

    @PATCH("api/auth/profile")
    suspend fun updateProfile(
        @Header("Authorization") bearer: String,
        @Body request: UpdateProfileRequestDto
    ): UpdateProfileResponseDto

    @POST("api/auth/logout")
    suspend fun logout(@Header("Authorization") bearer: String): SimpleStatusResponseDto

    @DELETE("api/auth/account")
    suspend fun deleteAccount(@Header("Authorization") bearer: String): SimpleStatusResponseDto

    @GET("api/communities")
    suspend fun getCommunities(): List<CommunityBoardDto>

    @GET("api/posts")
    suspend fun getPosts(
        @Header("Authorization") bearer: String?,
        @Query("community") communityId: String,
        @Query("sort") sort: String
    ): PostsFeedResponseDto

    @POST("api/posts")
    suspend fun createPost(
        @Header("Authorization") bearer: String,
        @Body request: CreatePostRequestDto
    ): CreatePostResponseDto

    @GET("api/posts/{postId}")
    suspend fun getPostDetail(
        @Header("Authorization") bearer: String?,
        @Path("postId") postId: String
    ): PostDetailResponseDto

    @POST("api/posts/{postId}/react")
    suspend fun reactToPost(
        @Header("Authorization") bearer: String,
        @Path("postId") postId: String,
        @Body request: ReactPostRequestDto
    ): ReactPostResponseDto

    @POST("api/posts/{postId}/comments")
    suspend fun addComment(
        @Header("Authorization") bearer: String,
        @Path("postId") postId: String,
        @Body request: CreateCommentRequestDto
    ): CreateCommentResponseDto

    @POST("api/posts/{postId}/report")
    suspend fun reportPost(
        @Header("Authorization") bearer: String,
        @Path("postId") postId: String,
        @Body request: ReportPostRequestDto
    ): SimpleStatusResponseDto

    @DELETE("api/posts/{postId}")
    suspend fun deletePost(
        @Header("Authorization") bearer: String,
        @Path("postId") postId: String
    ): SimpleStatusResponseDto

    @POST("api/users/block")
    suspend fun blockUser(
        @Header("Authorization") bearer: String,
        @Body request: BlockUserRequestDto
    ): BlockedUsersResponseDto

    @DELETE("api/users/block/{userId}")
    suspend fun unblockUser(
        @Header("Authorization") bearer: String,
        @Path("userId") userId: String
    ): BlockedUsersResponseDto

    @GET("api/cafes/{cafeId}/reviews")
    suspend fun getCafeReviews(
        @Header("Authorization") bearer: String?,
        @Path("cafeId") cafeId: String
    ): CafeReviewsResponseDto

    @POST("api/cafes/{cafeId}/reviews")
    suspend fun upsertCafeReview(
        @Header("Authorization") bearer: String,
        @Path("cafeId") cafeId: String,
        @Body request: UpsertCafeReviewRequestDto
    ): UpsertCafeReviewResponseDto

    @DELETE("api/cafes/{cafeId}/reviews/{reviewId}")
    suspend fun deleteCafeReview(
        @Header("Authorization") bearer: String,
        @Path("cafeId") cafeId: String,
        @Path("reviewId") reviewId: String
    ): SimpleStatusResponseDto
}

object CommunityApiFactory {
    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        return when (trimmed.lowercase()) {
            "https://ficer.org", "http://ficer.org", "https://www.ficer.org", "http://www.ficer.org" ->
                "https://nust.ficer.org"
            else -> trimmed
        }
    }

    fun createIfConfigured(baseUrl: String): CommunityApi? {
        val trimmed = normalizeBaseUrl(baseUrl)
        if (trimmed.isBlank() || (!trimmed.startsWith("https://") && !trimmed.startsWith("http://"))) {
            return null
        }
        val normalized = "$trimmed/"
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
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
            .create(CommunityApi::class.java)
    }
}
