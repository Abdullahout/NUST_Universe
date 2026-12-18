package com.example.ui.home

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DepartmentProfile
import com.example.data.model.DepartmentSection
import com.example.data.model.DepartmentStat
import com.example.ui.components.CampusMediaImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicSlate
import com.example.ui.theme.AcademicSlateContainer
import com.example.ui.theme.CoolTealAccent
import com.example.ui.theme.CoolTealContainer
import com.example.ui.theme.HeritageCrimson
import com.example.ui.theme.HeritageCrimsonBg
import com.example.ui.theme.LinkCobaltBlue
import com.example.ui.theme.NustNavy
import com.example.ui.theme.NustNavyContainer
import com.example.ui.theme.NustNavyDeep
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoBg

private const val GITHUB_PROFILE_URL = "https://github.com/Abdullahout"

private val FALLBACK_SMME_DEPARTMENT = DepartmentProfile(
    id = "dept_smme",
    shortCode = "SMME",
    name = "School of Mechanical & Manufacturing Engineering",
    heroBadge = "EST. 2008 • NUST H-12 ISLAMABAD",
    heroTitle = "Welcome to NUST Universe",
    bannerImageKey = "",
    stats = listOf(
        DepartmentStat("2008", "Founded"),
        DepartmentStat("4", "Departments"),
        DepartmentStat("H-12", "East Wing")
    ),
    storyTitle = "The Story of SMME",
    storySubtitle = "Heritage, Innovation & Life at NUST H-12",
    sections = listOf(
        DepartmentSection(
            heading = "Origins & Founding Vision (2008)",
            body = "Established in 2008 at the heart of the National University of Sciences and Technology's flagship H-12 campus in Islamabad, the School of Mechanical and Manufacturing Engineering (SMME) was founded to elevate Pakistan's engineering landscape through precision manufacturing, mechanical design, and applied research."
        )
    )
)

@Composable
fun HomeScreen(
    departments: List<DepartmentProfile>,
    selectedDepartment: DepartmentProfile?,
    isAdminBuild: Boolean,
    onSelectDepartment: (String) -> Unit,
    onNavigateToShuttles: () -> Unit,
    onNavigateToCibo: () -> Unit,
    onNavigateToClubs: () -> Unit,
    onNavigateToMarcas: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeDept = selectedDepartment ?: departments.firstOrNull() ?: FALLBACK_SMME_DEPARTMENT
    var deptMenuExpanded by remember { mutableStateOf(false) }

    val openStudentGitHub: () -> Unit = {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_PROFILE_URL)))
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("home_screen_feed"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0. Admin App Identification Strip (Admin-only build)
        if (isAdminBuild) {
            item(key = "home_admin_app_banner") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_admin_app_badge"),
                    shape = RoundedCornerShape(12.dp),
                    color = HeritageCrimsonBg,
                    border = BorderStroke(1.2.dp, HeritageCrimson.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Admin App",
                            tint = HeritageCrimson,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Admin App • Verified Shuttle AI Trainer",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = HeritageCrimson
                            )
                            Text(
                                text = "Live shuttle seat labeling & portal sync are enabled on this build.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 1. Student Department Selector Dropdown (Populated from Admin Portal)
        item(key = "home_department_selector") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 1.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { deptMenuExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("home_department_dropdown_trigger"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(NustNavyContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = "Select department",
                                tint = NustNavy,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MY DEPARTMENT / SCHOOL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${activeDept.shortCode} — ${activeDept.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Expand department list",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    DropdownMenu(
                        expanded = deptMenuExpanded,
                        onDismissRequest = { deptMenuExpanded = false },
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .testTag("home_department_dropdown_menu")
                    ) {
                        val options = departments.ifEmpty { listOf(activeDept) }
                        options.forEach { dept ->
                            val isSelected = dept.id == activeDept.id
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = dept.shortCode,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) NustNavy else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = dept.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                onClick = {
                                    onSelectDepartment(dept.id)
                                    deptMenuExpanded = false
                                },
                                modifier = Modifier.testTag("home_dept_option_${dept.shortCode}")
                            )
                        }
                    }
                }
            }
        }

        // 2. Department Architectural Hero Banner (Swaps per Department)
        item(key = "home_dept_hero_${activeDept.id}") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(215.dp)
                ) {
                    CampusMediaImage(
                        imageKey = activeDept.bannerImageKey,
                        contentDescription = "${activeDept.shortCode} NUST H-12 Campus Building",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        NustNavyDeep.copy(alpha = 0.25f),
                                        NustNavyDeep.copy(alpha = 0.50f),
                                        NustNavyDeep.copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )

                    StatusPill(
                        text = activeDept.heroBadge.ifBlank { "${activeDept.shortCode} • NUST H-12 ISLAMABAD" },
                        containerColor = CoolTealContainer.copy(alpha = 0.95f),
                        contentColor = Color(0xFF5C3400),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = activeDept.heroTitle.ifBlank { "Welcome to NUST Universe" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${activeDept.name} (${activeDept.shortCode})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFDBEAFE)
                        )
                    }
                }
            }
        }

        // 3. Developer Attribution Card with Blue "student" Link
        item(key = "home_developer_credit") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_developer_credit_card"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, NustNavy.copy(alpha = 0.35f)),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    NustNavyContainer.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(NustNavy, AcademicSlate)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val creditAnnotated = buildAnnotatedString {
                            append("Developed by a ")
                            withLink(
                                LinkAnnotation.Clickable(
                                    tag = "student_github",
                                    styles = TextLinkStyles(
                                        style = SpanStyle(
                                            color = LinkCobaltBlue,
                                            fontWeight = FontWeight.Bold,
                                            textDecoration = TextDecoration.Underline
                                        )
                                    ),
                                    linkInteractionListener = { openStudentGitHub() }
                                )
                            ) {
                                append("student")
                            }
                            append(" from SMME, NUST H-12")
                        }

                        Text(
                            text = creditAnnotated,
                            style = MaterialTheme.typography.titleMedium.copy(lineHeight = 23.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("home_student_github_link")
                        )
                        Text(
                            text = "Tap \"student\" to visit GitHub • Built for the H-12 campus community",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. Vibrant Campus Shortcuts (2x2 Jewel-Toned Grid)
        item(key = "home_quick_nav") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Explore H-12 Campus",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickNavTile(
                        title = "Shuttles",
                        subtitle = "Live map & seats",
                        icon = Icons.Rounded.DirectionsBus,
                        accentColor = NustNavy,
                        containerColor = NustNavyContainer,
                        onClick = onNavigateToShuttles,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shortcut_shuttles")
                    )
                    QuickNavTile(
                        title = "Cibo",
                        subtitle = "Campus cafes",
                        icon = Icons.Rounded.Restaurant,
                        accentColor = AcademicSlate,
                        containerColor = AcademicSlateContainer,
                        onClick = onNavigateToCibo,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shortcut_cibo")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickNavTile(
                        title = "Marcas",
                        subtitle = "Iconic spots",
                        icon = Icons.Rounded.Place,
                        accentColor = CoolTealAccent,
                        containerColor = CoolTealContainer,
                        onClick = onNavigateToMarcas,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shortcut_marcas")
                    )
                    QuickNavTile(
                        title = "Clubs",
                        subtitle = "Coming soon",
                        icon = Icons.Rounded.Groups,
                        accentColor = HeritageCrimson,
                        containerColor = HeritageCrimsonBg,
                        onClick = onNavigateToClubs,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shortcut_clubs")
                    )
                }
            }
        }

        // 5. Department Key Highlights Row (Swaps per Department)
        if (activeDept.stats.isNotEmpty()) {
            item(key = "home_dept_highlights_${activeDept.id}") {
                val badgePalette = listOf(
                    NustNavy to NustNavyContainer,
                    AcademicSlate to AcademicSlateContainer,
                    RoyalIndigo to RoyalIndigoBg,
                    CoolTealAccent to CoolTealContainer
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeDept.stats.take(3).forEachIndexed { idx, stat ->
                        val (accent, bg) = badgePalette[idx % badgePalette.size]
                        MilestoneBadge(
                            value = stat.value.ifBlank { "—" },
                            label = stat.label.ifBlank { "Info" },
                            accent = accent,
                            bg = bg,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 6. History & Legacy Editorial Article (Swaps per Department, editable in Admin Portal)
        item(key = "home_dept_history_${activeDept.id}") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(HeritageCrimsonBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = HeritageCrimson,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = activeDept.storyTitle.ifBlank { "The Story of ${activeDept.shortCode}" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (activeDept.storySubtitle.isNotBlank()) {
                                Text(
                                    text = activeDept.storySubtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HeritageCrimson
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    val sectionVisuals = listOf(
                        Triple(Icons.Rounded.School, NustNavy, NustNavyContainer),
                        Triple(Icons.Rounded.PrecisionManufacturing, AcademicSlate, AcademicSlateContainer),
                        Triple(Icons.Rounded.Engineering, CoolTealAccent, CoolTealContainer)
                    )

                    activeDept.sections.forEachIndexed { idx, section ->
                        val (icon, tint, bg) = sectionVisuals[idx % sectionVisuals.size]
                        HistorySectionBlock(
                            icon = icon,
                            iconTint = tint,
                            iconBg = bg,
                            heading = section.heading.ifBlank { activeDept.shortCode },
                            body = section.body
                        )
                    }
                }
            }
        }

        item(key = "home_bottom_spacer") {
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun QuickNavTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MilestoneBadge(
    value: String,
    label: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.85f),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistorySectionBlock(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    heading: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = heading,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
