package com.example.ui.community

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.StoredStudentSession
import com.example.data.remote.CommunityBoardDto
import com.example.data.remote.CommunityCommentDto
import com.example.data.remote.CommunityPostDto
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrightMarigold
import com.example.ui.theme.BrightMarigoldBg
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CoralFlameBg
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletBg
import com.example.ui.theme.NustNavy
import com.example.ui.theme.NustNavyContainer
import com.example.ui.theme.NustNavyDeep
import com.example.ui.theme.RoseBerry
import com.example.ui.theme.RoseBerryBg
import com.example.ui.theme.StatusNoticeAmber
import com.example.ui.theme.StatusNoticeAmberBg
import com.example.ui.theme.VividEmerald
import com.example.ui.theme.VividEmeraldBg
import com.example.ui.viewmodel.CommunityViewModel

private data class ReactionSpec(
    val key: String,
    val icon: ImageVector,
    val activeColor: Color,
    val activeBg: Color
)

private val FIVE_REACTIONS = listOf(
    ReactionSpec("UPVOTE", Icons.Rounded.ArrowUpward, CoralFlame, CoralFlameBg),
    ReactionSpec("FIRE", Icons.Rounded.LocalFireDepartment, BrightMarigold, BrightMarigoldBg),
    ReactionSpec("LAUGH", Icons.Rounded.SentimentVerySatisfied, VividEmerald, VividEmeraldBg),
    ReactionSpec("HELPFUL", Icons.Rounded.Lightbulb, NustNavy, NustNavyContainer),
    ReactionSpec("CARE", Icons.Rounded.Favorite, ElectricViolet, ElectricVioletBg)
)

private val POST_FLAIRS = listOf(
    "Discussion", "Lost & Found", "Rides", "Academics", "Question", "Campus", "Market", "Meme"
)

@Composable
fun CommunityFeedScreen(
    viewModel: CommunityViewModel,
    onOpenPost: (String) -> Unit,
    onRequestSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val session by viewModel.studentSession.collectAsStateWithLifecycle()

    var showCreatePostSheet by remember { mutableStateOf(false) }
    var reportTargetPostId by remember { mutableStateOf<String?>(null) }
    var blockTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(session?.token) {
        if (session != null) {
            viewModel.refreshFeed()
        }
    }

    if (session == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("community_locked_view"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.padding(32.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(NustNavyContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = NustNavy,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Button(
                    onClick = onRequestSignIn,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralFlame),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("community_unlock_button")
                ) {
                    Text("Sign in to unlock", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val selectedBoard = remember(state.communities, state.selectedCommunityId) {
        state.communities.firstOrNull { it.id == state.selectedCommunityId }
    }
    val accent = parseHexColor(selectedBoard?.colorHex ?: "#0D5E6E", NustNavy)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("community_feed_list"),
            contentPadding = PaddingValues(top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Horizontal Department & Main Sub-Community Switcher
            item(key = "community_boards_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.communities, key = { it.id }) { board ->
                        val isSelected = board.id == state.selectedCommunityId
                        val chipAccent = parseHexColor(board.colorHex, NustNavy)
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.03f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "board_chip_scale"
                        )
                        Surface(
                            onClick = { viewModel.selectCommunity(board.id) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) chipAccent else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) chipAccent else MaterialTheme.colorScheme.outline
                            ),
                            shadowElevation = if (isSelected) 3.dp else 0.dp,
                            modifier = Modifier
                                .scale(scale)
                                .testTag("community_chip_${board.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else chipAccent)
                                )
                                Text(
                                    text = board.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // 2. Purely Pictorial Control Strip (Hot / New / Account / Refresh)
            item(key = "community_pictorial_controls") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PictorialSortPill(
                            label = "Hot",
                            icon = Icons.Rounded.Whatshot,
                            selected = state.sortMode == "hot",
                            activeColor = CoralFlame,
                            onClick = { viewModel.selectSort("hot") }
                        )
                        PictorialSortPill(
                            label = "New",
                            icon = Icons.Rounded.Schedule,
                            selected = state.sortMode == "new",
                            activeColor = NustNavy,
                            onClick = { viewModel.selectSort("new") }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (session == null) {
                            Surface(
                                onClick = onRequestSignIn,
                                shape = RoundedCornerShape(12.dp),
                                color = CoralFlameBg,
                                border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonAdd,
                                        contentDescription = null,
                                        tint = CoralFlame,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = "Sign In",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CoralFlame
                                    )
                                }
                            }
                        } else {
                            StatusPill(
                                text = "u/${session!!.handle}",
                                containerColor = VividEmeraldBg,
                                contentColor = VividEmerald
                            )
                        }

                        Surface(
                            onClick = { viewModel.refreshFeed() },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.testTag("community_refresh_button")
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.isLoadingFeed) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(17.dp),
                                        strokeWidth = 2.dp,
                                        color = accent
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh",
                                        tint = accent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Pictorial Offline / Pictorial Empty / Posts Feed
            if (!state.feedError.isNullOrBlank() && state.posts.isEmpty()) {
                item(key = "feed_error_card") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            IconButton(
                                onClick = { viewModel.refreshFeed() },
                                modifier = Modifier.padding(start = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Retry",
                                    tint = CoralFlame,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            } else if (!state.isLoadingFeed && state.posts.isEmpty()) {
                item(key = "feed_empty_card") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forum,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            } else {
                items(state.posts, key = { it.id }) { post ->
                    val canBlockAuthor = post.authorId.isNotBlank() &&
                        post.authorId != session?.userId &&
                        post.authorId != "system_nust_universe"
                    RedditStylePostCard(
                        post = post,
                        onOpenPost = { onOpenPost(post.id) },
                        onReact = { reactionKey ->
                            viewModel.reactToPost(post.id, reactionKey, onNeedLogin = onRequestSignIn)
                        },
                        onReport = {
                            if (session == null) onRequestSignIn()
                            else reportTargetPostId = post.id
                        },
                        onBlockAuthor = if (canBlockAuthor) {
                            { blockTarget = post.authorId to post.authorHandle }
                        } else null,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
        }

        // Purely Pictorial Coral Create Post FAB
        FloatingActionButton(
            onClick = {
                if (session == null) {
                    onRequestSignIn()
                } else {
                    showCreatePostSheet = true
                }
            },
            containerColor = CoralFlame,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("community_create_post_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Create post",
                modifier = Modifier.size(26.dp)
            )
        }
    }

    if (showCreatePostSheet && session != null) {
        CreatePostSheet(
            communities = state.communities,
            defaultCommunityId = state.selectedCommunityId,
            session = session!!,
            isSubmitting = state.isSubmitting,
            onDismiss = { showCreatePostSheet = false },
            onSubmit = { commId, flair, title, body, imgUri ->
                viewModel.createPost(commId, flair, title, body, imgUri) {
                    showCreatePostSheet = false
                }
            }
        )
    }

    reportTargetPostId?.let { postId ->
        ReportPostDialog(
            onDismiss = { reportTargetPostId = null },
            onConfirm = { reason ->
                viewModel.reportPost(postId, reason)
                reportTargetPostId = null
            }
        )
    }

    blockTarget?.let { (userId, handle) ->
        BlockUserConfirmDialog(
            handle = handle,
            onDismiss = { blockTarget = null },
            onConfirm = {
                viewModel.blockUser(userId, handle)
                blockTarget = null
            }
        )
    }
}

@Composable
fun RedditStylePostCard(
    post: CommunityPostDto,
    onOpenPost: () -> Unit,
    onReact: (String) -> Unit,
    onReport: () -> Unit,
    onBlockAuthor: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val flairColors = flairColorPair(post.flair)
    val resolvedImg = remember(post.imageUrl) {
        post.imageUrl
            .replace("://ficer.org/", "://nust.ficer.org/")
            .replace("://www.ficer.org/", "://nust.ficer.org/")
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPost)
            .testTag("community_post_${post.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (post.isPinned) 1.5.dp else 1.dp,
            color = if (post.isPinned) NustNavy.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Top Meta Row: Community • Author • Relative Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (post.isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = CoralFlame,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = post.communityName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "• u/${post.authorHandle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (post.authorTrustTier == "MOD" || post.authorTrustTier == "TRUSTED") {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = if (post.authorTrustTier == "MOD") CoralFlame else VividEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = formatRelativeTime(post.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Flair + Department Tag + Pictorial Pending Badge
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = post.flair,
                    containerColor = flairColors.first,
                    contentColor = flairColors.second
                )
                if (post.authorDepartment.isNotBlank() && post.authorDepartment != "NUST") {
                    val deptText = if (post.authorBatch.isNotBlank()) {
                        "${post.authorDepartment} '${post.authorBatch.takeLast(2)}"
                    } else post.authorDepartment
                    StatusPill(
                        text = deptText,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (post.status == "PENDING_REVIEW") {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = StatusNoticeAmberBg
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassTop,
                            contentDescription = null,
                            tint = StatusNoticeAmber,
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                .size(14.dp)
                        )
                    }
                }
            }

            Text(
                text = post.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (post.body.isNotBlank()) {
                Text(
                    text = post.body,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (resolvedImg.startsWith("http://") || resolvedImg.startsWith("https://")) {
                AsyncImage(
                    model = resolvedImg,
                    contentDescription = post.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Pictorial 5 Reactions + Pictorial Comment Count & Flag Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    ReactionStrip(
                        post = post,
                        onReact = onReact
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = onOpenPost,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = "Comments",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = post.commentCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    IconButton(
                        onClick = onReport,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "Report",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    if (onBlockAuthor != null) {
                        IconButton(
                            onClick = onBlockAuthor,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = "Block user",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReactionStrip(
    post: CommunityPostDto,
    onReact: (String) -> Unit
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FIVE_REACTIONS.forEach { spec ->
            val count = post.reactionCounts[spec.key] ?: 0
            val active = post.viewerReaction == spec.key
            val bounceScale by animateFloatAsState(
                targetValue = if (active) 1.08f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "react_${spec.key}"
            )
            Surface(
                onClick = { onReact(spec.key) },
                shape = RoundedCornerShape(18.dp),
                color = if (active) spec.activeBg else MaterialTheme.colorScheme.background,
                border = BorderStroke(
                    width = if (active) 1.3.dp else 1.dp,
                    color = if (active) spec.activeColor else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.scale(bounceScale)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.key,
                        tint = if (active) spec.activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    if (count > 0) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (active) spec.activeColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    postId: String,
    viewModel: CommunityViewModel,
    onBack: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val session by viewModel.studentSession.collectAsStateWithLifecycle()

    var commentText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<CommunityCommentDto?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }
    var blockTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(postId) {
        viewModel.openPostDetail(postId)
    }

    val post = state.activePostDetail

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = post?.communityName.orEmpty(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (post != null && post.canDelete) {
                        IconButton(onClick = { viewModel.deletePost(post.id, onDeleted = onBack) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color.White)
                        }
                    }
                    if (post != null) {
                        val canBlockPostAuthor = post.authorId.isNotBlank() &&
                            post.authorId != session?.userId &&
                            post.authorId != "system_nust_universe"
                        if (canBlockPostAuthor) {
                            IconButton(onClick = {
                                blockTarget = post.authorId to post.authorHandle
                            }) {
                                Icon(Icons.Rounded.Block, contentDescription = "Block user", tint = Color.White)
                            }
                        }
                        IconButton(onClick = {
                            if (session == null) onRequestSignIn() else showReportDialog = true
                        }) {
                            Icon(Icons.Rounded.Flag, contentDescription = "Report", tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NustNavyDeep)
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnimatedVisibility(visible = replyTarget != null, enter = fadeIn(), exit = fadeOut()) {
                        replyTarget?.let { target ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NustNavyContainer.copy(alpha = 0.65f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                                        contentDescription = null,
                                        tint = NustNavyDeep,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "u/${target.authorHandle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NustNavyDeep,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                IconButton(onClick = { replyTarget = null }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    if (session == null) {
                        Button(
                            onClick = onRequestSignIn,
                            colors = ButtonDefaults.buttonColors(containerColor = CoralFlame),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Login,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign in to comment", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = commentText,
                                onValueChange = { commentText = it },
                                placeholder = { Text("Write a comment…") },
                                modifier = Modifier.weight(1f),
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp)
                            )
                            IconButton(
                                onClick = {
                                    if (commentText.isNotBlank()) {
                                        viewModel.addComment(
                                            postId = postId,
                                            body = commentText,
                                            parentCommentId = replyTarget?.id
                                        ) {
                                            commentText = ""
                                            replyTarget = null
                                        }
                                    }
                                },
                                enabled = commentText.isNotBlank() && !state.isSubmitting
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send",
                                    tint = if (commentText.isNotBlank()) CoralFlame else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (post == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = NustNavy)
            }
        } else {
            val resolvedDetailImg = remember(post.imageUrl) {
                post.imageUrl
                    .replace("://ficer.org/", "://nust.ficer.org/")
                    .replace("://www.ficer.org/", "://nust.ficer.org/")
            }
            val topLevelComments = remember(state.activePostComments) {
                state.activePostComments.filter { it.parentCommentId.isNullOrBlank() }
            }
            val repliesByParent = remember(state.activePostComments) {
                state.activePostComments
                    .filter { !it.parentCommentId.isNullOrBlank() }
                    .groupBy { it.parentCommentId!! }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "detail_post_body") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                                Text(
                                    text = "${post.communityName} • u/${post.authorHandle}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = formatRelativeTime(post.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val flairColors = flairColorPair(post.flair)
                            StatusPill(text = post.flair, containerColor = flairColors.first, contentColor = flairColors.second)

                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (post.body.isNotBlank()) {
                                Text(
                                    text = post.body,
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (resolvedDetailImg.startsWith("http://") || resolvedDetailImg.startsWith("https://")) {
                                AsyncImage(
                                    model = resolvedDetailImg,
                                    contentDescription = post.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 320.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            ReactionStrip(
                                post = post,
                                onReact = { key -> viewModel.reactToPost(post.id, key, onNeedLogin = onRequestSignIn) }
                            )
                        }
                    }
                }

                // Pictorial Comment Counter Divider
                item(key = "comments_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.activePostComments.size.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                if (state.isLoadingDetail && state.activePostComments.isEmpty()) {
                    item(key = "comments_loading") {
                        Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    }
                } else if (topLevelComments.isNotEmpty()) {
                    items(topLevelComments, key = { it.id }) { comment ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val canBlockCommenter = comment.authorId.isNotBlank() &&
                                comment.authorId != session?.userId &&
                                comment.authorId != "system_nust_universe"
                            CommentCard(
                                comment = comment,
                                isNested = false,
                                onReply = { replyTarget = comment },
                                onBlock = if (canBlockCommenter) {
                                    { blockTarget = comment.authorId to comment.authorHandle }
                                } else null
                            )
                            val children = repliesByParent[comment.id].orEmpty()
                            children.forEach { reply ->
                                val canBlockReplier = reply.authorId.isNotBlank() &&
                                    reply.authorId != session?.userId &&
                                    reply.authorId != "system_nust_universe"
                                CommentCard(
                                    comment = reply,
                                    isNested = true,
                                    onReply = { replyTarget = comment },
                                    onBlock = if (canBlockReplier) {
                                        { blockTarget = reply.authorId to reply.authorHandle }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog && post != null) {
        ReportPostDialog(
            onDismiss = { showReportDialog = false },
            onConfirm = { reason ->
                viewModel.reportPost(post.id, reason)
                showReportDialog = false
            }
        )
    }

    blockTarget?.let { (userId, handle) ->
        BlockUserConfirmDialog(
            handle = handle,
            onDismiss = { blockTarget = null },
            onConfirm = {
                val blockedPostAuthor = post?.authorId == userId
                viewModel.blockUser(userId, handle) {
                    if (blockedPostAuthor) onBack()
                }
                blockTarget = null
            }
        )
    }
}

@Composable
private fun BlockUserConfirmDialog(
    handle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Block u/$handle?", fontWeight = FontWeight.Bold) },
        text = { Text("Their posts and comments will be hidden.") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = RoseBerry)
            ) {
                Text("Block")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CommentCard(
    comment: CommunityCommentDto,
    isNested: Boolean,
    onReply: () -> Unit,
    onBlock: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (isNested) 24.dp else 0.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (isNested) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    Text(
                        text = "u/${comment.authorHandle}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (comment.authorDepartment.isNotBlank() && comment.authorDepartment != "NUST") {
                        Text(
                            text = "• ${comment.authorDepartment}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatRelativeTime(comment.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!isNested) {
                        IconButton(
                            onClick = onReply,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = "Reply",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (onBlock != null) {
                        IconButton(
                            onClick = onBlock,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = "Block user",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = comment.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePostSheet(
    communities: List<CommunityBoardDto>,
    defaultCommunityId: String,
    session: StoredStudentSession,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (communityId: String, flair: String, title: String, body: String, imageUri: Uri?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedComm by remember { mutableStateOf(defaultCommunityId) }
    var selectedFlair by remember { mutableStateOf(POST_FLAIRS.first()) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        pickedImageUri = uri
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (session.trustTier == "NEW") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StatusNoticeAmberBg,
                    border = BorderStroke(1.dp, StatusNoticeAmber.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "First 2 posts require quick moderator approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusNoticeAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(communities, key = { it.id }) { board ->
                    FilterChip(
                        selected = selectedComm == board.id,
                        onClick = { selectedComm = board.id },
                        label = { Text(board.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(POST_FLAIRS) { flair ->
                    FilterChip(
                        selected = selectedFlair == flair,
                        onClick = { selectedFlair = flair },
                        label = { Text(flair) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 160) title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = body,
                onValueChange = { if (it.length <= 2500) body = it },
                label = { Text("Details (optional)") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            if (pickedImageUri != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = pickedImageUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Surface(
                        onClick = { pickedImageUri = null },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove photo",
                            tint = Color.White,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { photoPicker.launch("image/*") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Photo")
                }

                Button(
                    onClick = { onSubmit(selectedComm, selectedFlair, title, body, pickedImageUri) },
                    enabled = title.trim().length >= 4 && !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralFlame),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (session.trustTier == "NEW") "Submit" else "Post",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportPostDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val reasons = listOf(
        "Harassment / Doxxing",
        "Spam / Scam",
        "Academic Dishonesty",
        "Inappropriate Content"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Post", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reasons.forEach { reason ->
                    val active = selectedReason == reason
                    Surface(
                        onClick = { selectedReason = reason },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) CoralFlameBg else MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            1.dp,
                            if (active) CoralFlame else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) CoralFlame else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedReason) },
                colors = ButtonDefaults.buttonColors(containerColor = CoralFlame)
            ) {
                Text("Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PictorialSortPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, if (selected) activeColor else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun parseHexColor(hex: String, fallback: Color): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

private fun flairColorPair(flair: String): Pair<Color, Color> {
    return when {
        flair.contains("Lost", ignoreCase = true) -> RoseBerryBg to RoseBerry
        flair.contains("Ride", ignoreCase = true) -> VividEmeraldBg to VividEmerald
        flair.contains("Announcement", ignoreCase = true) -> CoralFlameBg to CoralFlame
        flair.contains("Academic", ignoreCase = true) -> ElectricVioletBg to ElectricViolet
        flair.contains("Meme", ignoreCase = true) -> BrightMarigoldBg to BrightMarigold
        else -> NustNavyContainer to NustNavy
    }
}

fun formatRelativeTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "now"
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "${diffSec}s"
        diffSec < 3600L -> "${diffSec / 60L}m"
        diffSec < 86400L -> "${diffSec / 3600L}h"
        else -> "${diffSec / 86400L}d"
    }
}
