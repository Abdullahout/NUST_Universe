package com.example.ui.cibo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleanHands
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.MenuItemEntity
import com.example.data.model.CafeWithMenu
import com.example.data.model.ContributorRole
import com.example.data.remote.CafeReviewDto
import com.example.ui.community.formatRelativeTime
import com.example.ui.components.CampusMediaImage
import com.example.ui.components.FormalSearchField
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicSlate
import com.example.ui.theme.BrightMarigold
import com.example.ui.theme.CoolTealAccent
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.HeritageCrimson
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NustNavy
import com.example.ui.theme.NustNavyDeep
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusActiveGreenBg
import com.example.ui.viewmodel.CampusViewModel
import com.example.ui.viewmodel.CommunityViewModel
import java.util.Locale

private val CafeAccentCycle = listOf(
    NustNavy,
    AcademicSlate,
    CoolTealAccent,
    HeritageCrimson
)

@Composable
fun CiboListScreen(
    viewModel: CampusViewModel,
    onCafeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cafes by viewModel.filteredCafes.collectAsStateWithLifecycle()
    val query by viewModel.cafeQuery.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        FormalSearchField(
            value = query,
            onValueChange = { viewModel.updateCafeQuery(it) },
            placeholder = "Search cafes or dishes…",
            testTag = "cibo_search_field",
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)
        )

        if (cafes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restaurant,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(40.dp)
                )
            }
            return
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 158.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("cibo_cafe_grid"),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(cafes, key = { _, item -> item.cafe.id }) { index, item ->
                val accentColor = CafeAccentCycle[index % CafeAccentCycle.size]
                CafeGridCard(
                    item = item,
                    accentColor = accentColor,
                    onClick = { onCafeSelected(item.cafe.id) }
                )
            }
        }
    }
}

@Composable
private fun CafeGridCard(
    item: CafeWithMenu,
    accentColor: Color,
    onClick: () -> Unit
) {
    val cafe = item.cafe
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cafe_card_${cafe.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.28f)),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.12f)
            ) {
                CampusMediaImage(
                    imageKey = cafe.bannerImageKey,
                    contentDescription = cafe.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, NustNavyDeep.copy(alpha = 0.32f))
                            )
                        )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = cafe.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cafe.priceTier,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CiboDetailScreen(
    cafeId: String,
    viewModel: CampusViewModel,
    communityViewModel: CommunityViewModel,
    onBack: () -> Unit
) {
    val cafeFlow = remember(cafeId) { viewModel.observeCafe(cafeId) }
    val cafeWithMenu by cafeFlow.collectAsStateWithLifecycle(initialValue = null)
    val session by viewModel.contributorSession.collectAsStateWithLifecycle()
    val communityState by communityViewModel.uiState.collectAsStateWithLifecycle()
    val studentSession by communityViewModel.studentSession.collectAsStateWithLifecycle()
    val isVerifiedTester = session?.role == ContributorRole.VERIFIED_TESTER

    val activeTier = communityState.profileUser?.trustTier ?: studentSession?.trustTier.orEmpty()
    val canWriteTrustedReview = studentSession != null && (activeTier == "TRUSTED" || activeTier == "MOD")
    val reviewsBundle = communityState.cafeReviewsByCafeId[cafeId]

    var showAddMenuSheet by remember { mutableStateOf(false) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var showTrustedReviewSheet by remember { mutableStateOf(false) }

    LaunchedEffect(cafeId) {
        communityViewModel.loadCafeReviews(cafeId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = cafeWithMenu?.cafe?.name.orEmpty(),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("cibo_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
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
        val data = cafeWithMenu
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = NustNavy)
            }
            return@Scaffold
        }

        val cafe = data.cafe
        val groupedMenu = remember(data.menuItems) {
            data.menuItems.groupBy { it.category }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "cafe_header_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 2.dp
                ) {
                    Column {
                        CampusMediaImage(
                            imageKey = cafe.bannerImageKey,
                            contentDescription = cafe.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        )
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cafe.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = cafe.priceTier,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Place,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = cafe.zone,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = cafe.openHours,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Real Trusted-Account Reviews Card (Zero Placeholder Reviews)
            item(key = "trusted_reviews_card") {
                val reviewCount = reviewsBundle?.reviewCount ?: 0
                val reviewsList = reviewsBundle?.reviews.orEmpty()
                val overall = reviewsBundle?.overallRating ?: 0.0
                val taste = reviewsBundle?.tasteScore ?: 0.0
                val hygiene = reviewsBundle?.hygieneScore ?: 0.0
                val value = reviewsBundle?.valueScore ?: 0.0

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (reviewCount > 0) BrightMarigold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (reviewCount > 0) {
                                        "${String.format(Locale.US, "%.1f", overall)} ($reviewCount)"
                                    } else {
                                        "No reviews yet"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (canWriteTrustedReview) {
                                Button(
                                    onClick = { showTrustedReviewSheet = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralFlame),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("cibo_write_review_button")
                                ) {
                                    Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Review", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            } else if (studentSession != null) {
                                StatusPill(
                                    text = "Trusted (2 posts) to review",
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (reviewCount > 0) {
                            PictorialScoreBarRow(icon = Icons.Rounded.Restaurant, label = "Taste", score = taste, barColor = NustNavy)
                            PictorialScoreBarRow(icon = Icons.Rounded.CleanHands, label = "Hygiene", score = hygiene, barColor = AcademicSlate)
                            PictorialScoreBarRow(icon = Icons.Rounded.Payments, label = "Value", score = value, barColor = CoolTealAccent)
                        }

                        if (reviewsList.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            reviewsList.take(8).forEach { rev ->
                                TrustedCafeReviewRow(
                                    review = rev,
                                    onDelete = if (rev.canDelete) {
                                        { communityViewModel.deleteCafeReview(cafeId, rev.id) }
                                    } else null
                                )
                            }
                        }

                        if (isVerifiedTester) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showReviewSheet = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 46.dp)
                                        .testTag("tester_update_rating_button")
                                ) {
                                    Icon(imageVector = Icons.Rounded.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                                }
                                Button(
                                    onClick = { showAddMenuSheet = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 46.dp)
                                        .testTag("tester_add_menu_button")
                                ) {
                                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            groupedMenu.forEach { (category, itemsInCategory) ->
                item(key = "cat_$category") {
                    Text(
                        text = category.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(itemsInCategory, key = { it.id }) { menuItem ->
                    MenuItemCard(item = menuItem)
                }
            }
        }

        if (showAddMenuSheet) {
            AddMenuItemSheet(
                onDismiss = { showAddMenuSheet = false },
                onSubmit = { category, name, price, available, note, onResult ->
                    viewModel.submitMenuItem(cafe.id, category, name, price, available, note) { ok, msg ->
                        onResult(ok, msg)
                        if (ok) showAddMenuSheet = false
                    }
                }
            )
        }

        if (showTrustedReviewSheet) {
            TrustedCafeReviewSheet(
                isSubmitting = communityState.isSubmitting,
                onDismiss = { showTrustedReviewSheet = false },
                onSubmit = { taste, hygiene, value, comment ->
                    communityViewModel.submitCafeReview(cafeId, taste, hygiene, value, comment) {
                        showTrustedReviewSheet = false
                    }
                }
            )
        }

        if (showReviewSheet) {
            UpdateVerifiedReviewSheet(
                initialTaste = cafe.tasteScore.toFloat(),
                initialHygiene = cafe.hygieneScore.toFloat(),
                initialValue = cafe.valueScore.toFloat(),
                initialSummary = cafe.reviewSummary,
                onDismiss = { showReviewSheet = false },
                onSubmit = { taste, hygiene, value, summary, onResult ->
                    viewModel.submitVerifiedReview(cafe.id, taste, hygiene, value, summary) { ok, msg ->
                        onResult(ok, msg)
                        if (ok) showReviewSheet = false
                    }
                }
            )
        }
    }
}

@Composable
private fun PictorialScoreBarRow(icon: ImageVector, label: String, score: Double, barColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = barColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(52.dp)
        )
        LinearProgressIndicator(
            progress = { (score / 5.0).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Text(
            text = String.format(Locale.US, "%.1f", score),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MenuItemCard(item: MenuItemEntity) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.itemName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!item.isAvailable) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (item.isAvailable) StatusActiveGreenBg else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "PKR ${item.pricePkr}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                    color = if (item.isAvailable) StatusActiveGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMenuItemSheet(
    onDismiss: () -> Unit,
    onSubmit: (
        category: String,
        itemName: String,
        pricePkr: Int,
        isAvailable: Boolean,
        testerNote: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf("Fast Food") }
    var itemName by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var isAvailable by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = itemName,
                onValueChange = { itemName = it },
                leadingIcon = { Icon(Icons.Rounded.Restaurant, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                prefix = { Text("PKR ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(checked = isAvailable, onCheckedChange = { isAvailable = it })
            }
            if (!errorMsg.isNullOrBlank()) {
                Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val price = priceText.toIntOrNull()
                    if (category.isBlank() || itemName.isBlank() || price == null || price <= 0) {
                        return@Button
                    }
                    isSubmitting = true
                    errorMsg = null
                    onSubmit(category, itemName, price, isAvailable, "") { ok, msg ->
                        isSubmitting = false
                        if (!ok) errorMsg = msg
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = "Save")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpdateVerifiedReviewSheet(
    initialTaste: Float,
    initialHygiene: Float,
    initialValue: Float,
    initialSummary: String,
    onDismiss: () -> Unit,
    onSubmit: (
        taste: Double,
        hygiene: Double,
        value: Double,
        summary: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var taste by remember { mutableFloatStateOf(initialTaste) }
    var hygiene by remember { mutableFloatStateOf(initialHygiene) }
    var value by remember { mutableFloatStateOf(initialValue) }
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
            RatingSlider(Icons.Rounded.Restaurant, taste) { taste = it }
            RatingSlider(Icons.Rounded.CleanHands, hygiene) { hygiene = it }
            RatingSlider(Icons.Rounded.Payments, value) { value = it }
            if (!errorMsg.isNullOrBlank()) {
                Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    isSubmitting = true
                    errorMsg = null
                    onSubmit(taste.toDouble(), hygiene.toDouble(), value.toDouble(), initialSummary.ifBlank { "-" }) { ok, msg ->
                        isSubmitting = false
                        if (!ok) errorMsg = msg
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = "Save")
            }
        }
    }
}

@Composable
private fun TrustedCafeReviewRow(
    review: CafeReviewDto,
    onDelete: (() -> Unit)?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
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
                    text = "u/${review.authorHandle}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "★ ${String.format(Locale.US, "%.1f", review.overallRating)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.Bold,
                    color = BrightMarigold
                )
                Text(
                    text = formatRelativeTime(review.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete review",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        if (review.comment.isNotBlank()) {
            Text(
                text = review.comment,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrustedCafeReviewSheet(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (taste: Double, hygiene: Double, value: Double, comment: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var taste by remember { mutableFloatStateOf(4.0f) }
    var hygiene by remember { mutableFloatStateOf(4.0f) }
    var value by remember { mutableFloatStateOf(4.0f) }
    var comment by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Write Review", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            RatingSlider(Icons.Rounded.Restaurant, taste) { taste = it }
            RatingSlider(Icons.Rounded.CleanHands, hygiene) { hygiene = it }
            RatingSlider(Icons.Rounded.Payments, value) { value = it }
            OutlinedTextField(
                value = comment,
                onValueChange = { if (it.length <= 400) comment = it },
                label = { Text("Comment (optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Button(
                onClick = { onSubmit(taste.toDouble(), hygiene.toDouble(), value.toDouble(), comment) },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = CoralFlame),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text("Publish Review", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RatingSlider(
    icon: ImageVector,
    value: Float,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 1f..5f,
            steps = 7,
            modifier = Modifier.weight(1f)
        )
        Text(
            String.format(Locale.US, "%.1f", value),
            style = MaterialTheme.typography.labelSmall
        )
    }
}
