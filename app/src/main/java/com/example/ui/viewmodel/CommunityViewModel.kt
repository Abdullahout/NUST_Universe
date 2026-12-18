package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.SessionPreferences
import com.example.data.local.StoredStudentSession
import com.example.data.local.StudentAuthPreferences
import com.example.data.remote.AppVersionResponseDto
import com.example.data.remote.BlockUserRequestDto
import com.example.data.remote.BlockedUserDto
import com.example.data.remote.CafeReviewsResponseDto
import com.example.data.remote.CommunityApi
import com.example.data.remote.CommunityApiFactory
import com.example.data.remote.CommunityBoardDto
import com.example.data.remote.CommunityCommentDto
import com.example.data.remote.CommunityPostDto
import com.example.data.remote.CreateCommentRequestDto
import com.example.data.remote.CreatePostRequestDto
import com.example.data.remote.ReactPostRequestDto
import com.example.data.remote.ReportPostRequestDto
import com.example.data.remote.RequestOtpRequestDto
import com.example.data.remote.StudentUserDto
import com.example.data.remote.UpdateProfileRequestDto
import com.example.data.remote.UpsertCafeReviewRequestDto
import com.example.data.remote.VerifyOtpRequestDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.HttpException
import java.io.ByteArrayOutputStream

data class OtpFlowState(
    val email: String = "",
    val codeSent: Boolean = false,
    val isExistingUser: Boolean = false,
    val inferredDepartment: String = "NUST",
    val inferredBatch: String = "",
    val infoMessage: String? = null,
    val errorMessage: String? = null,
    val isLoading: Boolean = false
)

data class AppUpdateState(
    val isChecking: Boolean = false,
    val updateAvailable: Boolean = false,
    val latestVersionCode: Int = BuildConfig.VERSION_CODE,
    val latestVersionName: String = BuildConfig.VERSION_NAME,
    val downloadUrl: String = "https://nust.ficer.org/downloads/latest.apk",
    val releaseNotes: String = "",
    val lastCheckMessage: String? = null
)

data class CommunityUiState(
    val communities: List<CommunityBoardDto> = DEFAULT_COMMUNITIES,
    val selectedCommunityId: String = "NUST",
    val sortMode: String = "hot",
    val posts: List<CommunityPostDto> = emptyList(),
    val isLoadingFeed: Boolean = false,
    val feedError: String? = null,
    val activePostDetail: CommunityPostDto? = null,
    val activePostComments: List<CommunityCommentDto> = emptyList(),
    val isLoadingDetail: Boolean = false,
    val isSubmitting: Boolean = false,
    val profileUser: StudentUserDto? = null,
    val profilePosts: List<CommunityPostDto> = emptyList(),
    val profileComments: List<CommunityCommentDto> = emptyList(),
    val blockedUsers: List<BlockedUserDto> = emptyList(),
    val cafeReviewsByCafeId: Map<String, CafeReviewsResponseDto> = emptyMap(),
    val isLoadingCafeReviews: Boolean = false,
    val isLoadingProfile: Boolean = false,
    val toastMessage: String? = null,
    val otpFlow: OtpFlowState = OtpFlowState(),
    val appUpdate: AppUpdateState = AppUpdateState()
) {
    companion object {
        val DEFAULT_COMMUNITIES = listOf(
            CommunityBoardDto("NUST", "c/NUST", "NUST H-12 Main", "Campus-wide feed for NUSTians", "#0D5E6E"),
            CommunityBoardDto("SMME", "c/SMME", "SMME", "Mechanical & Manufacturing Engineering", "#FF5A36"),
            CommunityBoardDto("SEECS", "c/SEECS", "SEECS", "CS, SE, AI, DS & Electrical", "#0F9D6E"),
            CommunityBoardDto("NBS", "c/NBS", "NBS", "NUST Business School", "#E88C00"),
            CommunityBoardDto("SADA", "c/SADA", "SADA", "Art, Design & Architecture", "#E11D64"),
            CommunityBoardDto("SCME", "c/SCME", "SCME", "Chemical & Materials Engineering", "#6D4AFF"),
            CommunityBoardDto("NICE", "c/NICE", "NICE / SCEE", "Civil & Environmental Engineering", "#0284C7"),
            CommunityBoardDto("S3H", "c/S3H", "S3H", "Social Sciences & Humanities", "#D97706"),
            CommunityBoardDto("ASAB", "c/ASAB", "ASAB", "Applied Biosciences", "#059669"),
            CommunityBoardDto("SNS", "c/SNS", "SNS", "Natural Sciences", "#4F46E5"),
            CommunityBoardDto("NSHS", "c/NSHS", "NSHS", "Health Sciences", "#DC2626")
        )
    }
}

class CommunityViewModel(application: Application) : AndroidViewModel(application) {

    private val authPrefs = StudentAuthPreferences(application)
    private val serverPrefs = SessionPreferences(application)

    val studentSession: StateFlow<StoredStudentSession?> = authPrefs.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val activeServerUrl: StateFlow<String> = serverPrefs.serverBaseUrlFlow
        .combine(MutableStateFlow(BuildConfig.NUST_API_BASE_URL)) { saved, builtIn ->
            CommunityApiFactory.normalizeBaseUrl(saved.ifBlank { builtIn })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BuildConfig.NUST_API_BASE_URL)

    private val _uiState = MutableStateFlow(CommunityUiState())
    val uiState: StateFlow<CommunityUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedRaw = serverPrefs.serverBaseUrlFlow.first().trim()
            if (savedRaw.isNotBlank()) {
                val migrated = CommunityApiFactory.normalizeBaseUrl(savedRaw)
                if (migrated != savedRaw) {
                    serverPrefs.saveServerBaseUrl(migrated)
                }
            }
            if (BuildConfig.ENABLE_SELF_UPDATER) {
                checkForAppUpdates(silent = true)
            }
            if (authPrefs.sessionFlow.first() != null) {
                refreshFeed()
                refreshProfile()
            }
        }
    }

    private suspend fun resolveApi(): CommunityApi? {
        val url = CommunityApiFactory.normalizeBaseUrl(
            serverPrefs.serverBaseUrlFlow.first().ifBlank { BuildConfig.NUST_API_BASE_URL }
        )
        return CommunityApiFactory.createIfConfigured(url)
    }

    private suspend fun bearerOrNull(): String? {
        val token = authPrefs.sessionFlow.first()?.token.orEmpty()
        return if (token.isNotBlank()) "Bearer $token" else null
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun selectCommunity(communityId: String) {
        if (_uiState.value.selectedCommunityId == communityId) return
        _uiState.update { it.copy(selectedCommunityId = communityId) }
        refreshFeed()
    }

    fun selectSort(sortMode: String) {
        if (_uiState.value.sortMode == sortMode) return
        _uiState.update { it.copy(sortMode = sortMode) }
        refreshFeed()
    }

    fun refreshFeed() {
        viewModelScope.launch {
            val bearer = bearerOrNull()
            if (bearer == null) {
                _uiState.update {
                    it.copy(
                        posts = emptyList(),
                        isLoadingFeed = false,
                        feedError = null
                    )
                }
                return@launch
            }
            val api = resolveApi()
            if (api == null) {
                _uiState.update {
                    it.copy(
                        isLoadingFeed = false,
                        feedError = "Campus server URL is not configured."
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(isLoadingFeed = true, feedError = null) }
            val comm = _uiState.value.selectedCommunityId
            val sort = _uiState.value.sortMode

            runCatching {
                val boards = runCatching { api.getCommunities() }.getOrNull()
                val feed = api.getPosts(bearer = bearer, communityId = comm, sort = sort)
                boards to feed
            }.onSuccess { (boards, feed) ->
                _uiState.update { state ->
                    state.copy(
                        communities = if (!boards.isNullOrEmpty()) boards else state.communities,
                        posts = feed.posts,
                        isLoadingFeed = false,
                        feedError = null
                    )
                }
            }.onFailure { err ->
                if (err is HttpException && err.code() == 401) {
                    authPrefs.clear()
                    _uiState.update { it.copy(posts = emptyList(), isLoadingFeed = false, feedError = null) }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingFeed = false,
                            feedError = extractErrorMessage(err, "Offline")
                        )
                    }
                }
            }
        }
    }

    fun openPostDetail(postId: String) {
        val cached = _uiState.value.posts.firstOrNull { it.id == postId }
            ?: _uiState.value.profilePosts.firstOrNull { it.id == postId }
        _uiState.update {
            it.copy(
                activePostDetail = cached,
                activePostComments = emptyList(),
                isLoadingDetail = true
            )
        }
        viewModelScope.launch {
            val api = resolveApi() ?: return@launch
            val bearer = bearerOrNull()
            runCatching { api.getPostDetail(bearer, postId) }
                .onSuccess { detail ->
                    _uiState.update {
                        it.copy(
                            activePostDetail = detail.post,
                            activePostComments = detail.comments,
                            isLoadingDetail = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingDetail = false,
                            toastMessage = extractErrorMessage(err, "Could not load comments.")
                        )
                    }
                }
        }
    }

    fun reactToPost(postId: String, reactionKey: String, onNeedLogin: () -> Unit) {
        viewModelScope.launch {
            val bearer = bearerOrNull()
            if (bearer == null) {
                onNeedLogin()
                return@launch
            }
            val api = resolveApi() ?: return@launch
            runCatching { api.reactToPost(bearer, postId, ReactPostRequestDto(reactionKey)) }
                .onSuccess { resp ->
                    val updated = resp.post ?: return@onSuccess
                    _uiState.update { state ->
                        state.copy(
                            posts = state.posts.map { if (it.id == updated.id) updated else it },
                            profilePosts = state.profilePosts.map { if (it.id == updated.id) updated else it },
                            activePostDetail = if (state.activePostDetail?.id == updated.id) updated else state.activePostDetail
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(toastMessage = extractErrorMessage(err, "Could not save reaction.")) }
                }
        }
    }

    fun createPost(
        communityId: String,
        flair: String,
        title: String,
        body: String,
        imageUri: Uri?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val bearer = bearerOrNull()
            if (bearer == null) {
                _uiState.update { it.copy(toastMessage = "Sign in (@...edu.pk)") }
                return@launch
            }
            val api = resolveApi() ?: return@launch
            _uiState.update { it.copy(isSubmitting = true) }

            val imageBase64 = if (imageUri != null) {
                encodeCompressedImageBase64(imageUri)
            } else null

            runCatching {
                api.createPost(
                    bearer = bearer,
                    request = CreatePostRequestDto(
                        communityId = communityId,
                        flair = flair,
                        title = title.trim(),
                        body = body.trim(),
                        imageBase64 = imageBase64,
                        imageFilename = if (imageBase64 != null) "post.jpg" else null
                    )
                )
            }.onSuccess { resp ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        toastMessage = resp.message.ifBlank { "Post submitted!" }
                    )
                }
                onSuccess()
                refreshFeed()
                refreshProfile()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        toastMessage = extractErrorMessage(err, "Could not publish post.")
                    )
                }
            }
        }
    }

    fun addComment(postId: String, body: String, parentCommentId: String?, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val bearer = bearerOrNull()
            if (bearer == null) {
                _uiState.update { it.copy(toastMessage = "Sign in to comment.") }
                return@launch
            }
            val api = resolveApi() ?: return@launch
            _uiState.update { it.copy(isSubmitting = true) }
            runCatching {
                api.addComment(bearer, postId, CreateCommentRequestDto(body = body.trim(), parentCommentId = parentCommentId))
            }.onSuccess { resp ->
                val newComment = resp.comment
                _uiState.update { state ->
                    state.copy(
                        isSubmitting = false,
                        activePostComments = if (newComment != null) state.activePostComments + newComment else state.activePostComments,
                        activePostDetail = state.activePostDetail?.let { it.copy(commentCount = it.commentCount + 1) },
                        posts = state.posts.map { if (it.id == postId) it.copy(commentCount = it.commentCount + 1) else it }
                    )
                }
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        toastMessage = extractErrorMessage(err, "Could not post comment.")
                    )
                }
            }
        }
    }

    fun reportPost(postId: String, reason: String) {
        viewModelScope.launch {
            val bearer = bearerOrNull() ?: run {
                _uiState.update { it.copy(toastMessage = "Sign in to report posts.") }
                return@launch
            }
            val api = resolveApi() ?: return@launch
            runCatching { api.reportPost(bearer, postId, ReportPostRequestDto(reason)) }
                .onSuccess { resp ->
                    _uiState.update { state ->
                        state.copy(
                            toastMessage = resp.message.ifBlank { "Post reported." },
                            posts = if (resp.hidden) state.posts.filterNot { it.id == postId } else state.posts
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(toastMessage = extractErrorMessage(err, "Could not submit report.")) }
                }
        }
    }

    fun deletePost(postId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val bearer = bearerOrNull() ?: return@launch
            val api = resolveApi() ?: return@launch
            runCatching { api.deletePost(bearer, postId) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            posts = state.posts.filterNot { it.id == postId },
                            profilePosts = state.profilePosts.filterNot { it.id == postId },
                            toastMessage = "Post removed."
                        )
                    }
                    onDeleted()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(toastMessage = extractErrorMessage(err, "Could not delete post.")) }
                }
        }
    }

    // ==================== PASSWORDLESS NUST-ONLY OTP AUTH ====================
    fun resetOtpFlow() {
        _uiState.update { it.copy(otpFlow = OtpFlowState()) }
    }

    fun requestOtp(email: String) {
        val cleaned = email.trim().lowercase()
        val domain = cleaned.substringAfter('@', "")
        val local = cleaned.substringBefore('@', "")
        val isAllowedNust = cleaned.count { it == '@' } == 1 &&
            local.isNotBlank() &&
            !local.contains('+') &&
            !local.contains(' ') &&
            (NUST_ALLOWED_DOMAINS.any { base -> domain == base || domain.endsWith(".$base") } ||
                domain == "ficer.org")
        if (!isAllowedNust) {
            _uiState.update {
                it.copy(
                    otpFlow = it.otpFlow.copy(
                        errorMessage = "Only official NUST emails are allowed."
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            val api = resolveApi() ?: run {
                _uiState.update {
                    it.copy(otpFlow = it.otpFlow.copy(errorMessage = "Server URL not configured."))
                }
                return@launch
            }
            _uiState.update {
                it.copy(otpFlow = it.otpFlow.copy(email = cleaned, isLoading = true, errorMessage = null, infoMessage = null))
            }
            runCatching { api.requestOtp(RequestOtpRequestDto(cleaned)) }
                .onSuccess { resp ->
                    _uiState.update {
                        it.copy(
                            otpFlow = OtpFlowState(
                                email = resp.email.ifBlank { cleaned },
                                codeSent = true,
                                isExistingUser = resp.isExistingUser,
                                inferredDepartment = resp.inferredDepartment.ifBlank { "NUST" },
                                inferredBatch = resp.inferredBatch,
                                infoMessage = resp.message,
                                isLoading = false
                            )
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            otpFlow = it.otpFlow.copy(
                                isLoading = false,
                                errorMessage = extractErrorMessage(err, "Failed to send verification code.")
                            )
                        )
                    }
                }
        }
    }

    fun verifyOtp(
        code: String,
        handle: String,
        department: String,
        acceptedTerms: Boolean,
        onAuthenticated: () -> Unit = {}
    ) {
        val flow = _uiState.value.otpFlow
        viewModelScope.launch {
            val api = resolveApi() ?: return@launch
            _uiState.update { it.copy(otpFlow = it.otpFlow.copy(isLoading = true, errorMessage = null)) }
            runCatching {
                api.verifyOtp(
                    VerifyOtpRequestDto(
                        email = flow.email,
                        code = code.trim(),
                        handle = handle.trim(),
                        department = department,
                        acceptedTerms = acceptedTerms
                    )
                )
            }.onSuccess { resp ->
                val user = resp.user
                if (resp.ok && resp.token.isNotBlank() && user != null) {
                    authPrefs.saveSession(resp.token, user)
                    _uiState.update {
                        it.copy(
                            otpFlow = OtpFlowState(),
                            profileUser = user,
                            toastMessage = "Welcome, u/${user.handle}!"
                        )
                    }
                    onAuthenticated()
                    refreshFeed()
                    refreshProfile()
                } else {
                    _uiState.update {
                        it.copy(otpFlow = it.otpFlow.copy(isLoading = false, errorMessage = "Invalid login response."))
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        otpFlow = it.otpFlow.copy(
                            isLoading = false,
                            errorMessage = extractErrorMessage(err, "Verification failed.")
                        )
                    )
                }
            }
        }
    }

    fun refreshProfile() {
        viewModelScope.launch {
            val bearer = bearerOrNull() ?: return@launch
            val api = resolveApi() ?: return@launch
            _uiState.update { it.copy(isLoadingProfile = true) }
            runCatching { api.getMyProfile(bearer) }
                .onSuccess { bundle ->
                    authPrefs.updateCachedUser(bundle.user)
                    _uiState.update {
                        it.copy(
                            profileUser = bundle.user,
                            profilePosts = bundle.posts,
                            profileComments = bundle.comments,
                            blockedUsers = bundle.blockedUsers,
                            isLoadingProfile = false
                        )
                    }
                }
                .onFailure { err ->
                    if (err is HttpException && err.code() == 401) {
                        authPrefs.clear()
                    }
                    _uiState.update { it.copy(isLoadingProfile = false) }
                }
        }
    }

    fun updateProfile(bio: String, department: String) {
        viewModelScope.launch {
            val bearer = bearerOrNull() ?: return@launch
            val api = resolveApi() ?: return@launch
            runCatching { api.updateProfile(bearer, UpdateProfileRequestDto(bio = bio, department = department)) }
                .onSuccess { resp ->
                    resp.user?.let { updated ->
                        authPrefs.updateCachedUser(updated)
                        _uiState.update { it.copy(profileUser = updated, toastMessage = "Profile updated.") }
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(toastMessage = extractErrorMessage(err, "Could not update profile.")) }
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            val bearer = bearerOrNull()
            val api = resolveApi()
            if (bearer != null && api != null) {
                runCatching { api.logout(bearer) }
            }
            authPrefs.clear()
            _uiState.update {
                it.copy(
                    posts = emptyList(),
                    activePostDetail = null,
                    activePostComments = emptyList(),
                    profileUser = null,
                    profilePosts = emptyList(),
                    profileComments = emptyList(),
                    blockedUsers = emptyList(),
                    otpFlow = OtpFlowState(),
                    toastMessage = "Signed out."
                )
            }
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            val bearer = bearerOrNull() ?: return@launch
            val api = resolveApi() ?: return@launch
            runCatching { api.deleteAccount(bearer) }
                .onSuccess {
                    authPrefs.clear()
                    _uiState.update {
                        it.copy(
                            posts = emptyList(),
                            activePostDetail = null,
                            activePostComments = emptyList(),
                            profileUser = null,
                            profilePosts = emptyList(),
                            profileComments = emptyList(),
                            blockedUsers = emptyList(),
                            otpFlow = OtpFlowState(),
                            toastMessage = "Account permanently deleted."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(toastMessage = extractErrorMessage(err, "Could not delete account.")) }
                }
        }
    }

    // ==================== BLOCK / UNBLOCK USER ====================
    fun blockUser(userId: String, handle: String, onBlocked: () -> Unit = {}) {
        viewModelScope.launch {
            val bearer = bearerOrNull() ?: return@launch
            val api = resolveApi() ?: return@launch
            runCatching { api.blockUser(bearer, BlockUserRequestDto(userId)) }
                .onSuccess { resp ->
                    _uiState.update { state ->
                        state.copy(
                            blockedUsers = resp.blockedUsers,
                            posts = state.posts.filterNot { it.authorId == userId },
                            activePostComments = state.activePostComments.filterNot { it.authorId == userId },
                            toastMessage = "Blocked u/$handle"
                        )
                    }
                    onBlocked()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(toastMessage = extractErrorMessage(err, "Could not block user.")) }
                }
        }
    }

    fun unblockUser(userId: String) {
        viewModelScope.launch {
            val bearer = bearerOrNull() ?: return@launch
            val api = resolveApi() ?: return@launch
            runCatching { api.unblockUser(bearer, userId) }
                .onSuccess { resp ->
                    _uiState.update { state ->
                        state.copy(
                            blockedUsers = resp.blockedUsers,
                            toastMessage = "Unblocked."
                        )
                    }
                    refreshFeed()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(toastMessage = extractErrorMessage(err, "Could not unblock user.")) }
                }
        }
    }

    // ==================== TRUSTED-ACCOUNT CIBO CAFE REVIEWS ====================
    fun loadCafeReviews(cafeId: String) {
        viewModelScope.launch {
            val api = resolveApi() ?: return@launch
            val bearer = bearerOrNull()
            _uiState.update { it.copy(isLoadingCafeReviews = true) }
            runCatching { api.getCafeReviews(bearer, cafeId) }
                .onSuccess { resp ->
                    _uiState.update { state ->
                        state.copy(
                            cafeReviewsByCafeId = state.cafeReviewsByCafeId + (cafeId to resp),
                            isLoadingCafeReviews = false
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingCafeReviews = false) }
                }
        }
    }

    fun submitCafeReview(
        cafeId: String,
        tasteScore: Double,
        hygieneScore: Double,
        valueScore: Double,
        comment: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val bearer = bearerOrNull() ?: run {
                _uiState.update { it.copy(toastMessage = "Sign in required.") }
                return@launch
            }
            val api = resolveApi() ?: return@launch
            _uiState.update { it.copy(isSubmitting = true) }
            runCatching {
                api.upsertCafeReview(
                    bearer = bearer,
                    cafeId = cafeId,
                    request = UpsertCafeReviewRequestDto(
                        tasteScore = tasteScore,
                        hygieneScore = hygieneScore,
                        valueScore = valueScore,
                        comment = comment.trim()
                    )
                )
            }.onSuccess {
                _uiState.update { it.copy(isSubmitting = false, toastMessage = "Review published.") }
                onSuccess()
                loadCafeReviews(cafeId)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        toastMessage = extractErrorMessage(err, "Could not publish review.")
                    )
                }
            }
        }
    }

    fun deleteCafeReview(cafeId: String, reviewId: String) {
        viewModelScope.launch {
            val bearer = bearerOrNull() ?: return@launch
            val api = resolveApi() ?: return@launch
            runCatching { api.deleteCafeReview(bearer, cafeId, reviewId) }
                .onSuccess {
                    _uiState.update { it.copy(toastMessage = "Review deleted.") }
                    loadCafeReviews(cafeId)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(toastMessage = extractErrorMessage(err, "Could not delete review.")) }
                }
        }
    }

    // ==================== APP UPDATE CHECKER ====================
    fun checkForAppUpdates(silent: Boolean = false) {
        if (!BuildConfig.ENABLE_SELF_UPDATER) return
        viewModelScope.launch {
            val api = resolveApi() ?: return@launch
            _uiState.update { it.copy(appUpdate = it.appUpdate.copy(isChecking = true, lastCheckMessage = null)) }
            runCatching { api.getAppVersion() }
                .onSuccess { info: AppVersionResponseDto ->
                    val hasUpdate = info.latestVersionCode > BuildConfig.VERSION_CODE
                    val msg = if (hasUpdate) {
                        "Version ${info.latestVersionName} is available!"
                    } else if (!silent) {
                        "You are on the latest version (v${BuildConfig.VERSION_NAME})."
                    } else null
                    val resolvedDownloadUrl = info.downloadUrl
                        .ifBlank { "https://nust.ficer.org/downloads/latest.apk" }
                        .replace("://ficer.org/", "://nust.ficer.org/")
                        .replace("://www.ficer.org/", "://nust.ficer.org/")
                    _uiState.update {
                        it.copy(
                            appUpdate = AppUpdateState(
                                isChecking = false,
                                updateAvailable = hasUpdate,
                                latestVersionCode = info.latestVersionCode,
                                latestVersionName = info.latestVersionName,
                                downloadUrl = resolvedDownloadUrl,
                                releaseNotes = info.releaseNotes,
                                lastCheckMessage = msg
                            ),
                            toastMessage = if (!silent && msg != null) msg else it.toastMessage
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            appUpdate = it.appUpdate.copy(
                                isChecking = false,
                                lastCheckMessage = if (!silent) "Could not check for updates right now." else null
                            )
                        )
                    }
                }
        }
    }

    private suspend fun encodeCompressedImageBase64(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = getApplication<Application>().contentResolver
            val original = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@runCatching null
            val maxDim = 1080
            val scale = minOf(1f, maxDim.toFloat() / maxOf(original.width, original.height).coerceAtLeast(1))
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else original
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun extractErrorMessage(err: Throwable, fallback: String): String {
        if (err is HttpException) {
            val body = runCatching { err.response()?.errorBody()?.string() }.getOrNull().orEmpty()
            val parsed = runCatching { JSONObject(body).optString("error") }.getOrNull()
            if (!parsed.isNullOrBlank()) return parsed
        }
        return err.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
    }

    companion object {
        private val NUST_ALLOWED_DOMAINS = listOf(
            "nust.edu.pk",
            "seecs.edu.pk", "nbs.edu.pk", "smme.edu.pk", "sada.edu.pk", "scme.edu.pk",
            "nice.edu.pk", "igis.edu.pk", "iese.edu.pk", "scee.edu.pk", "s3h.edu.pk",
            "asab.edu.pk", "sns.edu.pk", "nshs.edu.pk", "sines.edu.pk", "rcms.edu.pk",
            "ceme.edu.pk", "mcs.edu.pk", "pnec.edu.pk", "cae.edu.pk", "mce.edu.pk",
            "nbc.edu.pk", "amc.edu.pk"
        )
    }
}
