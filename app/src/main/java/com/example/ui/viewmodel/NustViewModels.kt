package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MarcaEntity
import com.example.data.local.NustDatabase
import com.example.data.local.SessionPreferences
import com.example.data.location.GeoUtils
import com.example.data.location.LocationTracker
import com.example.data.model.CafeWithMenu
import com.example.data.model.ClubWithAnnouncements
import com.example.data.model.ContributorSession
import com.example.data.model.DepartmentProfile
import com.example.data.model.SeatPredictionsSnapshot
import com.example.data.model.Shuttle
import com.example.data.model.ShuttleFeedStatus
import com.example.data.model.ShuttleMovementTrend
import com.example.data.model.ShuttleOccupancyFeedback
import com.example.data.model.ShuttleWithDistance
import com.example.data.model.UserLocation
import com.example.data.remote.ShuttleFeedSnapshot
import com.example.data.remote.ShuttleRtdbService
import com.example.data.repository.CampusRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ShuttlesUiState(
    val shuttlesWithDistance: List<ShuttleWithDistance> = emptyList(),
    val activeShuttleCount: Int = 0,
    val closestActiveShuttle: ShuttleWithDistance? = null,
    val userLocation: UserLocation? = null,
    val hasLocationPermission: Boolean = false,
    val selectedShuttleId: String? = null,
    val feedStatus: ShuttleFeedStatus = ShuttleFeedStatus.CONNECTING,
    val lastSyncedMs: Long? = null,
    val errorMessage: String? = null,
    val isRefreshing: Boolean = false,
    val seatPredictions: SeatPredictionsSnapshot? = null,
    val isSeatBackendConfigured: Boolean = false,
    val seatBackendError: String? = null,
    val submittingFeedbackShuttleId: String? = null,
    val feedbackStatusMessage: String? = null
)

private data class ShuttleMotionTrack(
    val prevLat: Double,
    val prevLng: Double,
    val anchorLat: Double,
    val anchorLng: Double,
    val hasMoved: Boolean,
    val lastKnownTrend: ShuttleMovementTrend = ShuttleMovementTrend.ACTIVE_UNKNOWN
)

private data class SeatBackendState(
    val snapshot: SeatPredictionsSnapshot? = null,
    val isConfigured: Boolean = false,
    val error: String? = null,
    val submittingShuttleId: String? = null,
    val feedbackMessage: String? = null
)

class ShuttlesViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val rtdbService = ShuttleRtdbService()
    private val locationTracker = LocationTracker(application)
    private val campusRepository = CampusRepository(
        database = NustDatabase.getInstance(application),
        sessionPreferences = SessionPreferences(application)
    )

    private val feedSnapshot = MutableStateFlow(
        ShuttleFeedSnapshot(
            shuttles = emptyList(),
            status = ShuttleFeedStatus.CONNECTING,
            lastSyncedMs = null
        )
    )
    private val motionTracks = MutableStateFlow<Map<String, ShuttleMotionTrack>>(emptyMap())
    private val userLocation = MutableStateFlow<UserLocation?>(null)
    private val hasLocationPermission = MutableStateFlow(false)
    private val selectedShuttleId = MutableStateFlow<String?>(null)
    private val isRefreshing = MutableStateFlow(false)
    private val seatBackendState = MutableStateFlow(SeatBackendState())

    private var locationJob: Job? = null
    private var seatPollJob: Job? = null

    val uiState: StateFlow<ShuttlesUiState> = combine(
        combine(feedSnapshot, motionTracks, userLocation) { snapshot, tracks, location ->
            Triple(snapshot, tracks, location)
        },
        combine(hasLocationPermission, selectedShuttleId, isRefreshing) { hasPerm, selectedId, refreshing ->
            Triple(hasPerm, selectedId, refreshing)
        },
        seatBackendState
    ) { (snapshot, tracks, location), (hasPerm, selectedId, refreshing), seatState ->
        val predSnap = seatState.snapshot
        val enriched = snapshot.shuttles.map { shuttle ->
            val distance = location?.let {
                GeoUtils.distanceMeters(it.latitude, it.longitude, shuttle.latitude, shuttle.longitude)
            }
            val eta = distance?.let { GeoUtils.estimateShuttleMinutes(it, shuttle.speedKmh) }
            val trend = computeMovementTrend(
                shuttle = shuttle,
                track = tracks[shuttle.id],
                userLocation = location
            )
            val prediction = predSnap?.byShuttleId?.get(shuttle.id)
                ?: shuttle.shuttleNumber.takeIf { it.isNotBlank() }?.let { predSnap?.byBusNumber?.get(it) }

            ShuttleWithDistance(
                shuttle = shuttle,
                distanceMeters = distance,
                estimatedMinutes = eta,
                movementTrend = trend,
                seatPrediction = prediction
            )
        }.sortedWith(
            compareByDescending<ShuttleWithDistance> { it.shuttle.isActive }
                .thenBy { it.distanceMeters ?: Double.MAX_VALUE }
                .thenBy { it.shuttle.name }
        )

        val activeList = enriched.filter { it.shuttle.isActive }
        val targetPool = activeList.ifEmpty { enriched }
        val closestShuttle = if (location != null) {
            targetPool.minByOrNull { it.distanceMeters ?: Double.MAX_VALUE }
        } else {
            targetPool.firstOrNull()
        }

        ShuttlesUiState(
            shuttlesWithDistance = enriched,
            activeShuttleCount = activeList.size,
            closestActiveShuttle = closestShuttle,
            userLocation = location,
            hasLocationPermission = hasPerm,
            selectedShuttleId = selectedId,
            feedStatus = snapshot.status,
            lastSyncedMs = snapshot.lastSyncedMs,
            errorMessage = snapshot.errorMessage,
            isRefreshing = refreshing,
            seatPredictions = predSnap,
            isSeatBackendConfigured = seatState.isConfigured,
            seatBackendError = seatState.error,
            submittingFeedbackShuttleId = seatState.submittingShuttleId,
            feedbackStatusMessage = seatState.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShuttlesUiState()
    )

    init {
        viewModelScope.launch {
            rtdbService.observeShuttleFeed().collect { snapshot ->
                updateMotionTracks(snapshot.shuttles)
                feedSnapshot.value = snapshot
            }
        }
        viewModelScope.launch {
            campusRepository.serverBaseUrl
                .distinctUntilChanged()
                .collect { url ->
                    val configured = url.startsWith("http://") || url.startsWith("https://")
                    seatBackendState.value = seatBackendState.value.copy(
                        isConfigured = configured,
                        error = if (configured) null else null
                    )
                    restartSeatPredictionPolling(configured)
                }
        }
    }

    private fun restartSeatPredictionPolling(configured: Boolean) {
        seatPollJob?.cancel()
        seatPollJob = null
        if (!configured) {
            seatBackendState.value = seatBackendState.value.copy(snapshot = null, error = null)
            return
        }
        seatPollJob = viewModelScope.launch {
            while (isActive) {
                fetchSeatPredictionsOnce()
                delay(SEAT_PREDICTION_POLL_MS)
            }
        }
    }

    private suspend fun fetchSeatPredictionsOnce() {
        val result = campusRepository.fetchShuttleSeatPredictions()
        result.fold(
            onSuccess = { snap ->
                seatBackendState.value = seatBackendState.value.copy(
                    snapshot = snap,
                    error = null
                )
            },
            onFailure = { err ->
                seatBackendState.value = seatBackendState.value.copy(
                    error = err.localizedMessage ?: "Seat prediction server unreachable"
                )
            }
        )
    }

    fun submitAdminSeatFeedback(shuttle: Shuttle, feedback: ShuttleOccupancyFeedback) {
        if (seatBackendState.value.submittingShuttleId != null) return
        viewModelScope.launch {
            seatBackendState.value = seatBackendState.value.copy(
                submittingShuttleId = shuttle.id,
                feedbackMessage = null
            )
            val result = campusRepository.submitShuttleSeatFeedback(
                shuttleId = shuttle.id,
                busNumber = shuttle.shuttleNumber,
                feedback = feedback
            )
            result.fold(
                onSuccess = { updatedPred ->
                    val sampleTxt = updatedPred?.let { " (${it.trainingSamples} samples • ${it.modelStage})" }.orEmpty()
                    seatBackendState.value = seatBackendState.value.copy(
                        submittingShuttleId = null,
                        feedbackMessage = "Trained ${shuttle.name}: ${feedback.shortLabel}$sampleTxt"
                    )
                    fetchSeatPredictionsOnce()
                },
                onFailure = { err ->
                    seatBackendState.value = seatBackendState.value.copy(
                        submittingShuttleId = null,
                        feedbackMessage = err.localizedMessage ?: "Could not submit seat feedback."
                    )
                }
            )
        }
    }

    fun clearFeedbackStatusMessage() {
        seatBackendState.value = seatBackendState.value.copy(feedbackMessage = null)
    }

    private fun updateMotionTracks(shuttles: List<Shuttle>) {
        if (shuttles.isEmpty()) return
        val currentTracks = motionTracks.value.toMutableMap()
        val currentUserLoc = userLocation.value

        shuttles.forEach { shuttle ->
            val existing = currentTracks[shuttle.id]
            if (existing == null) {
                currentTracks[shuttle.id] = ShuttleMotionTrack(
                    prevLat = shuttle.latitude,
                    prevLng = shuttle.longitude,
                    anchorLat = shuttle.latitude,
                    anchorLng = shuttle.longitude,
                    hasMoved = false
                )
            } else if (!shuttle.isActive) {
                currentTracks[shuttle.id] = existing.copy(
                    anchorLat = shuttle.latitude,
                    anchorLng = shuttle.longitude,
                    lastKnownTrend = ShuttleMovementTrend.STOPPED
                )
            } else {
                val movedMeters = GeoUtils.distanceMeters(
                    existing.anchorLat,
                    existing.anchorLng,
                    shuttle.latitude,
                    shuttle.longitude
                )
                if (movedMeters >= MIN_MOVEMENT_METERS) {
                    val updatedTrend = if (currentUserLoc != null) {
                        val prevDist = GeoUtils.distanceMeters(
                            currentUserLoc.latitude,
                            currentUserLoc.longitude,
                            existing.anchorLat,
                            existing.anchorLng
                        )
                        val curDist = GeoUtils.distanceMeters(
                            currentUserLoc.latitude,
                            currentUserLoc.longitude,
                            shuttle.latitude,
                            shuttle.longitude
                        )
                        when {
                            curDist - prevDist <= -DIRECTION_DELTA_METERS -> ShuttleMovementTrend.APPROACHING
                            curDist - prevDist >= DIRECTION_DELTA_METERS -> ShuttleMovementTrend.MOVING_AWAY
                            else -> existing.lastKnownTrend
                        }
                    } else {
                        existing.lastKnownTrend
                    }
                    currentTracks[shuttle.id] = ShuttleMotionTrack(
                        prevLat = existing.anchorLat,
                        prevLng = existing.anchorLng,
                        anchorLat = shuttle.latitude,
                        anchorLng = shuttle.longitude,
                        hasMoved = true,
                        lastKnownTrend = updatedTrend
                    )
                }
            }
        }
        motionTracks.value = currentTracks
    }

    private fun computeMovementTrend(
        shuttle: Shuttle,
        track: ShuttleMotionTrack?,
        userLocation: UserLocation?
    ): ShuttleMovementTrend {
        if (!shuttle.isActive) return ShuttleMovementTrend.STOPPED
        if (userLocation == null || track == null || !track.hasMoved) {
            return ShuttleMovementTrend.ACTIVE_UNKNOWN
        }
        val prevDist = GeoUtils.distanceMeters(
            userLocation.latitude,
            userLocation.longitude,
            track.prevLat,
            track.prevLng
        )
        val curDist = GeoUtils.distanceMeters(
            userLocation.latitude,
            userLocation.longitude,
            shuttle.latitude,
            shuttle.longitude
        )
        val delta = curDist - prevDist
        return when {
            delta <= -DIRECTION_DELTA_METERS -> ShuttleMovementTrend.APPROACHING
            delta >= DIRECTION_DELTA_METERS -> ShuttleMovementTrend.MOVING_AWAY
            track.lastKnownTrend == ShuttleMovementTrend.APPROACHING ||
                track.lastKnownTrend == ShuttleMovementTrend.MOVING_AWAY -> track.lastKnownTrend
            else -> ShuttleMovementTrend.ACTIVE_UNKNOWN
        }
    }

    fun onLocationPermissionChanged(fineGranted: Boolean, coarseGranted: Boolean) {
        val granted = fineGranted || coarseGranted
        hasLocationPermission.value = granted
        if (granted) {
            if (locationJob?.isActive == true) return
            locationJob = viewModelScope.launch {
                locationTracker.observeUserLocation(highAccuracy = fineGranted)
                    .catch { /* Keep last known location safely */ }
                    .collect { loc -> userLocation.value = loc }
            }
        } else {
            locationJob?.cancel()
            locationJob = null
            userLocation.value = null
        }
    }

    fun selectShuttle(shuttleId: String?) {
        selectedShuttleId.value = shuttleId
    }

    fun refreshNow() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            val snapshot = rtdbService.fetchOnce()
            if (snapshot.status != ShuttleFeedStatus.OFFLINE_ERROR || feedSnapshot.value.shuttles.isEmpty()) {
                updateMotionTracks(snapshot.shuttles)
                feedSnapshot.value = snapshot
            } else {
                feedSnapshot.value = snapshot.copy(shuttles = feedSnapshot.value.shuttles)
            }
            if (seatBackendState.value.isConfigured) {
                fetchSeatPredictionsOnce()
            }
            isRefreshing.value = false
        }
    }

    companion object {
        private const val MIN_MOVEMENT_METERS = 4.0
        private const val DIRECTION_DELTA_METERS = 1.5
        private const val SEAT_PREDICTION_POLL_MS = 6_000L
    }
}

class CampusViewModel(
    private val repository: CampusRepository
) : ViewModel() {

    val serverBaseUrl: StateFlow<String> = repository.serverBaseUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val adminFeedbackKey: StateFlow<String> = repository.adminFeedbackKey
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val contributorSession: StateFlow<ContributorSession?> = repository.contributorSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val departments: StateFlow<List<DepartmentProfile>> = repository.departments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedDepartment: StateFlow<DepartmentProfile?> = combine(
        repository.departments,
        repository.selectedDepartmentId
    ) { allDepts, savedId ->
        allDepts.firstOrNull { it.id == savedId }
            ?: allDepts.firstOrNull { it.shortCode.equals("SMME", ignoreCase = true) }
            ?: allDepts.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // Cibo filters
    private val _cafeQuery = MutableStateFlow("")
    val cafeQuery: StateFlow<String> = _cafeQuery.asStateFlow()

    val filteredCafes: StateFlow<List<CafeWithMenu>> = combine(
        repository.cafesWithMenus,
        _cafeQuery
    ) { cafes, query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            cafes
        } else {
            cafes.filter { item ->
                item.cafe.name.contains(trimmed, ignoreCase = true) ||
                    item.cafe.shortCode.contains(trimmed, ignoreCase = true) ||
                    item.cafe.zone.contains(trimmed, ignoreCase = true) ||
                    item.menuItems.any { it.itemName.contains(trimmed, ignoreCase = true) }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Clubs filters
    private val _clubQuery = MutableStateFlow("")
    val clubQuery: StateFlow<String> = _clubQuery.asStateFlow()

    private val _selectedClubCategory = MutableStateFlow("All")
    val selectedClubCategory: StateFlow<String> = _selectedClubCategory.asStateFlow()

    val filteredClubs: StateFlow<List<ClubWithAnnouncements>> = combine(
        repository.clubsWithAnnouncements,
        _clubQuery,
        _selectedClubCategory
    ) { clubs, query, category ->
        val trimmed = query.trim()
        clubs.filter { item ->
            val matchesCategory = category == "All" || item.club.category.equals(category, ignoreCase = true)
            val matchesQuery = trimmed.isEmpty() ||
                item.club.name.contains(trimmed, ignoreCase = true) ||
                item.club.acronym.contains(trimmed, ignoreCase = true) ||
                item.club.description.contains(trimmed, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Marcas filters
    private val _marcaQuery = MutableStateFlow("")
    val marcaQuery: StateFlow<String> = _marcaQuery.asStateFlow()

    private val _selectedMarcaZone = MutableStateFlow("All")
    val selectedMarcaZone: StateFlow<String> = _selectedMarcaZone.asStateFlow()

    val filteredMarcas: StateFlow<List<MarcaEntity>> = combine(
        repository.marcas,
        _marcaQuery,
        _selectedMarcaZone
    ) { spots, query, zone ->
        val trimmed = query.trim()
        spots.filter { spot ->
            val matchesZone = zone == "All" || spot.zone.equals(zone, ignoreCase = true)
            val matchesQuery = trimmed.isEmpty() ||
                spot.name.contains(trimmed, ignoreCase = true) ||
                spot.zone.contains(trimmed, ignoreCase = true) ||
                spot.summary.contains(trimmed, ignoreCase = true)
            matchesZone && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            syncCampusData(silent = true)
        }
    }

    fun selectDepartment(departmentId: String) {
        viewModelScope.launch {
            repository.saveSelectedDepartmentId(departmentId)
        }
    }

    fun saveServerConfigAndSync(url: String, adminKey: String) {
        viewModelScope.launch {
            repository.saveServerBaseUrl(url)
            repository.saveAdminFeedbackKey(adminKey)
            syncCampusData(silent = false)
        }
    }

    fun observeCafe(cafeId: String): Flow<CafeWithMenu?> = repository.observeCafeWithMenu(cafeId)
    fun observeClub(clubId: String): Flow<ClubWithAnnouncements?> = repository.observeClubWithAnnouncements(clubId)
    fun observeMarca(marcaId: String): Flow<MarcaEntity?> = repository.observeMarca(marcaId)

    fun updateCafeQuery(query: String) {
        _cafeQuery.value = query
    }

    fun updateClubQuery(query: String) {
        _clubQuery.value = query
    }

    fun selectClubCategory(category: String) {
        _selectedClubCategory.value = category
    }

    fun updateMarcaQuery(query: String) {
        _marcaQuery.value = query
    }

    fun selectMarcaZone(zone: String) {
        _selectedMarcaZone.value = zone
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun syncCampusData(silent: Boolean = false) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.syncFromCustomBackend()
            if (!silent) {
                _statusMessage.value = result.fold(
                    onSuccess = { it },
                    onFailure = { "Sync failed: ${it.localizedMessage ?: "Unable to reach custom backend."}" }
                )
            }
            _isSyncing.value = false
        }
    }

    fun signInContributor(email: String, password: String, onSuccess: () -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            _authError.value = "Please enter both your email and password."
            return
        }
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            val result = repository.signInContributor(email, password)
            _isAuthenticating.value = false
            result.fold(
                onSuccess = { session ->
                    _statusMessage.value = "Signed in as ${session.displayName} (${session.role.displayLabel})."
                    onSuccess()
                },
                onFailure = { err ->
                    _authError.value = err.localizedMessage ?: "Sign-in failed."
                }
            )
        }
    }

    fun signOutContributor() {
        viewModelScope.launch {
            repository.signOutContributor()
            _statusMessage.value = "Signed out of Contributor Portal."
        }
    }

    fun submitMenuItem(
        cafeId: String,
        category: String,
        itemName: String,
        pricePkr: Int,
        isAvailable: Boolean,
        testerNote: String,
        onComplete: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.submitMenuItem(cafeId, category, itemName, pricePkr, isAvailable, testerNote)
            result.fold(
                onSuccess = {
                    _statusMessage.value = "Menu item published to Cibo."
                    onComplete(true, "Menu item published.")
                },
                onFailure = { err ->
                    onComplete(false, err.localizedMessage ?: "Could not publish menu item.")
                }
            )
        }
    }

    fun submitVerifiedReview(
        cafeId: String,
        tasteScore: Double,
        hygieneScore: Double,
        valueScore: Double,
        reviewSummary: String,
        onComplete: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.submitVerifiedReview(cafeId, tasteScore, hygieneScore, valueScore, reviewSummary)
            result.fold(
                onSuccess = {
                    _statusMessage.value = "Verified tester rating updated."
                    onComplete(true, "Verified rating updated.")
                },
                onFailure = { err ->
                    onComplete(false, err.localizedMessage ?: "Could not submit review.")
                }
            )
        }
    }

    fun publishAnnouncement(
        clubId: String,
        title: String,
        body: String,
        eventDate: String,
        venue: String,
        isPinned: Boolean,
        actionUrl: String?,
        onComplete: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.publishClubAnnouncement(
                clubId = clubId,
                title = title,
                body = body,
                eventDate = eventDate,
                venue = venue,
                isPinned = isPinned,
                actionUrl = actionUrl
            )
            result.fold(
                onSuccess = {
                    _statusMessage.value = "Official announcement published."
                    onComplete(true, "Announcement published.")
                },
                onFailure = { err ->
                    onComplete(false, err.localizedMessage ?: "Could not publish announcement.")
                }
            )
        }
    }

    fun deleteAnnouncement(clubId: String, announcementId: String) {
        viewModelScope.launch {
            val result = repository.deleteClubAnnouncement(clubId, announcementId)
            _statusMessage.value = result.fold(
                onSuccess = { "Announcement removed." },
                onFailure = { it.localizedMessage ?: "Could not delete announcement." }
            )
        }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = NustDatabase.getInstance(application)
                    val prefs = SessionPreferences(application)
                    val repo = CampusRepository(db, prefs)
                    return CampusViewModel(repo) as T
                }
            }
    }
}
