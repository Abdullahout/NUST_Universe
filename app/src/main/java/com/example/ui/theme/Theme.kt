package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightNustColorScheme = lightColorScheme(
    primary = NustNavy,
    onPrimary = Color.White,
    primaryContainer = NustNavyContainer,
    onPrimaryContainer = OnNustNavyContainer,
    secondary = AcademicSlate,
    onSecondary = Color.White,
    secondaryContainer = AcademicSlateContainer,
    onSecondaryContainer = OnAcademicSlateContainer,
    tertiary = CoolTealAccent,
    onTertiary = Color.White,
    tertiaryContainer = CoolTealContainer,
    onTertiaryContainer = OnGoldContainer,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PureSurface,
    onSurface = InkPrimary,
    surfaceVariant = SubtleSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = HairlineOutline,
    outlineVariant = HairlineOutlineSubtle,
    error = StatusAlertRed,
    onError = Color.White,
    errorContainer = StatusAlertRedBg,
    onErrorContainer = StatusAlertRed
)

private val DarkNustColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = NustNavyDeep,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = Color(0xFFDDF7FA),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF04382C),
    secondaryContainer = Color(0xFF0D4D40),
    onSecondaryContainer = Color(0xFFD2F4EA),
    tertiary = Color(0xFFFF8364),
    onTertiary = Color(0xFF4A1406),
    tertiaryContainer = Color(0xFF6B2310),
    onTertiaryContainer = Color(0xFFFFE5DD),
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1D4652),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF5C1111),
    errorContainer = Color(0xFF451212),
    onErrorContainer = Color(0xFFFECACA)
)

val NustShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NustUniverseTheme(
    // Always use our vibrant, glare-free Mist-Teal & Deep Petrol Cyan theme (never sad dark colors)
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkNustColorScheme else LightNustColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NustTypography,
        shapes = NustShapes,
        content = content
    )
}
