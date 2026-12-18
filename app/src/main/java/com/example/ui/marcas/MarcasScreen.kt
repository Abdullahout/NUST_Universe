package com.example.ui.marcas

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.MarcaEntity
import com.example.data.location.GeoUtils
import com.example.data.model.UserLocation
import com.example.ui.components.CampusMediaImage
import com.example.ui.components.InstitutionalEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicSlate
import com.example.ui.theme.AcademicSlateContainer
import com.example.ui.theme.CoolTealAccent
import com.example.ui.theme.CoolTealContainer
import com.example.ui.theme.HeritageCrimson
import com.example.ui.theme.HeritageCrimsonBg
import com.example.ui.theme.NustNavy
import com.example.ui.theme.NustNavyContainer
import com.example.ui.theme.NustNavyDeep
import com.example.ui.viewmodel.CampusViewModel
import java.util.Locale

@Composable
fun MarcasListScreen(
    viewModel: CampusViewModel,
    userLocation: UserLocation?,
    onMarcaSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val marcas by viewModel.filteredMarcas.collectAsStateWithLifecycle()

    if (marcas.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InstitutionalEmptyState(
                title = "Discovering H-12 landmarks",
                subtitle = "Famous spots and photos inside NUST H-12 will load shortly."
            )
        }
        return
    }

    // Randomized full-viewport vertical feed (like a social photo feed, zero search friction)
    val feedSpots = remember(marcas.map { it.id }) {
        marcas.shuffled()
    }
    val pagerState = rememberPagerState(pageCount = { feedSpots.size })

    VerticalPager(
        state = pagerState,
        modifier = modifier
            .fillMaxSize()
            .background(NustNavyDeep)
            .testTag("marcas_vertical_discovery_feed")
    ) { page ->
        val spot = feedSpots[page]
        val distanceLabel = userLocation?.let { loc ->
            GeoUtils.formatDistance(
                GeoUtils.distanceMeters(loc.latitude, loc.longitude, spot.latitude, spot.longitude)
            )
        }
        MarcaDiscoveryFeedPage(
            spot = spot,
            pageIndex = page,
            totalCount = feedSpots.size,
            distanceLabel = distanceLabel,
            onOpenDetail = { onMarcaSelected(spot.id) }
        )
    }
}

@Composable
private fun MarcaDiscoveryFeedPage(
    spot: MarcaEntity,
    pageIndex: Int,
    totalCount: Int,
    distanceLabel: String?,
    onOpenDetail: () -> Unit
) {
    val (zoneBg, zoneFg) = when {
        spot.zone.contains("Nature", ignoreCase = true) -> AcademicSlateContainer to AcademicSlate
        spot.zone.contains("Hub", ignoreCase = true) -> CoolTealContainer to Color(0xFF5C3400)
        spot.zone.contains("Academic", ignoreCase = true) -> NustNavyContainer to NustNavy
        else -> HeritageCrimsonBg to HeritageCrimson
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("marca_card_${spot.id}")
            .clickable(onClick = onOpenDetail)
    ) {
        // Full-bleed H-12 spot photograph
        CampusMediaImage(
            imageKey = spot.primaryImageKey,
            contentDescription = spot.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle top vignette for badges
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(NustNavyDeep.copy(alpha = 0.65f), Color.Transparent)
                    )
                )
        )

        // Rich deep sapphire gradient scrim at bottom for high-contrast reading
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            NustNavyDeep.copy(alpha = 0.72f),
                            NustNavyDeep.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        // Top HUD: Zone chip, distance, and feed position indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = spot.zone,
                    containerColor = zoneBg.copy(alpha = 0.96f),
                    contentColor = zoneFg
                )
                if (distanceLabel != null) {
                    StatusPill(
                        text = distanceLabel,
                        containerColor = AcademicSlate.copy(alpha = 0.92f),
                        contentColor = Color.White
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NustNavyDeep.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
            ) {
                Text(
                    text = "${pageIndex + 1} / $totalCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }

        // Bottom Editorial Spot Card Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = spot.name,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = spot.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE2ECF9),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = Color(0xFFFCD34D),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Best time: ${spot.bestTimeToVisit}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFFEF3C7)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenDetail,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcademicSlate,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("marca_open_detail_${spot.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Photos & Map", fontWeight = FontWeight.SemiBold)
                }

                if (pageIndex < totalCount - 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Swipe for next spot",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarcaDetailScreen(
    marcaId: String,
    viewModel: CampusViewModel,
    userLocation: UserLocation?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val marcaFlow = remember(marcaId) { viewModel.observeMarca(marcaId) }
    val spot by marcaFlow.collectAsStateWithLifecycle(initialValue = null)
    var fullscreenPhotoKey by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = spot?.name ?: "H-12 Landmark",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("marca_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NustNavy
                )
            )
        }
    ) { innerPadding ->
        val data = spot
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Loading campus spot…")
            }
            return@Scaffold
        }

        val gallery = remember(data.galleryImageKeysCsv, data.primaryImageKey) {
            data.galleryImageKeysCsv
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .ifEmpty { listOf(data.primaryImageKey) }
        }
        val pagerState = rememberPagerState(pageCount = { gallery.size })
        val distanceText = userLocation?.let { loc ->
            GeoUtils.formatDistance(
                GeoUtils.distanceMeters(loc.latitude, loc.longitude, data.latitude, data.longitude)
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "marca_gallery_pager") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val photoKey = gallery[page]
                            CampusMediaImage(
                                imageKey = photoKey,
                                contentDescription = "${data.name} photo ${page + 1}",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { fullscreenPhotoKey = photoKey }
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clickable { fullscreenPhotoKey = gallery[pagerState.currentPage] },
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = "Expand photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${pagerState.currentPage + 1}/${gallery.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }

                        if (gallery.size > 1) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                repeat(gallery.size) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .size(if (idx == pagerState.currentPage) 8.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (idx == pagerState.currentPage) Color.White
                                                else Color.White.copy(alpha = 0.45f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "marca_info_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = data.zone,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                            if (distanceText != null) {
                                StatusPill(
                                    text = "$distanceText from you",
                                    containerColor = AcademicSlateContainer,
                                    contentColor = AcademicSlate
                                )
                            }
                        }

                        Text(
                            text = data.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = data.summary,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = CoolTealAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Best time: ${data.bestTimeToVisit}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "H-12 Coordinates: %.4f° N, %.4f° E",
                                    data.latitude,
                                    data.longitude
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = {
                                val geoUri = Uri.parse(
                                    "geo:${data.latitude},${data.longitude}?q=${data.latitude},${data.longitude}(${Uri.encode(data.name)})"
                                )
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("marca_open_directions_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Campus Coordinates in Maps")
                        }
                    }
                }
            }
        }

        fullscreenPhotoKey?.let { key ->
            FullScreenPhotoDialog(
                imageKey = key,
                caption = data.name,
                onDismiss = { fullscreenPhotoKey = null }
            )
        }
    }
}

@Composable
private fun FullScreenPhotoDialog(
    imageKey: String,
    caption: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 3.5f)
                        scale = nextScale
                        offset = if (nextScale > 1f) offset + pan else Offset.Zero
                    }
                }
        ) {
            CampusMediaImage(
                imageKey = imageKey,
                contentDescription = caption,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("fullscreen_photo_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close full screen photo",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
