package com.example.ui.clubs

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AnnouncementEntity
import com.example.data.model.ClubWithAnnouncements
import com.example.data.model.ContributorRole
import com.example.ui.components.InstitutionalEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.theme.CautionTapeBlack
import com.example.ui.theme.CautionTapeYellow
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NustNavy
import com.example.ui.theme.NustNavyContainer
import com.example.ui.theme.NustNavyDeep
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusActiveGreenBg
import com.example.ui.theme.StatusNoticeAmber
import com.example.ui.theme.StatusNoticeAmberBg
import com.example.ui.viewmodel.CampusViewModel

@Composable
fun ClubsListScreen(
    viewModel: CampusViewModel,
    onClubSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clubs by viewModel.filteredClubs.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clipToBounds()
            .testTag("clubs_under_construction_screen")
    ) {
        // Underlying clubs directory preserved intact behind the Under Construction barrier
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.28f),
            userScrollEnabled = false,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(clubs, key = { it.club.id }) { item ->
                ClubDirectoryCard(
                    item = item,
                    onClick = { onClubSelected(item.club.id) }
                )
            }
        }

        // Full-screen Under Construction barrier with crisscrossed caution tape
        ClubsUnderConstructionOverlay(
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun ClubsUnderConstructionOverlay(
    modifier: Modifier = Modifier
) {
    val blockerInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .background(NustNavyDeep.copy(alpha = 0.78f))
            .clickable(
                interactionSource = blockerInteraction,
                indication = null,
                onClick = {}
            )
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        // Upper crisscrossed caution tapes
        CautionTapeRibbon(
            text = "ALL THE CLUBS AND SOCIETIES IN NUST",
            rotationDegrees = -13f,
            yOffset = (-215).dp
        )
        CautionTapeRibbon(
            text = "ALL THE CLUBS AND SOCIETIES IN NUST",
            rotationDegrees = 11f,
            yOffset = (-145).dp
        )

        // Lower crisscrossed caution tapes
        CautionTapeRibbon(
            text = "ALL THE CLUBS AND SOCIETIES IN NUST",
            rotationDegrees = 12f,
            yOffset = 155.dp
        )
        CautionTapeRibbon(
            text = "ALL THE CLUBS AND SOCIETIES IN NUST",
            rotationDegrees = -10f,
            yOffset = 225.dp
        )

        // Centerpiece Under Construction Plaque
        Surface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .testTag("clubs_under_construction_card"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.5.dp, CautionTapeYellow),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HazardStripeBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(CautionTapeYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Construction,
                            contentDescription = "Under Construction",
                            tint = CautionTapeBlack,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Text(
                        text = "UNDER CONSTRUCTION",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = 1.2.sp,
                        textAlign = TextAlign.Center
                    )

                    StatusPill(
                        text = "ALL THE CLUBS AND SOCIETIES IN NUST",
                        containerColor = NustNavyContainer,
                        contentColor = NustNavy
                    )

                    Text(
                        text = "We are actively building the verified H-12 clubs, societies, and official announcements hub. Check back soon!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                HazardStripeBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                )
            }
        }
    }
}

@Composable
private fun CautionTapeRibbon(
    text: String,
    rotationDegrees: Float,
    yOffset: Dp
) {
    val repeatedText = remember(text) {
        buildString {
            repeat(6) {
                append("   ")
                append(text)
                append("   •")
            }
        }
    }

    Box(
        modifier = Modifier
            .offset(y = yOffset)
            .requiredWidth(900.dp)
            .rotate(rotationDegrees)
            .background(CautionTapeYellow)
            .padding(vertical = 3.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(CautionTapeBlack)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = repeatedText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.1.sp,
                        fontSize = 13.sp
                    ),
                    color = CautionTapeBlack,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(CautionTapeBlack)
            )
        }
    }
}

@Composable
private fun HazardStripeBar(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clipToBounds()) {
        drawRect(color = CautionTapeYellow)
        val stripeWidth = 22f
        val step = stripeWidth * 2f
        var x = -size.height
        while (x < size.width + size.height) {
            val path = Path().apply {
                moveTo(x, size.height)
                lineTo(x + stripeWidth, size.height)
                lineTo(x + stripeWidth + size.height, 0f)
                lineTo(x + size.height, 0f)
                close()
            }
            drawPath(path = path, color = CautionTapeBlack)
            x += step
        }
        drawLine(
            color = CautionTapeBlack,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 2f
        )
    }
}

@Composable
private fun ClubDirectoryCard(
    item: ClubWithAnnouncements,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val club = item.club
    val latest = item.announcements.firstOrNull()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("club_card_${club.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = club.acronym,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = club.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${club.category} • ${club.schoolOrOffice}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                StatusPill(
                    text = "Active",
                    containerColor = StatusActiveGreenBg,
                    contentColor = StatusActiveGreen
                )
            }

            if (latest != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = latest.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${item.announcements.size} notices",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClubDetailScreen(
    clubId: String,
    viewModel: CampusViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clubFlow = remember(clubId) { viewModel.observeClub(clubId) }
    val clubData by clubFlow.collectAsStateWithLifecycle(initialValue = null)
    val session by viewModel.contributorSession.collectAsStateWithLifecycle()

    val canManageClub = session?.role == ContributorRole.CLUB_ADMIN &&
        (session?.assignedClubId == null || session?.assignedClubId == clubId)

    var showPostSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = clubData?.club?.acronym ?: "Society Profile",
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("club_detail_back")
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
        },
        floatingActionButton = {
            if (canManageClub) {
                FloatingActionButton(
                    onClick = { showPostSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("club_post_announcement_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Publish announcement"
                    )
                }
            }
        }
    ) { innerPadding ->
        val data = clubData
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Loading society details…")
            }
            return@Scaffold
        }

        val club = data.club

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "club_profile_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatusPill(
                                text = club.category,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                            StatusPill(
                                text = "ACTIVE SEMESTER",
                                containerColor = StatusActiveGreenBg,
                                contentColor = StatusActiveGreen
                            )
                        }
                        Text(
                            text = club.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = club.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = club.schoolOrOffice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (club.contactEmail.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MailOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = club.contactEmail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item(key = "announcements_header") {
                Text(
                    text = "Official Announcements (${data.announcements.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (data.announcements.isEmpty()) {
                item(key = "no_announcements") {
                    InstitutionalEmptyState(
                        title = "No active announcements",
                        subtitle = "Official notices, event schedules, and recruitment calls from ${club.acronym} will appear here."
                    )
                }
            } else {
                items(data.announcements, key = { it.id }) { ann ->
                    AnnouncementCard(
                        announcement = ann,
                        canDelete = canManageClub,
                        onOpenLink = { url ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        },
                        onDelete = { viewModel.deleteAnnouncement(club.id, ann.id) }
                    )
                }
            }
        }

        if (showPostSheet) {
            PostAnnouncementSheet(
                clubName = club.name,
                onDismiss = { showPostSheet = false },
                onSubmit = { title, body, eventDate, venue, isPinned, actionUrl, onResult ->
                    viewModel.publishAnnouncement(
                        clubId = club.id,
                        title = title,
                        body = body,
                        eventDate = eventDate,
                        venue = venue,
                        isPinned = isPinned,
                        actionUrl = actionUrl
                    ) { ok, msg ->
                        onResult(ok, msg)
                        if (ok) showPostSheet = false
                    }
                }
            )
        }
    }
}

@Composable
private fun AnnouncementCard(
    announcement: AnnouncementEntity,
    canDelete: Boolean,
    onOpenLink: (String) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (announcement.isPinned) 1.5.dp else 1.dp,
            color = if (announcement.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (announcement.isPinned) {
                        Surface(
                            color = StatusNoticeAmberBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = null,
                                    tint = StatusNoticeAmber,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "PINNED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusNoticeAmber
                                )
                            }
                        }
                    }
                    Text(
                        text = announcement.publishedAt,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete announcement",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Text(
                text = announcement.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = announcement.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (announcement.eventDate.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = announcement.eventDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (announcement.venue.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = announcement.venue,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val url = announcement.actionUrl
            if (!url.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { onOpenLink(url) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Open Official Link")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostAnnouncementSheet(
    clubName: String,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        body: String,
        eventDate: String,
        venue: String,
        isPinned: Boolean,
        actionUrl: String?,
        onResult: (Boolean, String) -> Unit
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("") }
    var actionUrl by remember { mutableStateOf("") }
    var isPinned by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Publish Official Announcement • $clubName",
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Announcement Headline") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Announcement Details") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = eventDate,
                onValueChange = { eventDate = it },
                label = { Text("Date & Time (e.g., Dec 12 • 04:00 PM)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = venue,
                onValueChange = { venue = it },
                label = { Text("H-12 Venue (e.g., SEECS Seminar Hall)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = actionUrl,
                onValueChange = { actionUrl = it },
                label = { Text("Registration / Info URL (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pin notice to top of society feed", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isPinned, onCheckedChange = { isPinned = it })
            }
            if (!errorMsg.isNullOrBlank()) {
                Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    if (title.isBlank() || body.isBlank()) {
                        errorMsg = "Headline and announcement details are required."
                        return@Button
                    }
                    isSubmitting = true
                    errorMsg = null
                    onSubmit(title, body, eventDate, venue, isPinned, actionUrl.ifBlank { null }) { ok, msg ->
                        isSubmitting = false
                        if (!ok) errorMsg = msg
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(if (isSubmitting) "Publishing…" else "Publish Notice")
            }
        }
    }
}
