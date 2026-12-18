package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.AnnouncementEntity
import com.example.data.local.CafeEntity
import com.example.data.local.ClubEntity
import com.example.data.local.DepartmentEntity
import com.example.data.local.H12SeedData
import com.example.data.local.MarcaEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.NustDatabase
import com.example.data.local.SessionPreferences
import com.example.data.model.CafeWithMenu
import com.example.data.model.ClubWithAnnouncements
import com.example.data.model.ContributorRole
import com.example.data.model.ContributorSession
import com.example.data.model.DepartmentProfile
import com.example.data.model.DepartmentSection
import com.example.data.model.DepartmentStat
import com.example.data.model.SeatPredictionsSnapshot
import com.example.data.model.ShuttleOccupancyFeedback
import com.example.data.model.ShuttleSeatPrediction
import com.example.data.remote.BackendApiFactory
import com.example.data.remote.CreateAnnouncementRequestDto
import com.example.data.remote.DepartmentSectionDto
import com.example.data.remote.DepartmentStatDto
import com.example.data.remote.LoginRequestDto
import com.example.data.remote.NustBackendApi
import com.example.data.remote.ShuttleFeedbackRequestDto
import com.example.data.remote.ShuttleSeatPredictionDto
import com.example.data.remote.SubmitVerifiedReviewRequestDto
import com.example.data.remote.UpsertMenuItemRequestDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class CampusRepository(
    private val database: NustDatabase,
    private val sessionPreferences: SessionPreferences,
    private val customBackendUrl: String = BuildConfig.NUST_API_BASE_URL,
    private val defaultAdminFeedbackKey: String = BuildConfig.ADMIN_FEEDBACK_KEY
) {
    private val cafeDao = database.cafeDao()
    private val clubDao = database.clubDao()
    private val marcaDao = database.marcaDao()
    private val departmentDao = database.departmentDao()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val statsListAdapter = moshi.adapter<List<DepartmentStatDto>>(
        Types.newParameterizedType(List::class.java, DepartmentStatDto::class.java)
    )
    private val sectionsListAdapter = moshi.adapter<List<DepartmentSectionDto>>(
        Types.newParameterizedType(List::class.java, DepartmentSectionDto::class.java)
    )

    val serverBaseUrl: Flow<String> = sessionPreferences.serverBaseUrlFlow.combine(
        flowOf(customBackendUrl)
    ) { saved, defaultUrl ->
        BackendApiFactory.normalizeBaseUrl(saved.ifBlank { defaultUrl })
    }

    val adminFeedbackKey: Flow<String> = sessionPreferences.adminFeedbackKeyFlow.combine(
        flowOf(defaultAdminFeedbackKey)
    ) { saved, defaultKey ->
        saved.ifBlank { defaultKey }
    }

    val selectedDepartmentId: Flow<String> = sessionPreferences.selectedDepartmentIdFlow

    val contributorSession: Flow<ContributorSession?> = sessionPreferences.sessionFlow

    suspend fun saveServerBaseUrl(url: String) = withContext(Dispatchers.IO) {
        sessionPreferences.saveServerBaseUrl(BackendApiFactory.normalizeBaseUrl(url))
    }

    suspend fun saveAdminFeedbackKey(key: String) = withContext(Dispatchers.IO) {
        sessionPreferences.saveAdminFeedbackKey(key)
    }

    suspend fun saveSelectedDepartmentId(departmentId: String) = withContext(Dispatchers.IO) {
        sessionPreferences.saveSelectedDepartmentId(departmentId)
    }

    private suspend fun resolveApi(): NustBackendApi? {
        val activeUrl = serverBaseUrl.first()
        return BackendApiFactory.createIfConfigured(activeUrl)
    }

    val departments: Flow<List<DepartmentProfile>> = departmentDao.observeAllDepartments().map { entities ->
        entities.map { entity -> entity.toDomain() }
    }

    val cafesWithMenus: Flow<List<CafeWithMenu>> = combine(
        cafeDao.observeAllCafes(),
        cafeDao.observeAllMenuItems()
    ) { cafes, items ->
        val grouped = items.groupBy { it.cafeId }
        cafes.map { cafe ->
            CafeWithMenu(
                cafe = cafe,
                menuItems = grouped[cafe.id].orEmpty()
            )
        }
    }

    fun observeCafeWithMenu(cafeId: String): Flow<CafeWithMenu?> = combine(
        cafeDao.observeCafeById(cafeId),
        cafeDao.observeMenuItemsForCafe(cafeId)
    ) { cafe, items ->
        cafe?.let { CafeWithMenu(it, items) }
    }

    val clubsWithAnnouncements: Flow<List<ClubWithAnnouncements>> = combine(
        clubDao.observeActiveClubs(),
        clubDao.observeAllAnnouncements()
    ) { clubs, announcements ->
        val grouped = announcements.groupBy { it.clubId }
        clubs.map { club ->
            ClubWithAnnouncements(
                club = club,
                announcements = grouped[club.id].orEmpty()
            )
        }
    }

    fun observeClubWithAnnouncements(clubId: String): Flow<ClubWithAnnouncements?> = combine(
        clubDao.observeClubById(clubId),
        clubDao.observeAnnouncementsForClub(clubId)
    ) { club, announcements ->
        club?.let { ClubWithAnnouncements(it, announcements) }
    }

    val marcas: Flow<List<MarcaEntity>> = marcaDao.observeAllMarcas()

    fun observeMarca(marcaId: String): Flow<MarcaEntity?> = marcaDao.observeMarcaById(marcaId)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (cafeDao.getCafeCount() == 0) {
            cafeDao.upsertCafes(H12SeedData.cafes)
            cafeDao.upsertMenuItems(H12SeedData.menuItems)
        }
        if (clubDao.getClubCount() == 0) {
            clubDao.upsertClubs(H12SeedData.clubs)
            clubDao.upsertAnnouncements(H12SeedData.announcements)
        }
        if (marcaDao.getMarcaCount() == 0) {
            marcaDao.upsertMarcas(H12SeedData.marcas)
        }
        if (departmentDao.getDepartmentCount() == 0) {
            departmentDao.upsertDepartments(H12SeedData.departments)
        }
    }

    suspend fun syncFromCustomBackend(): Result<String> = withContext(Dispatchers.IO) {
        val remote = resolveApi() ?: return@withContext Result.success(
            "Using pre-seeded H-12 catalog. Enter your server URL to sync live edits & shuttle seat predictions."
        )
        runCatching {
            val remoteCafes = remote.getCafes()
            cafeDao.deleteAllCafes()
            if (remoteCafes.isNotEmpty()) {
                cafeDao.upsertCafes(
                    remoteCafes.map { dto ->
                        CafeEntity(
                            id = dto.id,
                            shortCode = dto.shortCode,
                            name = dto.name,
                            zone = dto.zone,
                            openHours = dto.openHours,
                            priceTier = dto.priceTier,
                            overallRating = dto.overallRating,
                            tasteScore = dto.tasteScore,
                            hygieneScore = dto.hygieneScore,
                            valueScore = dto.valueScore,
                            verifiedBy = dto.verifiedBy,
                            lastVerifiedDate = dto.lastVerifiedDate,
                            reviewSummary = dto.reviewSummary,
                            bannerImageKey = dto.bannerImageUrl
                        )
                    }
                )
                val allMenuItems = remoteCafes.flatMap { cafeDto ->
                    cafeDto.menuItems.map { item ->
                        MenuItemEntity(
                            id = item.id,
                            cafeId = cafeDto.id,
                            category = item.category,
                            itemName = item.itemName,
                            pricePkr = item.pricePkr,
                            isAvailable = item.isAvailable,
                            testerNote = item.testerNote
                        )
                    }
                }
                if (allMenuItems.isNotEmpty()) {
                    cafeDao.upsertMenuItems(allMenuItems)
                }
            }

            val remoteClubs = remote.getClubs()
            clubDao.deleteAllClubs()
            if (remoteClubs.isNotEmpty()) {
                clubDao.upsertClubs(
                    remoteClubs.map { dto ->
                        ClubEntity(
                            id = dto.id,
                            acronym = dto.acronym,
                            name = dto.name,
                            category = dto.category,
                            description = dto.description,
                            schoolOrOffice = dto.schoolOrOffice,
                            isActive = dto.isActive,
                            contactEmail = dto.contactEmail
                        )
                    }
                )
                val allAnnouncements = remoteClubs.flatMap { clubDto ->
                    clubDto.announcements.map { ann ->
                        AnnouncementEntity(
                            id = ann.id,
                            clubId = clubDto.id,
                            title = ann.title,
                            body = ann.body,
                            publishedAt = ann.publishedAt,
                            eventDate = ann.eventDate,
                            venue = ann.venue,
                            isPinned = ann.isPinned,
                            actionUrl = ann.actionUrl
                        )
                    }
                }
                if (allAnnouncements.isNotEmpty()) {
                    clubDao.upsertAnnouncements(allAnnouncements)
                }
            }

            val remoteMarcas = remote.getMarcas()
            marcaDao.deleteAllMarcas()
            if (remoteMarcas.isNotEmpty()) {
                marcaDao.upsertMarcas(
                    remoteMarcas.map { dto ->
                        val primary = dto.photoUrls.firstOrNull().orEmpty()
                        val csv = dto.photoUrls.joinToString(",")
                        MarcaEntity(
                            id = dto.id,
                            name = dto.name,
                            zone = dto.zone,
                            summary = dto.summary,
                            bestTimeToVisit = dto.bestTimeToVisit,
                            latitude = dto.latitude,
                            longitude = dto.longitude,
                            primaryImageKey = primary,
                            galleryImageKeysCsv = csv
                        )
                    }
                )
            }

            val syncedDeptsCount = runCatching {
                val remoteDepts = remote.getDepartments()
                if (remoteDepts.isNotEmpty()) {
                    departmentDao.deleteAllDepartments()
                    departmentDao.upsertDepartments(
                        remoteDepts.map { dto ->
                            DepartmentEntity(
                                id = dto.id,
                                shortCode = dto.shortCode,
                                name = dto.name,
                                heroBadge = dto.heroBadge.ifBlank { "${dto.shortCode} • NUST H-12 ISLAMABAD" },
                                heroTitle = dto.heroTitle.ifBlank { "Welcome to NUST Universe" },
                                bannerImageKey = dto.bannerImageUrl,
                                statsJson = statsListAdapter.toJson(dto.stats),
                                storyTitle = dto.storyTitle.ifBlank { "The Story of ${dto.shortCode}" },
                                storySubtitle = dto.storySubtitle,
                                sectionsJson = sectionsListAdapter.toJson(dto.sections)
                            )
                        }
                    )
                }
                remoteDepts.size
            }.getOrDefault(0)

            "Synced $syncedDeptsCount depts, ${remoteCafes.size} cafes, ${remoteClubs.size} clubs & ${remoteMarcas.size} spots."
        }
    }

    suspend fun fetchShuttleSeatPredictions(): Result<SeatPredictionsSnapshot?> = withContext(Dispatchers.IO) {
        val remote = resolveApi() ?: return@withContext Result.success(null)
        runCatching {
            val dto = remote.getShuttlePredictions()
            val mapped = dto.predictions.map { it.toDomain() }
            SeatPredictionsSnapshot(
                generatedAt = dto.generatedAt,
                feedMode = dto.feedMode,
                timeOfDayBusyness = dto.timeOfDayBusyness,
                modelStage = dto.modelStage,
                trainingSamples = dto.trainingSamples,
                trainAccuracy = dto.trainAccuracy,
                terminalBaselineLoad = dto.terminalBaselineLoad,
                byShuttleId = mapped.associateBy { it.shuttleId },
                byBusNumber = mapped.filter { it.busNumber.isNotBlank() }.associateBy { it.busNumber }
            )
        }
    }

    suspend fun submitShuttleSeatFeedback(
        shuttleId: String,
        busNumber: String,
        feedback: ShuttleOccupancyFeedback
    ): Result<ShuttleSeatPrediction?> = withContext(Dispatchers.IO) {
        if (!BuildConfig.IS_ADMIN_BUILD) {
            return@withContext Result.failure(IllegalStateException("Seat feedback is restricted to the Admin App."))
        }
        val remote = resolveApi() ?: return@withContext Result.failure(
            IllegalStateException("Set your 24/7 Server URL in the top-right Sync panel first.")
        )
        val key = adminFeedbackKey.first().trim()
        if (key.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Enter your Admin Feedback Key in the top-right Sync panel first.")
            )
        }
        runCatching {
            val resp = remote.submitShuttleFeedback(
                adminKey = key,
                request = ShuttleFeedbackRequestDto(
                    shuttleId = shuttleId,
                    busNumber = busNumber,
                    occupancyLevel = feedback.apiCode
                )
            )
            resp.prediction?.toDomain()
        }
    }

    suspend fun signInContributor(email: String, password: String): Result<ContributorSession> =
        withContext(Dispatchers.IO) {
            val remote = resolveApi() ?: return@withContext Result.failure(
                IllegalStateException(
                    "Set your server URL above (e.g., https://your-host.up.railway.app or http://192.168.1.12:8080) to connect."
                )
            )
            runCatching {
                val resp = remote.login(LoginRequestDto(email = email.trim(), password = password))
                val role = when (resp.role.uppercase(Locale.US)) {
                    "VERIFIED_TESTER" -> ContributorRole.VERIFIED_TESTER
                    "CLUB_ADMIN" -> ContributorRole.CLUB_ADMIN
                    else -> throw IllegalArgumentException("Unsupported contributor role: ${resp.role}")
                }
                val session = ContributorSession(
                    token = resp.token,
                    displayName = resp.displayName,
                    email = email.trim(),
                    role = role,
                    assignedClubId = resp.assignedClubId
                )
                sessionPreferences.saveSession(session)
                session
            }
        }

    suspend fun signOutContributor() = withContext(Dispatchers.IO) {
        sessionPreferences.clearSession()
    }

    suspend fun submitMenuItem(
        cafeId: String,
        category: String,
        itemName: String,
        pricePkr: Int,
        isAvailable: Boolean,
        testerNote: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val session = contributorSession.first()
            ?: return@withContext Result.failure(IllegalStateException("Verified Tester sign-in required."))
        if (session.role != ContributorRole.VERIFIED_TESTER) {
            return@withContext Result.failure(IllegalStateException("Only Verified Food Testers can edit Cibo menus."))
        }
        val remote = resolveApi()
            ?: return@withContext Result.failure(IllegalStateException("Server URL is not configured."))

        runCatching {
            val created = remote.upsertMenuItem(
                bearerToken = "Bearer ${session.token}",
                cafeId = cafeId,
                request = UpsertMenuItemRequestDto(
                    category = category.trim(),
                    itemName = itemName.trim(),
                    pricePkr = pricePkr,
                    isAvailable = isAvailable,
                    testerNote = testerNote.trim()
                )
            )
            cafeDao.upsertMenuItem(
                MenuItemEntity(
                    id = created.id,
                    cafeId = cafeId,
                    category = created.category,
                    itemName = created.itemName,
                    pricePkr = created.pricePkr,
                    isAvailable = created.isAvailable,
                    testerNote = created.testerNote
                )
            )
        }
    }

    suspend fun submitVerifiedReview(
        cafeId: String,
        tasteScore: Double,
        hygieneScore: Double,
        valueScore: Double,
        reviewSummary: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val session = contributorSession.first()
            ?: return@withContext Result.failure(IllegalStateException("Verified Tester sign-in required."))
        if (session.role != ContributorRole.VERIFIED_TESTER) {
            return@withContext Result.failure(IllegalStateException("Only Verified Food Testers can publish ratings."))
        }
        val remote = resolveApi()
            ?: return@withContext Result.failure(IllegalStateException("Server URL is not configured."))

        runCatching {
            val updated = remote.submitVerifiedReview(
                bearerToken = "Bearer ${session.token}",
                cafeId = cafeId,
                request = SubmitVerifiedReviewRequestDto(
                    tasteScore = tasteScore,
                    hygieneScore = hygieneScore,
                    valueScore = valueScore,
                    reviewSummary = reviewSummary.trim()
                )
            )
            val roundedOverall = ((tasteScore + hygieneScore + valueScore) / 3.0 * 10.0).roundToInt() / 10.0
            val formattedDate = SimpleDateFormat("MMM yyyy", Locale.US).format(Date())
            cafeDao.updateVerifiedReview(
                cafeId = cafeId,
                overallRating = updated.overallRating.takeIf { it > 0.0 } ?: roundedOverall,
                tasteScore = updated.tasteScore,
                hygieneScore = updated.hygieneScore,
                valueScore = updated.valueScore,
                verifiedBy = updated.verifiedBy.ifBlank { session.displayName },
                lastVerifiedDate = updated.lastVerifiedDate.ifBlank { formattedDate },
                reviewSummary = updated.reviewSummary
            )
        }
    }

    suspend fun publishClubAnnouncement(
        clubId: String,
        title: String,
        body: String,
        eventDate: String,
        venue: String,
        isPinned: Boolean,
        actionUrl: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val session = contributorSession.first()
            ?: return@withContext Result.failure(IllegalStateException("Club Admin sign-in required."))
        if (session.role != ContributorRole.CLUB_ADMIN) {
            return@withContext Result.failure(IllegalStateException("Only authorized Club Admins can post announcements."))
        }
        if (session.assignedClubId != null && session.assignedClubId != clubId) {
            return@withContext Result.failure(IllegalStateException("Your account is authorized only for your assigned society."))
        }
        val remote = resolveApi()
            ?: return@withContext Result.failure(IllegalStateException("Server URL is not configured."))

        runCatching {
            val created = remote.publishAnnouncement(
                bearerToken = "Bearer ${session.token}",
                clubId = clubId,
                request = CreateAnnouncementRequestDto(
                    title = title.trim(),
                    body = body.trim(),
                    eventDate = eventDate.trim(),
                    venue = venue.trim(),
                    isPinned = isPinned,
                    actionUrl = actionUrl?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            clubDao.upsertAnnouncement(
                AnnouncementEntity(
                    id = created.id,
                    clubId = clubId,
                    title = created.title,
                    body = created.body,
                    publishedAt = created.publishedAt,
                    eventDate = created.eventDate,
                    venue = created.venue,
                    isPinned = created.isPinned,
                    actionUrl = created.actionUrl
                )
            )
        }
    }

    suspend fun deleteClubAnnouncement(clubId: String, announcementId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val session = contributorSession.first()
                ?: return@withContext Result.failure(IllegalStateException("Club Admin sign-in required."))
            if (session.role != ContributorRole.CLUB_ADMIN) {
                return@withContext Result.failure(IllegalStateException("Only Club Admins can delete announcements."))
            }
            val remote = resolveApi()
                ?: return@withContext Result.failure(IllegalStateException("Server URL is not configured."))

            runCatching {
                remote.deleteAnnouncement(
                    bearerToken = "Bearer ${session.token}",
                    clubId = clubId,
                    announcementId = announcementId
                )
                clubDao.deleteAnnouncementById(announcementId)
            }
        }

    private fun DepartmentEntity.toDomain(): DepartmentProfile {
        val parsedStats = runCatching {
            statsListAdapter.fromJson(statsJson).orEmpty()
                .map { DepartmentStat(it.value, it.label) }
        }.getOrDefault(emptyList())
        val parsedSections = runCatching {
            sectionsListAdapter.fromJson(sectionsJson).orEmpty()
                .map { DepartmentSection(it.heading, it.body) }
        }.getOrDefault(emptyList())
        return DepartmentProfile(
            id = id,
            shortCode = shortCode,
            name = name,
            heroBadge = heroBadge,
            heroTitle = heroTitle,
            bannerImageKey = bannerImageKey,
            stats = parsedStats,
            storyTitle = storyTitle,
            storySubtitle = storySubtitle,
            sections = parsedSections
        )
    }

    private fun ShuttleSeatPredictionDto.toDomain(): ShuttleSeatPrediction = ShuttleSeatPrediction(
        shuttleId = shuttleId,
        busNumber = busNumber,
        seatAvailable = seatAvailable,
        availabilityLabel = availabilityLabel.ifBlank { if (seatAvailable) "Yes" else "No" },
        pSeatAvailable = pSeatAvailable,
        confidencePercent = confidencePercent,
        confidence = confidence,
        estimatedFreeSeats = estimatedFreeSeats,
        seatCapacity = seatCapacity,
        currentOrNextStop = currentOrNextStop,
        stopTemperature = stopTemperature,
        stopHeatLabel = stopHeatLabel,
        modelStage = modelStage,
        trainingSamples = trainingSamples
    )
}
