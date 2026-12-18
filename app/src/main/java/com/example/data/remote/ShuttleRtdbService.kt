package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.RoutePoint
import com.example.data.model.Shuttle
import com.example.data.model.ShuttleFeedStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ShuttleFeedSnapshot(
    val shuttles: List<Shuttle>,
    val status: ShuttleFeedStatus,
    val lastSyncedMs: Long?,
    val errorMessage: String? = null
)

class ShuttleRtdbService(
    private val baseUrl: String = BuildConfig.SHUTTLES_RTDB_URL
) {
    private val restClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val streamClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .build()

    private val jsonEndpoint: String
        get() = "${baseUrl.trimEnd('/')}/.json"

    suspend fun fetchOnce(): ShuttleFeedSnapshot {
        val request = Request.Builder()
            .url(jsonEndpoint)
            .header("Accept", "application/json")
            .build()
        return try {
            restClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val msg = if (response.code == 401 || response.code == 403) {
                        "NUST Shuttle RTDB returned HTTP ${response.code}. Check database read permissions."
                    } else {
                        "Shuttle feed returned HTTP ${response.code}."
                    }
                    return ShuttleFeedSnapshot(
                        shuttles = emptyList(),
                        status = ShuttleFeedStatus.OFFLINE_ERROR,
                        lastSyncedMs = null,
                        errorMessage = msg
                    )
                }
                val body = response.body?.string().orEmpty()
                val shuttles = parseRtdbPayload(body)
                ShuttleFeedSnapshot(
                    shuttles = shuttles,
                    status = ShuttleFeedStatus.POLLING,
                    lastSyncedMs = System.currentTimeMillis(),
                    errorMessage = null
                )
            }
        } catch (e: IOException) {
            ShuttleFeedSnapshot(
                shuttles = emptyList(),
                status = ShuttleFeedStatus.OFFLINE_ERROR,
                lastSyncedMs = null,
                errorMessage = "Unable to reach NUST Shuttle RTDB: ${e.localizedMessage ?: "Network unavailable"}"
            )
        }
    }

    /**
     * Streams live updates from Firebase RTDB via SSE (`text/event-stream`),
     * falling back cleanly to 4-second REST polling if the stream closes or fails.
     */
    fun observeShuttleFeed(): Flow<ShuttleFeedSnapshot> = flow {
        emit(
            ShuttleFeedSnapshot(
                shuttles = emptyList(),
                status = ShuttleFeedStatus.CONNECTING,
                lastSyncedMs = null
            )
        )

        var lastKnownShuttles: List<Shuttle> = emptyList()

        while (currentCoroutineContext().isActive) {
            // Try real-time Firebase SSE stream first
            val sseSucceeded = runCatching {
                val sseRequest = Request.Builder()
                    .url(jsonEndpoint)
                    .header("Accept", "text/event-stream")
                    .build()
                streamClient.newCall(sseRequest).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }
                    val source = response.body?.source() ?: throw IOException("Empty stream")
                    var currentEvent = ""
                    var currentData = StringBuilder()

                    while (currentCoroutineContext().isActive && !source.exhausted()) {
                        val line = source.readUtf8Line() ?: break
                        when {
                            line.startsWith("event:") -> {
                                currentEvent = line.removePrefix("event:").trim()
                            }
                            line.startsWith("data:") -> {
                                currentData.append(line.removePrefix("data:").trim())
                            }
                            line.isEmpty() -> {
                                val dataStr = currentData.toString()
                                currentData = StringBuilder()
                                if (currentEvent == "put" || currentEvent == "patch") {
                                    // Full refresh when patch arrives on nested paths, or parse directly if root put
                                    val updated = extractShuttlesFromSseEvent(dataStr)
                                        ?: fetchOnce().shuttles
                                    lastKnownShuttles = updated
                                    emit(
                                        ShuttleFeedSnapshot(
                                            shuttles = updated,
                                            status = ShuttleFeedStatus.LIVE_STREAM,
                                            lastSyncedMs = System.currentTimeMillis()
                                        )
                                    )
                                } else if (currentEvent == "cancel" || currentEvent == "auth_revoked") {
                                    throw IOException("RTDB stream ended: $currentEvent")
                                }
                                currentEvent = ""
                            }
                        }
                    }
                }
                true
            }.getOrElse { false }

            if (!currentCoroutineContext().isActive) break

            // Fallback polling cycle when SSE isn't active or disconnected
            val pollSnapshot = fetchOnce()
            if (pollSnapshot.status != ShuttleFeedStatus.OFFLINE_ERROR) {
                lastKnownShuttles = pollSnapshot.shuttles
                emit(pollSnapshot)
            } else {
                emit(
                    pollSnapshot.copy(shuttles = lastKnownShuttles)
                )
            }
            delay(if (sseSucceeded) 2_500L else 4_000L)
        }
    }.flowOn(Dispatchers.IO)

    private fun extractShuttlesFromSseEvent(eventJson: String): List<Shuttle>? {
        if (eventJson.isBlank() || eventJson == "null") return null
        return runCatching {
            val wrapper = JSONObject(eventJson)
            val path = wrapper.optString("path", "/")
            if (path == "/") {
                val data = wrapper.opt("data")
                finalizeShuttles(extractShuttlesFromRoot(data))
            } else {
                // Nested patch/put: trigger clean root snapshot fetch to keep all shuttles consistent
                null
            }
        }.getOrNull()
    }

    internal fun parseRtdbPayload(rawJson: String): List<Shuttle> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed == "null") return emptyList()
        val parsed = runCatching { JSONTokener(trimmed).nextValue() }.getOrNull() ?: return emptyList()
        return finalizeShuttles(extractShuttlesFromRoot(parsed))
    }

    private fun finalizeShuttles(raw: List<Shuttle>): List<Shuttle> = raw
        .distinctBy { it.id }
        .sortedWith(compareByDescending<Shuttle> { it.isActive }.thenBy { it.name })

    private fun extractShuttlesFromRoot(root: Any?): List<Shuttle> {
        if (root is JSONObject) {
            // If root has explicit shuttle fleet keys, read those instead of static route/path/stop trees
            val preferredRoots = mutableListOf<Pair<String, Any?>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key.lowercase(Locale.US) in PREFERRED_SHUTTLE_ROOT_KEYS) {
                    preferredRoots.add(key to root.opt(key))
                }
            }
            if (preferredRoots.isNotEmpty()) {
                return preferredRoots.flatMap { (key, node) ->
                    parseJsonValue(node, nodeKey = key, fullPath = key, insidePreferredRoot = true)
                }
            }
        }
        return parseJsonValue(root, nodeKey = "shuttle", fullPath = "", insidePreferredRoot = false)
    }

    private fun parseJsonValue(
        value: Any?,
        nodeKey: String,
        fullPath: String,
        insidePreferredRoot: Boolean
    ): List<Shuttle> {
        val results = mutableListOf<Shuttle>()
        when (value) {
            is JSONObject -> {
                val direct = tryExtractShuttle(
                    obj = value,
                    uniqueId = fullPath.ifBlank { nodeKey },
                    displayKey = nodeKey
                )
                if (direct != null) {
                    results.add(direct)
                } else {
                    val keys = value.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val normalizedKey = key.lowercase(Locale.US)
                        if (normalizedKey in NON_SHUTTLE_KEYS) continue
                        val child = value.opt(key)
                        val childPath = if (fullPath.isBlank()) key else "$fullPath/$key"
                        results.addAll(
                            parseJsonValue(
                                value = child,
                                nodeKey = key,
                                fullPath = childPath,
                                insidePreferredRoot = insidePreferredRoot || normalizedKey in PREFERRED_SHUTTLE_ROOT_KEYS
                            )
                        )
                    }
                }
            }
            is JSONArray -> {
                val normalizedKey = nodeKey.lowercase(Locale.US)
                if (normalizedKey in NON_SHUTTLE_KEYS) return emptyList()
                // Avoid treating polyline/route coordinate arrays as shuttles unless under an explicit shuttle fleet node
                if (!insidePreferredRoot && looksLikeWaypointArray(value)) return emptyList()
                for (i in 0 until value.length()) {
                    val child = value.opt(i)
                    if (child != null && child != JSONObject.NULL) {
                        val itemKey = "${nodeKey}_${i + 1}"
                        val itemPath = if (fullPath.isBlank()) itemKey else "$fullPath/${i + 1}"
                        results.addAll(
                            parseJsonValue(
                                value = child,
                                nodeKey = itemKey,
                                fullPath = itemPath,
                                insidePreferredRoot = insidePreferredRoot
                            )
                        )
                    }
                }
            }
        }
        return results
    }

    private fun looksLikeWaypointArray(array: JSONArray): Boolean {
        if (array.length() < 2) return false
        var pureCoordCount = 0
        val sampleSize = minOf(array.length(), 5)
        for (i in 0 until sampleSize) {
            val obj = array.optJSONObject(i) ?: continue
            val hasLatLng = extractCoordinate(obj, LAT_KEYS) != null && extractCoordinate(obj, LNG_KEYS) != null
            val hasShuttleMeta = obj.has("active") || obj.has("isActive") || obj.has("status") ||
                obj.has("speed") || obj.has("shuttleId") || obj.has("busName") || obj.has("driver")
            if (hasLatLng && !hasShuttleMeta && obj.length() <= 4) {
                pureCoordCount++
            }
        }
        return pureCoordCount >= 2
    }

    private fun tryExtractShuttle(obj: JSONObject, uniqueId: String, displayKey: String): Shuttle? {
        val lat = extractCoordinate(obj, LAT_KEYS)
            ?: obj.optJSONObject("location")?.let { extractCoordinate(it, LAT_KEYS) }
            ?: obj.optJSONObject("coords")?.let { extractCoordinate(it, LAT_KEYS) }
            ?: obj.optJSONObject("currentLocation")?.let { extractCoordinate(it, LAT_KEYS) }
            ?: obj.optJSONObject("position")?.let { extractCoordinate(it, LAT_KEYS) }
        val lng = extractCoordinate(obj, LNG_KEYS)
            ?: obj.optJSONObject("location")?.let { extractCoordinate(it, LNG_KEYS) }
            ?: obj.optJSONObject("coords")?.let { extractCoordinate(it, LNG_KEYS) }
            ?: obj.optJSONObject("currentLocation")?.let { extractCoordinate(it, LNG_KEYS) }
            ?: obj.optJSONObject("position")?.let { extractCoordinate(it, LNG_KEYS) }

        if (lat == null || lng == null) return null
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        if (lat == 0.0 && lng == 0.0) return null

        val busOrShuttleNum = extractString(obj, listOf("shuttleNumber", "busNumber", "bus_number", "shuttle_number"))
        val rawName = extractString(
            obj,
            listOf("name", "shuttleName", "shuttle_name", "title", "busName", "vehicle", "label", "shuttleId")
        )
        val formattedName = when {
            !rawName.isNullOrBlank() -> rawName
            !busOrShuttleNum.isNullOrBlank() -> "Shuttle $busOrShuttleNum"
            else -> formatShuttleKey(displayKey)
        }

        // Parse NUST route array: route[0] -> { title, from, to, path: [{ lat, lng, point }] }
        val parsedRoute = parseNustRoute(obj)
        val routeName = parsedRoute?.title
            ?: extractString(
                obj,
                listOf("route", "routeName", "route_name", "line", "destination", "currentStop", "nextStop")
            )?.takeIf { !it.startsWith("[") && !it.startsWith("{") }
            ?: "H-12 Internal Loop"

        val speed = extractCoordinate(obj, listOf("speed", "speedKmh", "speed_kmh", "velocity"))
        val updatedAtMs = extractTimestampMs(obj)
        val isActive = extractActiveStatus(obj, updatedAtMs, speed)
        val rawStatusLabel = extractRawStatusLabel(obj, isActive)

        val stableId = extractString(obj, listOf("deviceId", "_id")) ?: uniqueId
        val shortNumber = extractShortShuttleNumber(busOrShuttleNum, formattedName, displayKey)

        return Shuttle(
            id = stableId,
            name = formattedName,
            shuttleNumber = shortNumber,
            routeName = routeName,
            latitude = lat,
            longitude = lng,
            isActive = isActive,
            rawStatus = rawStatusLabel,
            speedKmh = speed,
            lastUpdatedMs = updatedAtMs,
            routeSchedule = parsedRoute?.schedule,
            routePath = parsedRoute?.path.orEmpty()
        )
    }

    private fun extractShortShuttleNumber(
        busOrShuttleNum: String?,
        formattedName: String,
        displayKey: String
    ): String {
        val rawNum = busOrShuttleNum?.trim().orEmpty()
        if (rawNum.isNotEmpty()) {
            return if (rawNum.all { it.isDigit() }) {
                rawNum.trimStart('0').ifEmpty { "0" }
            } else {
                rawNum.take(4)
            }
        }
        val digitsFromName = Regex("\\d+").find(formattedName)?.value
        if (!digitsFromName.isNullOrEmpty()) {
            return digitsFromName.trimStart('0').ifEmpty { "0" }
        }
        val digitsFromKey = Regex("\\d+").find(displayKey)?.value
        if (!digitsFromKey.isNullOrEmpty()) {
            return digitsFromKey.takeLast(2).trimStart('0').ifEmpty { "0" }
        }
        return formattedName.take(3).uppercase(Locale.US)
    }

    private data class ParsedNustRoute(
        val title: String?,
        val schedule: String?,
        val path: List<RoutePoint>
    )

    private fun parseNustRoute(obj: JSONObject): ParsedNustRoute? {
        val routeArray = obj.optJSONArray("route") ?: return null
        if (routeArray.length() == 0) return null
        val routeObj = routeArray.optJSONObject(0) ?: return null

        val title = routeObj.optString("title", "")
            .replace("\n", " ")
            .replace("\r", " ")
            .trim()
            .takeIf { it.isNotEmpty() && it != "null" }

        val from = routeObj.optString("from", "").trim().takeIf { it.isNotEmpty() && it != "null" }
        val to = routeObj.optString("to", "").trim().takeIf { it.isNotEmpty() && it != "null" }
        val schedule = if (from != null && to != null) "$from – $to" else null

        val pathArray = routeObj.optJSONArray("path")
        val points = mutableListOf<RoutePoint>()
        if (pathArray != null) {
            for (i in 0 until pathArray.length()) {
                val pt = pathArray.optJSONObject(i) ?: continue
                val pLat = extractCoordinate(pt, LAT_KEYS) ?: continue
                val pLng = extractCoordinate(pt, LNG_KEYS) ?: continue
                if (pLat !in -90.0..90.0 || pLng !in -180.0..180.0) continue
                val stopRaw = pt.optString("point", "").trim()
                val stopName = stopRaw.takeIf {
                    it.isNotEmpty() &&
                        !it.equals("nill", ignoreCase = true) &&
                        !it.equals("nil", ignoreCase = true) &&
                        !it.equals("null", ignoreCase = true)
                }
                points.add(RoutePoint(latitude = pLat, longitude = pLng, stopName = stopName))
            }
        }
        return ParsedNustRoute(title = title, schedule = schedule, path = points)
    }

    companion object {
        private val LAT_KEYS = listOf("lat", "latitude", "Lat", "Latitude", "y")
        private val LNG_KEYS = listOf(
            "logitude", "longitude", "lng", "lon", "long",
            "Logitude", "Longitude", "Lng", "Lon", "x"
        )

        private val PREFERRED_SHUTTLE_ROOT_KEYS = setOf(
            "shuttles", "shuttle", "buses", "bus", "vehicles", "drivers",
            "fleet", "live", "active_shuttles", "activeshuttles", "trackers", "locations"
        )

        private val NON_SHUTTLE_KEYS = setOf(
            "path", "paths", "route_path", "routepath", "polyline", "polylines",
            "waypoints", "stops", "bus_stops", "busstops", "stations",
            "landmarks", "geofence", "geofences", "bounds", "polygon", "polygons",
            "history", "trail", "trails", "tracks", "route_points", "routepoints",
            "points", "coordinates", "schedule", "schedules", "route", "routes", "meta", "metadata", "config"
        )
    }

    private fun extractCoordinate(obj: JSONObject, keys: List<String>): Double? {
        for (k in keys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val raw = obj.opt(k)
            val parsed = when (raw) {
                is Number -> raw.toDouble()
                is String -> raw.trim().toDoubleOrNull()
                else -> null
            }
            if (parsed != null && !parsed.isNaN() && !parsed.isInfinite()) {
                return parsed
            }
        }
        return null
    }

    private fun extractString(obj: JSONObject, keys: List<String>): String? {
        for (k in keys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val raw = obj.opt(k)
            if (raw is JSONObject || raw is JSONArray) continue
            val value = raw?.toString()?.trim().orEmpty()
            if (value.isNotEmpty() && value != "null") return value
        }
        return null
    }

    private fun extractTimestampMs(obj: JSONObject): Long? {
        val keys = listOf(
            "lastActiveTime", "last_active_time", "timestamp",
            "updatedAt", "updated_at", "lastUpdated", "last_updated", "time", "ts"
        )
        for (k in keys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val raw = obj.opt(k)
            val numeric = when (raw) {
                is Number -> raw.toLong()
                is String -> raw.trim().toLongOrNull()
                else -> null
            }
            if (numeric != null && numeric > 0L) {
                // Handle both Unix seconds and milliseconds
                return if (numeric < 10_000_000_000L) numeric * 1000L else numeric
            }
        }
        return null
    }

    private fun extractActiveStatus(obj: JSONObject, updatedAtMs: Long?, speedKmh: Double?): Boolean {
        val statusStr = extractString(obj, listOf("activeStatus", "active_status", "status", "state"))
            ?.lowercase(Locale.US)
        if (statusStr != null) {
            if (statusStr in listOf("active", "start", "started", "move", "moving", "driving", "go", "live", "online", "running", "en_route", "in_service", "on", "true", "1")) {
                return true
            }
            if (statusStr in listOf("stop", "stopped", "inactive", "offline", "parked", "idle", "off", "false", "0")) {
                return false
            }
        }

        val boolKeys = listOf("active", "isActive", "is_active", "online", "running", "enabled", "inService")
        for (k in boolKeys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val raw = obj.opt(k)
            when (raw) {
                is Boolean -> return raw
                is Number -> return raw.toInt() != 0
                is String -> {
                    val lower = raw.trim().lowercase(Locale.US)
                    if (lower in listOf("true", "1", "yes", "active", "start", "online", "running")) return true
                    if (lower in listOf("false", "0", "no", "stop", "inactive", "offline", "stopped", "parked")) return false
                }
            }
        }

        if (speedKmh != null && speedKmh > 1.0) return true

        if (updatedAtMs != null) {
            val ageMs = System.currentTimeMillis() - updatedAtMs
            return ageMs in -60_000L..(15 * 60_000L)
        }
        return false
    }

    private fun extractRawStatusLabel(obj: JSONObject, isActive: Boolean): String {
        val raw = extractString(obj, listOf("activeStatus", "active_status", "status", "state"))
            ?.lowercase(Locale.US)
        return when {
            isActive -> "Active"
            raw == "stop" || raw == "stopped" -> "Stopped"
            raw == "parked" -> "Parked"
            else -> "Inactive"
        }
    }

    private fun formatShuttleKey(rawKey: String): String {
        val cleaned = rawKey.replace('_', ' ').replace('-', ' ').trim()
        if (cleaned.isEmpty()) return "NUST Shuttle"
        val titled = cleaned.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            }
        return if (titled.contains("shuttle", ignoreCase = true) || titled.contains("bus", ignoreCase = true)) {
            titled
        } else {
            "Shuttle $titled"
        }
    }
}
