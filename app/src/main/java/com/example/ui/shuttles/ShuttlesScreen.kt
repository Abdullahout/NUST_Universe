package com.example.ui.shuttles

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirlineSeatReclineNormal
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.location.GeoUtils
import com.example.data.model.SeatPredictionsSnapshot
import com.example.data.model.Shuttle
import com.example.data.model.ShuttleFeedStatus
import com.example.data.model.ShuttleMovementTrend
import com.example.data.model.ShuttleOccupancyFeedback
import com.example.data.model.ShuttleSeatPrediction
import com.example.data.model.ShuttleWithDistance
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicSlate
import com.example.ui.theme.AcademicSlateContainer
import com.example.ui.theme.CoolTealAccent
import com.example.ui.theme.CoolTealContainer
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LinkCobaltBlue
import com.example.ui.theme.NustNavy
import com.example.ui.theme.NustNavyContainer
import com.example.ui.theme.ShuttleApproachingGreen
import com.example.ui.theme.ShuttleApproachingGreenBg
import com.example.ui.theme.ShuttleMovingAwayRed
import com.example.ui.theme.ShuttleMovingAwayRedBg
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusActiveGreenBg
import com.example.ui.theme.StatusAlertRed
import com.example.ui.theme.StatusAlertRedBg
import com.example.ui.theme.StatusNoticeAmber
import com.example.ui.theme.StatusNoticeAmberBg
import com.example.ui.viewmodel.ShuttlesUiState
import com.example.ui.viewmodel.ShuttlesViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShuttlesScreen(
    viewModel: ShuttlesViewModel,
    isAdminBuild: Boolean,
    onOpenServerSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var cameraCommand by remember { mutableStateOf<MapCameraCommand?>(null) }
    var cameraTrigger by remember { mutableIntStateOf(0) }
    var isMenuOpen by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val fine = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionChanged(fineGranted = fine, coarseGranted = coarse)
    }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onLocationPermissionChanged(fineGranted = fine, coarseGranted = coarse)
    }

    LaunchedEffect(state.feedbackStatusMessage) {
        if (!state.feedbackStatusMessage.isNullOrBlank()) {
            delay(4_000L)
            viewModel.clearFeedbackStatusMessage()
        }
    }

    val selectedShuttle = remember(state.shuttlesWithDistance, state.selectedShuttleId) {
        state.shuttlesWithDistance.firstOrNull { it.shuttle.id == state.selectedShuttleId }
    }

    val requestLocationPermission: () -> Unit = {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        H12ShuttleMapView(
            shuttles = state.shuttlesWithDistance,
            userLocation = state.userLocation,
            selectedShuttleId = state.selectedShuttleId,
            cameraCommand = cameraCommand,
            cameraTrigger = cameraTrigger,
            onShuttleMarkerClick = { shuttleId ->
                viewModel.selectShuttle(shuttleId)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top overlay bar: Live status pill (left) + Shuttles menu button (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiveStatusPill(state = state)

            Surface(
                onClick = { isMenuOpen = true },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .heightIn(min = 46.dp)
                    .testTag("shuttle_menu_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Open shuttles menu",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                    if (state.shuttlesWithDistance.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.shuttlesWithDistance.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Admin training feedback toast banner on map
        AnimatedVisibility(
            visible = isAdminBuild && !state.feedbackStatusMessage.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 68.dp, start = 14.dp, end = 14.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shuttle_feedback_status_banner"),
                shape = RoundedCornerShape(12.dp),
                color = NustNavyContainer.copy(alpha = 0.97f),
                border = BorderStroke(1.dp, NustNavy.copy(alpha = 0.45f)),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = NustNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = state.feedbackStatusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = NustNavy,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Compact offline retry pill
        if (!state.errorMessage.isNullOrBlank()) {
            Surface(
                onClick = { viewModel.refreshNow() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 68.dp)
                    .testTag("shuttle_retry_button"),
                shape = RoundedCornerShape(20.dp),
                color = StatusAlertRedBg.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, StatusAlertRed.copy(alpha = 0.35f)),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = StatusAlertRed,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Feed Offline · Retry",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = StatusAlertRed
                    )
                }
            }
        }

        // One-thumb Zoom + / - capsule on right edge
        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 4.dp
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        cameraCommand = MapCameraCommand.ZoomIn
                        cameraTrigger++
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("shuttle_zoom_in_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Zoom in",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.width(32.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                IconButton(
                    onClick = {
                        cameraCommand = MapCameraCommand.ZoomOut
                        cameraTrigger++
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("shuttle_zoom_out_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Zoom out",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Floating info card when a shuttle marker is tapped
        AnimatedVisibility(
            visible = selectedShuttle != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            selectedShuttle?.let { item ->
                SelectedShuttleMiniCard(
                    item = item,
                    isAdminBuild = isAdminBuild,
                    isSeatBackendConfigured = state.isSeatBackendConfigured,
                    isSubmittingFeedback = state.submittingFeedbackShuttleId == item.shuttle.id,
                    onFocus = {
                        cameraCommand = MapCameraCommand.CenterOn(
                            item.shuttle.latitude,
                            item.shuttle.longitude,
                            17.5
                        )
                        cameraTrigger++
                    },
                    onDismiss = { viewModel.selectShuttle(null) },
                    onSubmitFeedback = { level ->
                        viewModel.submitAdminSeatFeedback(item.shuttle, level)
                    },
                    onOpenServerSettings = onOpenServerSettings
                )
            }
        }
    }

    if (isMenuOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { isMenuOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ShuttlesMenuSheetContent(
                state = state,
                isAdminBuild = isAdminBuild,
                onLocateUser = {
                    val loc = state.userLocation
                    if (loc != null) {
                        cameraCommand = MapCameraCommand.CenterOn(loc.latitude, loc.longitude, 17.2)
                        cameraTrigger++
                        isMenuOpen = false
                    } else {
                        requestLocationPermission()
                    }
                },
                onFitAll = {
                    cameraCommand = MapCameraCommand.FitAll
                    cameraTrigger++
                    isMenuOpen = false
                },
                onRefresh = { viewModel.refreshNow() },
                onRequestLocationPermission = requestLocationPermission,
                onOpenServerSettings = {
                    isMenuOpen = false
                    onOpenServerSettings()
                },
                onSubmitFeedback = { shuttle, level ->
                    viewModel.submitAdminSeatFeedback(shuttle, level)
                },
                onSelectAndLocateShuttle = { item ->
                    viewModel.selectShuttle(item.shuttle.id)
                    cameraCommand = MapCameraCommand.CenterOn(
                        item.shuttle.latitude,
                        item.shuttle.longitude,
                        17.5
                    )
                    cameraTrigger++
                    isMenuOpen = false
                },
                onClose = { isMenuOpen = false }
            )
        }
    }
}

@Composable
private fun LiveStatusPill(state: ShuttlesUiState) {
    val count = if (state.activeShuttleCount > 0) {
        "${state.activeShuttleCount} Active"
    } else if (state.shuttlesWithDistance.isNotEmpty()) {
        "${state.shuttlesWithDistance.size} Stopped"
    } else {
        "0 Active"
    }
    val (statusLabel, statusBg, statusFg) = when (state.feedStatus) {
        ShuttleFeedStatus.CONNECTING -> Triple("Connecting…", StatusNoticeAmberBg, StatusNoticeAmber)
        ShuttleFeedStatus.LIVE_STREAM -> Triple("LIVE · $count", StatusActiveGreenBg, StatusActiveGreen)
        ShuttleFeedStatus.POLLING -> Triple("Synced · $count", StatusActiveGreenBg, StatusActiveGreen)
        ShuttleFeedStatus.OFFLINE_ERROR -> Triple("Offline", StatusAlertRedBg, StatusAlertRed)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = statusBg.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, statusFg.copy(alpha = 0.28f)),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusFg)
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = statusFg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SeatAvailabilityBadgeRow(
    prediction: ShuttleSeatPrediction?,
    isAdminBuild: Boolean,
    isBackendConfigured: Boolean,
    onConnectServer: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (prediction != null) {
        val seatBg = if (prediction.seatAvailable) StatusActiveGreenBg else StatusAlertRedBg
        val seatFg = if (prediction.seatAvailable) StatusActiveGreen else StatusAlertRed
        val seatText = if (prediction.seatAvailable) {
            "Seats: Yes (${prediction.confidencePercent}%)"
        } else {
            "Seats: No (${prediction.confidencePercent}%)"
        }
        val (heatIcon, heatColor) = when (prediction.stopHeatLabel) {
            "Hot" -> Icons.Rounded.Whatshot to StatusAlertRed
            "Warm" -> Icons.Rounded.Whatshot to StatusNoticeAmber
            else -> Icons.Rounded.AcUnit to NustNavy
        }

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("shuttle_seat_prediction_banner"),
            shape = RoundedCornerShape(10.dp),
            color = seatBg,
            border = BorderStroke(1.dp, seatFg.copy(alpha = 0.30f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AirlineSeatReclineNormal,
                        contentDescription = null,
                        tint = seatFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = seatText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = seatFg
                        )
                        Text(
                            text = "~${prediction.estimatedFreeSeats}/${prediction.seatCapacity} free",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = heatIcon,
                        contentDescription = null,
                        tint = heatColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = prediction.currentOrNextStop,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = heatColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    } else if (isAdminBuild && !isBackendConfigured) {
        Surface(
            onClick = onConnectServer,
            modifier = modifier
                .fillMaxWidth()
                .testTag("connect_seat_server_banner"),
            shape = RoundedCornerShape(10.dp),
            color = StatusNoticeAmberBg,
            border = BorderStroke(1.dp, StatusNoticeAmber.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = StatusNoticeAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Connect server for seat predictions",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusNoticeAmber,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AdminFastLearningFeedbackBar(
    isSubmitting: Boolean,
    onSelectLevel: (ShuttleOccupancyFeedback) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val buttonSpecs = listOf(
            Triple(ShuttleOccupancyFeedback.PLENTY, AcademicSlate, AcademicSlateContainer),
            Triple(ShuttleOccupancyFeedback.HALF, NustNavy, NustNavyContainer),
            Triple(ShuttleOccupancyFeedback.FEW, CoolTealAccent, CoolTealContainer),
            Triple(ShuttleOccupancyFeedback.FULL, StatusAlertRed, StatusAlertRedBg)
        )

        buttonSpecs.forEach { (level, fg, bg) ->
            Surface(
                onClick = { if (!isSubmitting) onSelectLevel(level) },
                shape = RoundedCornerShape(10.dp),
                color = bg,
                border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag("admin_seat_feedback_${level.apiCode.lowercase(Locale.US)}")
            ) {
                Column(
                    modifier = Modifier.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = level.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        maxLines = 1
                    )
                    Text(
                        text = level.seatsHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
        }
        if (isSubmitting) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun SelectedShuttleMiniCard(
    item: ShuttleWithDistance,
    isAdminBuild: Boolean,
    isSeatBackendConfigured: Boolean,
    isSubmittingFeedback: Boolean,
    onFocus: () -> Unit,
    onDismiss: () -> Unit,
    onSubmitFeedback: (ShuttleOccupancyFeedback) -> Unit,
    onOpenServerSettings: () -> Unit
) {
    val (accentColor, badgeBg, trendText) = movementColorsAndLabel(item)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_shuttle_mini_card"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        border = BorderStroke(1.5.dp, accentColor),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onFocus),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CarNumberChip(
                    number = item.shuttle.shuttleNumber.ifBlank { item.shuttle.name.take(2) },
                    accentColor = accentColor
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.shuttle.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StatusPill(
                            text = trendText,
                            containerColor = badgeBg,
                            contentColor = accentColor
                        )
                    }
                    val details = buildString {
                        append(item.shuttle.routeName)
                        item.distanceMeters?.let { append(" • ${GeoUtils.formatDistance(it)}") }
                        if (item.shuttle.isActive && item.estimatedMinutes != null) {
                            append(" (~${item.estimatedMinutes} min)")
                        }
                    }
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("dismiss_selected_shuttle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SeatAvailabilityBadgeRow(
                prediction = item.seatPrediction,
                isAdminBuild = isAdminBuild,
                isBackendConfigured = isSeatBackendConfigured,
                onConnectServer = onOpenServerSettings
            )

            if (isAdminBuild) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                AdminFastLearningFeedbackBar(
                    isSubmitting = isSubmittingFeedback,
                    onSelectLevel = onSubmitFeedback
                )
            }
        }
    }
}

@Composable
private fun ShuttlesMenuSheetContent(
    state: ShuttlesUiState,
    isAdminBuild: Boolean,
    onLocateUser: () -> Unit,
    onFitAll: () -> Unit,
    onRefresh: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenServerSettings: () -> Unit,
    onSubmitFeedback: (Shuttle, ShuttleOccupancyFeedback) -> Unit,
    onSelectAndLocateShuttle: (ShuttleWithDistance) -> Unit,
    onClose: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Sheet Header
        item(key = "menu_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Shuttles",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    state.lastSyncedMs?.let { syncedMs ->
                        Text(
                            text = "Updated ${SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date(syncedMs))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("shuttle_menu_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close"
                    )
                }
            }
        }

        // 2. Quick Map Controls
        item(key = "menu_quick_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuActionTile(
                    icon = Icons.Rounded.MyLocation,
                    label = "Locate Me",
                    highlighted = true,
                    onClick = onLocateUser,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shuttle_recenter_user_button")
                )
                MenuActionTile(
                    icon = Icons.Rounded.CenterFocusStrong,
                    label = "Fit Map",
                    highlighted = false,
                    onClick = onFitAll,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shuttle_fit_all_button")
                )
                MenuActionTile(
                    icon = Icons.Rounded.Refresh,
                    label = "Refresh",
                    highlighted = false,
                    isLoading = state.isRefreshing,
                    onClick = onRefresh,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shuttle_refresh_button")
                )
            }
        }

        // 3. Admin-only Seat Model Status Card
        if (isAdminBuild) {
            item(key = "menu_seat_ai_status") {
                SeatModelStatusCard(
                    snapshot = state.seatPredictions,
                    onOpenServerSettings = onOpenServerSettings
                )
            }
        }

        // 4. Concise GPS Prompt (only if permission not granted yet)
        if (!state.hasLocationPermission) {
            item(key = "menu_location_prompt") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Enable GPS to see shuttle distance & direction.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onRequestLocationPermission,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("enable_location_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Text("Enable")
                        }
                    }
                }
            }
        }

        // 5. Compact Color Legend (essential for understanding map colors)
        item(key = "menu_color_legend") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDotItem(color = ShuttleApproachingGreen, label = "Approaching")
                    LegendDotItem(color = ShuttleMovingAwayRed, label = "Moving Away")
                    LegendDotItem(color = MaterialTheme.colorScheme.onSurfaceVariant, label = "Stopped")
                }
            }
        }

        // 6. Closest Shuttle Highlight Card
        if (state.closestActiveShuttle != null) {
            item(key = "menu_closest_shuttle") {
                ClosestShuttleCard(
                    closest = state.closestActiveShuttle,
                    isAdminBuild = isAdminBuild,
                    isSeatBackendConfigured = state.isSeatBackendConfigured,
                    isSubmittingFeedback = state.submittingFeedbackShuttleId == state.closestActiveShuttle.shuttle.id,
                    onFocus = onSelectAndLocateShuttle,
                    onSubmitFeedback = { level ->
                        onSubmitFeedback(state.closestActiveShuttle.shuttle, level)
                    },
                    onOpenServerSettings = onOpenServerSettings
                )
            }
        }

        // 7. Tracked Shuttles List
        if (state.shuttlesWithDistance.isEmpty()) {
            item(key = "menu_empty_shuttles") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.feedStatus == ShuttleFeedStatus.CONNECTING) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Connecting to live shuttle feed…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "No shuttles broadcasting right now.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                items = state.shuttlesWithDistance,
                key = { index, item -> "shuttle_${item.shuttle.id}_$index" }
            ) { _, item ->
                ShuttleRowCard(
                    item = item,
                    isSelected = item.shuttle.id == state.selectedShuttleId,
                    isClosest = item.shuttle.id == state.closestActiveShuttle?.shuttle?.id,
                    onClick = { onSelectAndLocateShuttle(item) }
                )
            }
        }

        // 8. Subtle Contact footer link
        item(key = "menu_contact_footer") {
            val menuContext = LocalContext.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Contact",
                    style = MaterialTheme.typography.labelSmall.copy(
                        textDecoration = TextDecoration.Underline
                    ),
                    color = LinkCobaltBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            runCatching {
                                menuContext.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Abdullahout"))
                                )
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("shuttle_menu_contact_link")
                )
            }
        }
    }
}

@Composable
private fun SeatModelStatusCard(
    snapshot: SeatPredictionsSnapshot?,
    onOpenServerSettings: () -> Unit
) {
    Surface(
        onClick = onOpenServerSettings,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (snapshot != null) NustNavyContainer.copy(alpha = 0.55f) else StatusNoticeAmberBg.copy(alpha = 0.75f),
        border = BorderStroke(
            1.dp,
            if (snapshot != null) NustNavy.copy(alpha = 0.30f) else StatusNoticeAmber.copy(alpha = 0.40f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Psychology,
                contentDescription = null,
                tint = if (snapshot != null) NustNavy else StatusNoticeAmber,
                modifier = Modifier.size(22.dp)
            )
            if (snapshot != null) {
                val busyPct = (snapshot.timeOfDayBusyness * 100).toInt()
                Text(
                    text = "Seat AI · ${snapshot.trainingSamples} labels · $busyPct% rush",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = NustNavy
                )
            } else {
                Text(
                    text = "Connect Seat AI Server",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = StatusNoticeAmber
                )
            }
        }
    }
}

@Composable
private fun MenuActionTile(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (highlighted) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 54.dp),
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(19.dp),
                    strokeWidth = 2.dp,
                    color = contentColor
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LegendDotItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CarNumberChip(
    number: String,
    accentColor: Color
) {
    Surface(
        modifier = Modifier.size(46.dp),
        shape = RoundedCornerShape(10.dp),
        color = accentColor
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = number.take(4),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Icon(
                imageVector = Icons.Rounded.DirectionsCar,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ClosestShuttleCard(
    closest: ShuttleWithDistance,
    isAdminBuild: Boolean,
    isSeatBackendConfigured: Boolean,
    isSubmittingFeedback: Boolean,
    onFocus: (ShuttleWithDistance) -> Unit,
    onSubmitFeedback: (ShuttleOccupancyFeedback) -> Unit,
    onOpenServerSettings: () -> Unit
) {
    val (accentColor, badgeBg, trendText) = movementColorsAndLabel(closest)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NearMe,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Closest Shuttle",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusPill(
                    text = trendText,
                    containerColor = badgeBg,
                    contentColor = accentColor
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = closest.shuttle.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = closest.shuttle.routeName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (closest.distanceMeters != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = GeoUtils.formatDistance(closest.distanceMeters),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (closest.shuttle.isActive) {
                            Text(
                                text = "~${closest.estimatedMinutes ?: 1} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            SeatAvailabilityBadgeRow(
                prediction = closest.seatPrediction,
                isAdminBuild = isAdminBuild,
                isBackendConfigured = isSeatBackendConfigured,
                onConnectServer = onOpenServerSettings
            )

            if (isAdminBuild) {
                AdminFastLearningFeedbackBar(
                    isSubmitting = isSubmittingFeedback,
                    onSelectLevel = onSubmitFeedback
                )
            }

            OutlinedButton(
                onClick = { onFocus(closest) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag("closest_shuttle_focus_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.GpsFixed,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Locate")
            }
        }
    }
}

@Composable
private fun ShuttleRowCard(
    item: ShuttleWithDistance,
    isSelected: Boolean,
    isClosest: Boolean,
    onClick: () -> Unit
) {
    val (accentColor, badgeBg, trendText) = movementColorsAndLabel(item)
    val pred = item.seatPrediction

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shuttle_item_${item.shuttle.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CarNumberChip(
                number = item.shuttle.shuttleNumber.ifBlank { item.shuttle.name.take(2) },
                accentColor = accentColor
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.shuttle.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isClosest && item.shuttle.isActive) {
                        Icon(
                            imageVector = Icons.Rounded.NearMe,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                val subtitle = buildString {
                    append(item.shuttle.routeName)
                    if (pred != null) {
                        append(" • ${pred.currentOrNextStop}")
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (pred != null) {
                    StatusPill(
                        text = if (pred.seatAvailable) "Seats: Yes" else "Seats: No",
                        containerColor = if (pred.seatAvailable) StatusActiveGreenBg else StatusAlertRedBg,
                        contentColor = if (pred.seatAvailable) StatusActiveGreen else StatusAlertRed
                    )
                } else if (item.distanceMeters != null) {
                    Text(
                        text = GeoUtils.formatDistance(item.distanceMeters),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                StatusPill(
                    text = trendText,
                    containerColor = badgeBg,
                    contentColor = accentColor
                )
            }
        }
    }
}

@Composable
private fun movementColorsAndLabel(item: ShuttleWithDistance): Triple<Color, Color, String> {
    return when (item.movementTrend) {
        ShuttleMovementTrend.APPROACHING -> Triple(
            ShuttleApproachingGreen,
            ShuttleApproachingGreenBg,
            "Approaching"
        )
        ShuttleMovementTrend.MOVING_AWAY -> Triple(
            ShuttleMovingAwayRed,
            ShuttleMovingAwayRedBg,
            "Moving Away"
        )
        ShuttleMovementTrend.ACTIVE_UNKNOWN -> Triple(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primaryContainer,
            "Active"
        )
        ShuttleMovementTrend.STOPPED -> Triple(
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceVariant,
            item.shuttle.rawStatus
        )
    }
}
