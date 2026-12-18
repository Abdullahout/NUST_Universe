package com.example.ui.shuttles

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.location.GeoUtils
import com.example.data.location.H12CampusCoords
import com.example.data.model.ShuttleMovementTrend
import com.example.data.model.ShuttleWithDistance
import com.example.data.model.UserLocation
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polyline

internal sealed interface MapCameraCommand {
    data class CenterOn(val lat: Double, val lng: Double, val zoom: Double = 17.0) : MapCameraCommand
    data object FitAll : MapCameraCommand
    data object ZoomIn : MapCameraCommand
    data object ZoomOut : MapCameraCommand
}

private data class ShuttleIconCacheKey(
    val number: String,
    val trend: ShuttleMovementTrend,
    val isSelected: Boolean
)

/**
 * Holds persistent osmdroid overlays so shuttle car markers can glide smoothly at 60fps
 * without tearing down or rebuilding the overlay list on every telemetry tick.
 */
private class ShuttleMapOverlayState {
    var routeSignature: String? = null
    val routeOverlays = mutableListOf<Overlay>()
    var userMarker: Marker? = null
    val shuttleMarkers = mutableMapOf<String, Marker>()
    val shuttleIconKeys = mutableMapOf<String, ShuttleIconCacheKey>()
    val iconCache = mutableMapOf<ShuttleIconCacheKey, BitmapDrawable>()
    var userDotDrawable: BitmapDrawable? = null
    var stopDotDrawable: BitmapDrawable? = null
}

@SuppressLint("ClickableViewAccessibility")
@Composable
internal fun H12ShuttleMapView(
    shuttles: List<ShuttleWithDistance>,
    userLocation: UserLocation?,
    selectedShuttleId: String?,
    cameraCommand: MapCameraCommand?,
    cameraTrigger: Int,
    onShuttleMarkerClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    remember {
        Configuration.getInstance().load(
            context,
            context.getSharedPreferences("osmdroid_nust_prefs", Context.MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = context.packageName
    }

    val predictor = remember { ShuttleMotionPredictor() }
    val overlayState = remember { ShuttleMapOverlayState() }
    var isMapResumed by remember { mutableStateOf(true) }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            isFlingEnabled = true
            isHorizontalMapRepetitionEnabled = false
            isVerticalMapRepetitionEnabled = false
            minZoomLevel = 13.5
            maxZoomLevel = 20.5
            controller.setZoom(H12CampusCoords.DEFAULT_ZOOM)
            controller.setCenter(GeoPoint(H12CampusCoords.CENTER_LAT, H12CampusCoords.CENTER_LNG))
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN ->
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        view.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isMapResumed = true
                    mapView.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isMapResumed = false
                    mapView.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    // Feed live RTDB telemetry into the dead-reckoning predictor
    LaunchedEffect(shuttles) {
        predictor.onTelemetryUpdate(shuttles)
    }

    // Continuous 60fps Choreographer-synced predictive animation & smooth reconciliation loop
    LaunchedEffect(mapView, isMapResumed) {
        if (!isMapResumed) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (isActive) {
            val nowMs = SystemClock.elapsedRealtime()
            if (predictor.hasActiveAnimation(nowMs) && overlayState.shuttleMarkers.isNotEmpty()) {
                withFrameNanos { frameNanos ->
                    if (lastFrameNanos != 0L) {
                        val dtSec = (frameNanos - lastFrameNanos) / 1_000_000_000.0
                        val moved = predictor.step(dtSec, SystemClock.elapsedRealtime())
                        if (moved) {
                            overlayState.shuttleMarkers.forEach { (id, marker) ->
                                val pos = predictor.getRenderedPosition(
                                    shuttleId = id,
                                    fallbackLat = marker.position.latitude,
                                    fallbackLng = marker.position.longitude
                                )
                                marker.position = pos
                            }
                            mapView.invalidate()
                        }
                    }
                    lastFrameNanos = frameNanos
                }
            } else {
                lastFrameNanos = 0L
                delay(200L)
            }
        }
    }

    LaunchedEffect(cameraTrigger) {
        when (val cmd = cameraCommand) {
            is MapCameraCommand.CenterOn -> {
                mapView.controller.animateTo(GeoPoint(cmd.lat, cmd.lng), cmd.zoom, 420L)
            }
            MapCameraCommand.ZoomIn -> {
                mapView.controller.zoomIn(240L)
            }
            MapCameraCommand.ZoomOut -> {
                mapView.controller.zoomOut(240L)
            }
            MapCameraCommand.FitAll -> {
                val points = buildList {
                    val activeShuttles = shuttles.filter { it.shuttle.isActive }
                    val source = activeShuttles.ifEmpty { shuttles }
                    source.forEach { entry ->
                        add(
                            predictor.getRenderedPosition(
                                entry.shuttle.id,
                                entry.shuttle.latitude,
                                entry.shuttle.longitude
                            )
                        )
                    }
                    userLocation?.let { add(GeoPoint(it.latitude, it.longitude)) }
                }
                if (points.size >= 2) {
                    val box = BoundingBox.fromGeoPoints(points)
                    mapView.zoomToBoundingBox(box.increaseByScale(1.35f), true, 88)
                } else if (points.size == 1) {
                    mapView.controller.animateTo(points.first(), 16.8, 420L)
                } else {
                    mapView.controller.animateTo(
                        GeoPoint(H12CampusCoords.CENTER_LAT, H12CampusCoords.CENTER_LNG),
                        H12CampusCoords.DEFAULT_ZOOM,
                        420L
                    )
                }
            }
            null -> Unit
        }
    }

    val renderKey = remember(shuttles, userLocation, selectedShuttleId) {
        Triple(shuttles, userLocation, selectedShuttleId)
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { mapView },
        update = { view ->
            if (view.tag == renderKey) return@AndroidView
            view.tag = renderKey

            // Ensure predictor has the latest telemetry before synchronizing markers
            predictor.onTelemetryUpdate(shuttles)

            // 1. Update route polyline & named stops ONLY when route changes
            val routeShuttle = shuttles.firstOrNull {
                it.shuttle.id == selectedShuttleId && it.shuttle.routePath.size >= 2
            } ?: shuttles.firstOrNull { it.shuttle.routePath.size >= 2 }

            val newRouteSig = routeShuttle?.let {
                "${it.shuttle.routeName}:${it.shuttle.routePath.size}:${it.shuttle.routePath.firstOrNull()?.latitude}"
            }
            if (newRouteSig != overlayState.routeSignature) {
                overlayState.routeOverlays.forEach { view.overlays.remove(it) }
                overlayState.routeOverlays.clear()
                overlayState.routeSignature = newRouteSig

                if (routeShuttle != null) {
                    val routeLine = Polyline(view).apply {
                        setPoints(routeShuttle.shuttle.routePath.map { GeoPoint(it.latitude, it.longitude) })
                        outlinePaint.color = android.graphics.Color.argb(175, 19, 64, 148)
                        outlinePaint.strokeWidth = 6.5f
                        outlinePaint.isAntiAlias = true
                    }
                    overlayState.routeOverlays.add(routeLine)

                    val stopDrawable = overlayState.stopDotDrawable
                        ?: createRouteStopDotDrawable(context).also { overlayState.stopDotDrawable = it }
                    routeShuttle.shuttle.routePath
                        .filter { !it.stopName.isNullOrBlank() }
                        .distinctBy { it.stopName }
                        .forEach { stop ->
                            val stopMarker = Marker(view).apply {
                                position = GeoPoint(stop.latitude, stop.longitude)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                title = stop.stopName
                                snippet = "${routeShuttle.shuttle.routeName} Stop"
                                icon = stopDrawable
                            }
                            overlayState.routeOverlays.add(stopMarker)
                        }

                    // Insert route & stops at index 0 so user dot and shuttles always render on top
                    view.overlays.addAll(0, overlayState.routeOverlays)
                }
            }

            // 2. Update user's live GPS marker in-place
            if (userLocation != null) {
                val existingUser = overlayState.userMarker
                if (existingUser == null) {
                    val userDot = overlayState.userDotDrawable
                        ?: createUserDotDrawable(context).also { overlayState.userDotDrawable = it }
                    val marker = Marker(view).apply {
                        position = GeoPoint(userLocation.latitude, userLocation.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = "Your Location"
                        snippet = userLocation.accuracyMeters?.let { "Accuracy ±${it.toInt()} m" } ?: "GPS Active"
                        icon = userDot
                    }
                    overlayState.userMarker = marker
                    val insertIdx = overlayState.routeOverlays.size.coerceAtMost(view.overlays.size)
                    view.overlays.add(insertIdx, marker)
                } else {
                    existingUser.position = GeoPoint(userLocation.latitude, userLocation.longitude)
                    existingUser.snippet = userLocation.accuracyMeters?.let { "Accuracy ±${it.toInt()} m" } ?: "GPS Active"
                }
            } else {
                overlayState.userMarker?.let { view.overlays.remove(it) }
                overlayState.userMarker = null
            }

            // 3. Synchronize persistent shuttle car markers in-place (preserving smooth animated position!)
            val currentIds = HashSet<String>(shuttles.size)
            shuttles.forEach { entry ->
                val shuttle = entry.shuttle
                currentIds.add(shuttle.id)
                val isSelected = shuttle.id == selectedShuttleId
                val numberLabel = shuttle.shuttleNumber.ifBlank {
                    shuttle.name.filter { it.isDigit() }.ifBlank { shuttle.name.take(2) }
                }
                val directionLabel = when (entry.movementTrend) {
                    ShuttleMovementTrend.APPROACHING -> "Approaching you"
                    ShuttleMovementTrend.MOVING_AWAY -> "Moving away"
                    ShuttleMovementTrend.ACTIVE_UNKNOWN -> "Active"
                    ShuttleMovementTrend.STOPPED -> shuttle.rawStatus
                }
                val snippetText = buildString {
                    append(directionLabel)
                    append(" • ")
                    append(shuttle.routeName)
                    entry.distanceMeters?.let {
                        append(" (${GeoUtils.formatDistance(it)})")
                    }
                }
                val iconKey = ShuttleIconCacheKey(
                    number = numberLabel,
                    trend = entry.movementTrend,
                    isSelected = isSelected
                )
                val renderedPos = predictor.getRenderedPosition(
                    shuttleId = shuttle.id,
                    fallbackLat = shuttle.latitude,
                    fallbackLng = shuttle.longitude
                )

                val existingMarker = overlayState.shuttleMarkers[shuttle.id]
                if (existingMarker == null) {
                    val drawable = overlayState.iconCache.getOrPut(iconKey) {
                        createShuttleCarAvatarDrawable(
                            context = context,
                            number = iconKey.number,
                            movementTrend = iconKey.trend,
                            isSelected = iconKey.isSelected
                        )
                    }
                    val marker = Marker(view).apply {
                        position = renderedPos
                        setAnchor(Marker.ANCHOR_CENTER, 0.72f)
                        title = shuttle.name
                        snippet = snippetText
                        icon = drawable
                        setOnMarkerClickListener { _, _ ->
                            onShuttleMarkerClick(shuttle.id)
                            true
                        }
                    }
                    overlayState.shuttleMarkers[shuttle.id] = marker
                    overlayState.shuttleIconKeys[shuttle.id] = iconKey
                    view.overlays.add(marker)
                } else {
                    existingMarker.position = renderedPos
                    existingMarker.title = shuttle.name
                    existingMarker.snippet = snippetText
                    if (overlayState.shuttleIconKeys[shuttle.id] != iconKey) {
                        val drawable = overlayState.iconCache.getOrPut(iconKey) {
                            createShuttleCarAvatarDrawable(
                                context = context,
                                number = iconKey.number,
                                movementTrend = iconKey.trend,
                                isSelected = iconKey.isSelected
                            )
                        }
                        existingMarker.icon = drawable
                        overlayState.shuttleIconKeys[shuttle.id] = iconKey
                    }
                }
            }

            // Remove any shuttles that disappeared from RTDB
            val staleIds = overlayState.shuttleMarkers.keys.filterNot { it in currentIds }
            staleIds.forEach { id ->
                overlayState.shuttleMarkers.remove(id)?.let { view.overlays.remove(it) }
                overlayState.shuttleIconKeys.remove(id)
            }

            view.invalidate()
        }
    )
}

private fun createUserDotDrawable(context: Context): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (34f * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(60, 29, 78, 216)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.46f, haloPaint)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.25f, ringPaint)

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(29, 78, 216)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.18f, dotPaint)

    return BitmapDrawable(context.resources, bitmap)
}

/**
 * Draws a crisp, compact front-view car avatar with the shuttle number prominently written
 * in a high-contrast roof tag on top.
 *
 * Color coding:
 * - Approaching user: Bright Green (#00C853)
 * - Moving away from user: Bright Red (#FF1744)
 * - Active (no direction vector yet / no GPS): NUST Sapphire (#134094)
 * - Stopped: Cool Slate (#64748B)
 */
private fun createShuttleCarAvatarDrawable(
    context: Context,
    number: String,
    movementTrend: ShuttleMovementTrend,
    isSelected: Boolean
): BitmapDrawable {
    val d = context.resources.displayMetrics.density
    val widthPx = (48f * d).toInt()
    val heightPx = (54f * d).toInt()
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val primaryColor = when (movementTrend) {
        ShuttleMovementTrend.APPROACHING -> android.graphics.Color.rgb(0, 200, 83)
        ShuttleMovementTrend.MOVING_AWAY -> android.graphics.Color.rgb(255, 23, 68)
        ShuttleMovementTrend.ACTIVE_UNKNOWN -> android.graphics.Color.rgb(19, 64, 148)
        ShuttleMovementTrend.STOPPED -> android.graphics.Color.rgb(100, 116, 139)
    }
    val darkAccentColor = when (movementTrend) {
        ShuttleMovementTrend.APPROACHING -> android.graphics.Color.rgb(0, 138, 56)
        ShuttleMovementTrend.MOVING_AWAY -> android.graphics.Color.rgb(194, 12, 46)
        ShuttleMovementTrend.ACTIVE_UNKNOWN -> android.graphics.Color.rgb(10, 36, 99)
        ShuttleMovementTrend.STOPPED -> android.graphics.Color.rgb(71, 85, 105)
    }

    val cx = widthPx / 2f

    if (isSelected) {
        val ringFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(
                56,
                android.graphics.Color.red(primaryColor),
                android.graphics.Color.green(primaryColor),
                android.graphics.Color.blue(primaryColor)
            )
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, 35.5f * d, 21f * d, ringFill)
    }

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 15, 23, 42)
        style = Paint.Style.FILL
    }
    canvas.drawOval(RectF(cx - 14f * d, 46.5f * d, cx + 14f * d, 51f * d), shadowPaint)

    val tirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(30, 41, 59)
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(cx - 13f * d, 41.5f * d, cx - 7.5f * d, 48.5f * d), 2f * d, 2f * d, tirePaint)
    canvas.drawRoundRect(RectF(cx + 7.5f * d, 41.5f * d, cx + 13f * d, 48.5f * d), 2f * d, 2f * d, tirePaint)

    val mirrorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = darkAccentColor
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(cx - 17f * d, 30.5f * d, cx - 13f * d, 34f * d), 1.5f * d, 1.5f * d, mirrorPaint)
    canvas.drawRoundRect(RectF(cx + 13f * d, 30.5f * d, cx + 17f * d, 34f * d), 1.5f * d, 1.5f * d, mirrorPaint)

    val whiteOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 3.2f * d
        strokeJoin = Paint.Join.ROUND
    }
    val bodyFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor
        style = Paint.Style.FILL
    }

    val carPath = Path().apply {
        moveTo(cx - 10.5f * d, 23.5f * d)
        lineTo(cx + 10.5f * d, 23.5f * d)
        lineTo(cx + 13.5f * d, 32f * d)
        lineTo(cx + 15f * d, 33.5f * d)
        lineTo(cx + 15f * d, 42.5f * d)
        quadTo(cx + 15f * d, 44.5f * d, cx + 12.5f * d, 44.5f * d)
        lineTo(cx - 12.5f * d, 44.5f * d)
        quadTo(cx - 15f * d, 44.5f * d, cx - 15f * d, 42.5f * d)
        lineTo(cx - 15f * d, 33.5f * d)
        lineTo(cx - 13.5f * d, 32f * d)
        close()
    }
    canvas.drawPath(carPath, whiteOutlinePaint)
    canvas.drawPath(carPath, bodyFillPaint)

    val windshieldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(226, 238, 248)
        style = Paint.Style.FILL
    }
    val windshieldPath = Path().apply {
        moveTo(cx - 8.6f * d, 25.5f * d)
        lineTo(cx + 8.6f * d, 25.5f * d)
        lineTo(cx + 11f * d, 32.5f * d)
        lineTo(cx - 11f * d, 32.5f * d)
        close()
    }
    canvas.drawPath(windshieldPath, windshieldPaint)

    val grillePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = darkAccentColor
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(
        RectF(cx - 6f * d, 37.5f * d, cx + 6f * d, 41f * d),
        1.5f * d,
        1.5f * d,
        grillePaint
    )

    val headlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx - 10.6f * d, 38.2f * d, 2.2f * d, headlightPaint)
    canvas.drawCircle(cx + 10.6f * d, 38.2f * d, 2.2f * d, headlightPaint)

    val displayNum = number.ifBlank { "•" }.take(4)
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(15, 23, 42)
        textSize = 11.5f * d
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val textWidth = textPaint.measureText(displayNum)
    val badgeW = (textWidth + 10f * d).coerceAtLeast(22f * d).coerceAtMost(widthPx - 4f * d)
    val badgeH = 17.5f * d
    val badgeTop = 2.5f * d
    val badgeRect = RectF(cx - badgeW / 2f, badgeTop, cx + badgeW / 2f, badgeTop + badgeH)

    val badgeShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(55, 15, 23, 42)
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(
        RectF(badgeRect.left, badgeRect.top + 1.2f * d, badgeRect.right, badgeRect.bottom + 1.2f * d),
        6f * d,
        6f * d,
        badgeShadow
    )

    val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor
        style = Paint.Style.STROKE
        strokeWidth = 2.1f * d
    }
    canvas.drawRoundRect(badgeRect, 6f * d, 6f * d, badgeFill)
    canvas.drawRoundRect(badgeRect, 6f * d, 6f * d, badgeBorder)

    val textX = cx - textWidth / 2f
    val textY = badgeRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(displayNum, textX, textY, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}

private fun createRouteStopDotDrawable(context: Context): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (11f * density).toInt().coerceAtLeast(11)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.42f, fillPaint)

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(19, 64, 148)
        style = Paint.Style.STROKE
        strokeWidth = 2.0f * density
    }
    canvas.drawCircle(cx, cy, sizePx * 0.36f, strokePaint)

    return BitmapDrawable(context.resources, bitmap)
}
