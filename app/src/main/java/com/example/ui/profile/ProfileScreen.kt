package com.example.ui.profile

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ui.community.TermsAndConditionsSheet
import com.example.ui.community.formatRelativeTime
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrightMarigold
import com.example.ui.theme.BrightMarigoldBg
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CoralFlameBg
import com.example.ui.theme.LinkCobaltBlue
import com.example.ui.theme.NustNavy
import com.example.ui.theme.NustNavyContainer
import com.example.ui.theme.NustNavyDeep
import com.example.ui.theme.NustNavyLight
import com.example.ui.theme.RoseBerry
import com.example.ui.theme.VividEmerald
import com.example.ui.theme.VividEmeraldBg
import com.example.ui.viewmodel.AppUpdateState
import com.example.ui.viewmodel.CommunityViewModel

private const val DEVELOPER_GITHUB_URL = "https://github.com/Abdullahout"
private const val PRIVACY_POLICY_URL = "https://nust.ficer.org/privacy"

@Composable
fun ProfileScreen(
    viewModel: CommunityViewModel,
    onOpenPost: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val session by viewModel.studentSession.collectAsStateWithLifecycle()

    var showTermsSheet by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var acceptTermsCallback by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(session?.token) {
        if (session != null) {
            viewModel.refreshProfile()
        }
    }

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("profile_screen_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (session == null) {
            item(key = "auth_onboarding_card") {
                PasswordlessOtpCard(
                    viewModel = viewModel,
                    onOpenTerms = { onAccepted ->
                        acceptTermsCallback = onAccepted
                        showTermsSheet = true
                    }
                )
            }
        } else {
            val user = state.profileUser
            val handle = user?.handle ?: session!!.handle
            val dept = user?.department ?: session!!.department
            val batch = user?.batch ?: session!!.batch
            val bio = user?.bio ?: session!!.bio
            val trustTier = user?.trustTier ?: session!!.trustTier
            val emailMasked = user?.emailMasked ?: session!!.emailMasked

            // 1. Profile Hero Card
            item(key = "profile_hero") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, NustNavy.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(NustNavyDeep, NustNavy, NustNavyLight)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(CoralFlame),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = handle.take(2).uppercase(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "u/$handle",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val (tierIcon, tierColor) = when (trustTier) {
                                        "MOD" -> Icons.Rounded.Shield to CoralFlame
                                        "TRUSTED" -> Icons.Rounded.Verified to Color(0xFF4ADE80)
                                        else -> Icons.Rounded.Schedule to Color(0xFFFBBF24)
                                    }
                                    Icon(
                                        imageVector = tierIcon,
                                        contentDescription = null,
                                        tint = tierColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    text = emailMasked,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCFF0F4)
                                )
                                StatusPill(
                                    text = if (batch.isNotBlank()) "c/$dept • $batch" else "c/$dept",
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                )
                            }
                            Surface(
                                onClick = { showEditProfileDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit profile",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        if (bio.isNotBlank()) {
                            Text(
                                text = bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE6F7F8)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProfileStatPill(
                                icon = Icons.Rounded.Forum,
                                value = (user?.postsCount ?: 0).toString(),
                                label = "Posts",
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatPill(
                                icon = Icons.Rounded.ChatBubbleOutline,
                                value = (user?.commentsCount ?: 0).toString(),
                                label = "Comments",
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatPill(
                                icon = Icons.Rounded.LocalFireDepartment,
                                value = (user?.reactionsReceived ?: 0).toString(),
                                label = "Reacts",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Concise Trust Progress Card (when NEW)
            if (trustTier == "NEW") {
                item(key = "profile_trust_card") {
                    val approved = user?.approvedPostsCount ?: 0
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = VividEmerald,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = "$approved/2 approved posts",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { (approved / 2f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = VividEmerald,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(
                                text = "Your first 2 posts are reviewed before instant posting unlocks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 3. My Recent Posts
            if (state.profilePosts.isNotEmpty()) {
                item(key = "my_posts_header") {
                    Text(
                        text = "Your Posts",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(state.profilePosts.take(6), key = { it.id }) { post ->
                    Surface(
                        onClick = { onOpenPost(post.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${post.communityName} • ${formatRelativeTime(post.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = post.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (post.status == "PENDING_REVIEW") {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = BrightMarigoldBg
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.HourglassTop,
                                            contentDescription = null,
                                            tint = BrightMarigold,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "In Review",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = BrightMarigold
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NustNavyContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = NustNavy,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = post.totalReactions.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = NustNavy
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // 3b. Blocked Users (only shown when non-empty)
            if (state.blockedUsers.isNotEmpty()) {
                item(key = "blocked_users_header") {
                    Text(
                        text = "Blocked Users",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(state.blockedUsers, key = { "blocked_${it.id}" }) { blocked ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "u/${blocked.handle}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(onClick = { viewModel.unblockUser(blocked.id) }) {
                                Text("Unblock")
                            }
                        }
                    }
                }
            }
        }

        // 4. App Version & Update Card (hidden in Play Store build)
        if (BuildConfig.ENABLE_SELF_UPDATER) {
            item(key = "update_app_card") {
                UpdateAppCard(
                    updateState = state.appUpdate,
                    onCheckUpdates = { viewModel.checkForAppUpdates(silent = false) },
                    onDownloadUpdate = { url -> openUrl(url) }
                )
            }
        }

        // 5. Clear, Concise Action Buttons
        item(key = "profile_actions_card") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            acceptTermsCallback = null
                            showTermsSheet = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                    ) {
                        Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Terms", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { openUrl(PRIVACY_POLICY_URL) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Privacy", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { openUrl(DEVELOPER_GITHUB_URL) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Contact", maxLines = 1)
                    }
                }

                if (session != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.signOut() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseBerry),
                            border = BorderStroke(1.dp, RoseBerry.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }

    if (showTermsSheet) {
        TermsAndConditionsSheet(
            onDismiss = { showTermsSheet = false },
            onAccept = acceptTermsCallback
        )
    }

    if (showEditProfileDialog && session != null) {
        val currentBio = state.profileUser?.bio ?: session!!.bio
        val currentDept = state.profileUser?.department ?: session!!.department
        var bioInput by remember(currentBio) { mutableStateOf(currentBio) }
        var deptInput by remember(currentDept) { mutableStateOf(currentDept) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { if (it.length <= 160) bioInput = it },
                        label = { Text("Bio") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Department", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.communities.filter { it.id != "NUST" }, key = { it.id }) { board ->
                            FilterChip(
                                selected = deptInput == board.id,
                                onClick = { deptInput = board.id },
                                label = { Text(board.id) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateProfile(bioInput, deptInput)
                    showEditProfileDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account?", fontWeight = FontWeight.Bold, color = RoseBerry) },
            text = { Text("This permanently deletes your profile and signs you out.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAccount()
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseBerry)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PasswordlessOtpCard(
    viewModel: CommunityViewModel,
    onOpenTerms: (onAccept: () -> Unit) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val otp = state.otpFlow

    var emailInput by remember { mutableStateOf(otp.email) }
    var codeInput by remember { mutableStateOf("") }
    var handleInput by remember { mutableStateOf("") }
    var selectedDept by remember(otp.inferredDepartment) { mutableStateOf(otp.inferredDepartment) }
    var acceptedTerms by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, NustNavy.copy(alpha = 0.35f)),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Clean Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(NustNavyDeep, NustNavy, NustNavyLight)
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(CoralFlame),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "NUST Sign In",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "Official NUST email required",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD6F4F7)
                        )
                    }
                }
                StatusPill(
                    text = "NUST",
                    containerColor = Color.White.copy(alpha = 0.20f),
                    contentColor = Color.White
                )
            }

            AnimatedContent(
                targetState = otp.codeSent,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "otp_step_transition"
            ) { codeSent ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!codeSent) {
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            label = { Text("NUST Email") },
                            placeholder = { Text("name@student.nust.edu.pk") },
                            leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_email_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Text(
                            text = "We'll email you a 6-digit login code — no password needed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!otp.errorMessage.isNullOrBlank()) {
                            Text(
                                text = otp.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = { viewModel.requestOtp(emailInput) },
                            enabled = emailInput.isNotBlank() && !otp.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = CoralFlame),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("otp_send_button")
                        ) {
                            if (otp.isLoading) {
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
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Send Code", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VividEmeraldBg
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MarkEmailRead,
                                    contentDescription = null,
                                    tint = VividEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Code sent to ${otp.email}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = VividEmerald,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Check Spam/Junk if it takes a moment.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) codeInput = it },
                            label = { Text("6-Digit Code") },
                            placeholder = { Text("123456") },
                            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_code_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (!otp.isExistingUser) {
                            OutlinedTextField(
                                value = handleInput,
                                onValueChange = { if (it.length <= 22) handleInput = it },
                                label = { Text("Choose Username") },
                                placeholder = { Text("e.g. mech_owl") },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                prefix = { Text("u/") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("otp_handle_input"),
                                shape = RoundedCornerShape(12.dp)
                            )

                            Text(
                                text = "Department",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(state.communities.filter { it.id != "NUST" }, key = { it.id }) { board ->
                                    FilterChip(
                                        selected = selectedDept == board.id,
                                        onClick = { selectedDept = board.id },
                                        label = { Text(board.id) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = acceptedTerms,
                                    onCheckedChange = { acceptedTerms = it },
                                    colors = CheckboxDefaults.colors(checkedColor = NustNavy)
                                )
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "I agree to the ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Terms & Conditions",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDecoration = TextDecoration.Underline,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = LinkCobaltBlue,
                                        modifier = Modifier.clickable {
                                            onOpenTerms { acceptedTerms = true }
                                        }
                                    )
                                }
                            }
                        }

                        if (!otp.errorMessage.isNullOrBlank()) {
                            Text(
                                text = otp.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        val canVerify = codeInput.length == 6 && !otp.isLoading &&
                            (otp.isExistingUser || (handleInput.trim().length >= 3 && acceptedTerms))

                        Button(
                            onClick = {
                                viewModel.verifyOtp(
                                    code = codeInput,
                                    handle = handleInput,
                                    department = selectedDept,
                                    acceptedTerms = otp.isExistingUser || acceptedTerms
                                )
                            },
                            enabled = canVerify,
                            colors = ButtonDefaults.buttonColors(containerColor = VividEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("otp_verify_button")
                        ) {
                            if (otp.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = if (otp.isExistingUser) "Sign In" else "Create Account",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { viewModel.resetOtpFlow() }) {
                                Text("Change Email")
                            }
                            TextButton(onClick = { viewModel.requestOtp(otp.email) }, enabled = !otp.isLoading) {
                                Text("Resend Code")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UpdateAppCard(
    updateState: AppUpdateState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (updateState.updateAvailable) 1.5.dp else 1.dp,
            color = if (updateState.updateAvailable) CoralFlame else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (updateState.updateAvailable) CoralFlameBg else NustNavyContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (updateState.updateAvailable) Icons.Rounded.SystemUpdate else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (updateState.updateAvailable) CoralFlame else NustNavy,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = if (updateState.updateAvailable) {
                        "v${BuildConfig.VERSION_NAME} → v${updateState.latestVersionName}"
                    } else {
                        "v${BuildConfig.VERSION_NAME}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (updateState.updateAvailable) {
                Button(
                    onClick = { onDownloadUpdate(updateState.downloadUrl) },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralFlame),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("update_app_download_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Update", fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = onCheckUpdates,
                    enabled = !updateState.isChecking,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("update_app_check_button")
                ) {
                    if (updateState.isChecking) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text("Check Update", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun ProfileStatPill(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.16f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFFD6F4F7),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD6F4F7)
            )
        }
    }
}
