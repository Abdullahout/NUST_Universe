package com.example.data.model

import com.example.data.local.AnnouncementEntity
import com.example.data.local.CafeEntity
import com.example.data.local.ClubEntity
import com.example.data.local.MenuItemEntity

data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
    val stopName: String? = null
)

data class Shuttle(
    val id: String,
    val name: String,
    val shuttleNumber: String = "",
    val routeName: String,
    val latitude: Double,
    val longitude: Double,
    val isActive: Boolean,
    val rawStatus: String = if (isActive) "Active" else "Stopped",
    val speedKmh: Double? = null,
    val lastUpdatedMs: Long? = null,
    val routeSchedule: String? = null,
    val routePath: List<RoutePoint> = emptyList()
)

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null
)

enum class ShuttleMovementTrend {
    APPROACHING,
    MOVING_AWAY,
    ACTIVE_UNKNOWN,
    STOPPED
}

enum class ShuttleOccupancyFeedback(
    val apiCode: String,
    val shortLabel: String,
    val seatsHint: String
) {
    PLENTY("PLENTY", "Plenty", "8+ free"),
    HALF("HALF", "Half", "4–7 free"),
    FEW("FEW", "1–2 Left", "Almost full"),
    FULL("FULL", "Full", "0 seats")
}

data class ShuttleSeatPrediction(
    val shuttleId: String,
    val busNumber: String,
    val seatAvailable: Boolean,
    val availabilityLabel: String, // "Yes" or "No"
    val pSeatAvailable: Double,
    val confidencePercent: Int,
    val confidence: String, // "High" | "Medium" | "Low"
    val estimatedFreeSeats: Int,
    val seatCapacity: Int = 13,
    val currentOrNextStop: String,
    val stopTemperature: Double,
    val stopHeatLabel: String, // "Cold" | "Warm" | "Hot"
    val modelStage: String,
    val trainingSamples: Int
)

data class SeatPredictionsSnapshot(
    val generatedAt: Long,
    val feedMode: String,
    val timeOfDayBusyness: Double,
    val modelStage: String,
    val trainingSamples: Int,
    val trainAccuracy: Double?,
    val terminalBaselineLoad: Double,
    val byShuttleId: Map<String, ShuttleSeatPrediction>,
    val byBusNumber: Map<String, ShuttleSeatPrediction>
)

data class ShuttleWithDistance(
    val shuttle: Shuttle,
    val distanceMeters: Double?,
    val estimatedMinutes: Int?,
    val movementTrend: ShuttleMovementTrend = ShuttleMovementTrend.STOPPED,
    val seatPrediction: ShuttleSeatPrediction? = null
)

enum class ShuttleFeedStatus {
    CONNECTING,
    LIVE_STREAM,
    POLLING,
    OFFLINE_ERROR
}

enum class ContributorRole(val displayLabel: String) {
    VERIFIED_TESTER("Verified Food Tester"),
    CLUB_ADMIN("Club & Society Admin")
}

data class ContributorSession(
    val token: String,
    val displayName: String,
    val email: String,
    val role: ContributorRole,
    val assignedClubId: String? = null
)

data class CafeWithMenu(
    val cafe: CafeEntity,
    val menuItems: List<MenuItemEntity>
)

data class ClubWithAnnouncements(
    val club: ClubEntity,
    val announcements: List<AnnouncementEntity>
)

data class DepartmentStat(
    val value: String,
    val label: String
)

data class DepartmentSection(
    val heading: String,
    val body: String
)

data class DepartmentProfile(
    val id: String,
    val shortCode: String,
    val name: String,
    val heroBadge: String,
    val heroTitle: String,
    val bannerImageKey: String,
    val stats: List<DepartmentStat>,
    val storyTitle: String,
    val storySubtitle: String,
    val sections: List<DepartmentSection>
)

sealed interface SyncBannerState {
    data object Idle : SyncBannerState
    data object Syncing : SyncBannerState
    data class Info(val message: String) : SyncBannerState
    data class Error(val message: String) : SyncBannerState
}
