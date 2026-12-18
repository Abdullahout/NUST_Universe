package com.example.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.example.data.model.UserLocation
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object H12CampusCoords {
    const val CENTER_LAT = 33.6425
    const val CENTER_LNG = 72.9910
    const val DEFAULT_ZOOM = 15.8
}

object GeoUtils {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_METERS * c
    }

    fun formatDistance(distanceMeters: Double): String {
        return if (distanceMeters < 1000.0) {
            "${distanceMeters.roundToInt()} m"
        } else {
            String.format(Locale.US, "%.2f km", distanceMeters / 1000.0)
        }
    }

    /**
     * Estimates campus shuttle arrival time assuming ~22 km/h average internal H-12 shuttle speed
     * (or uses live speed if available and > 5 km/h).
     */
    fun estimateShuttleMinutes(distanceMeters: Double, speedKmh: Double? = null): Int {
        val effectiveKmh = if (speedKmh != null && speedKmh >= 5.0) speedKmh else 22.0
        val metersPerMin = (effectiveKmh * 1000.0) / 60.0
        return (distanceMeters / metersPerMin).roundToInt().coerceAtLeast(1)
    }
}

class LocationTracker(context: Context) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context.applicationContext)

    @SuppressLint("MissingPermission")
    fun observeUserLocation(highAccuracy: Boolean): Flow<UserLocation> = callbackFlow {
        // Emit last known location immediately for responsive first fix
        fusedClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                trySend(
                    UserLocation(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        accuracyMeters = if (location.hasAccuracy()) location.accuracy else null
                    )
                )
            }
        }

        val request = LocationRequest.Builder(
            if (highAccuracy) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            4_000L
        )
            .setMinUpdateIntervalMillis(2_000L)
            .setMinUpdateDistanceMeters(3f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                trySend(
                    UserLocation(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null
                    )
                )
            }
        }

        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            .addOnFailureListener { close(it) }

        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }
}
