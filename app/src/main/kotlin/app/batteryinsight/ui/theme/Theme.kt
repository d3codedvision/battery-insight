package app.batteryinsight.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import app.batteryinsight.settings.ThemeMode

// Color tokens come from the Stitch designs (screens/charge-*).

/** Status colors Material has no slot for. They only reinforce icons and labels (spec 7.1). */
data class StatusColors(
    val charge: Color,
    val chargeContainer: Color,
    val discharge: Color,
    val dischargePill: Color,
    val dischargePillBorder: Color,
    val health: Color,
    val healthContainer: Color,
    val onHealth: Color,
    val dischargeContainer: Color,
    val onDischarge: Color,
)

val LocalStatusColors = staticCompositionLocalOf { LightStatus }

private val LightStatus = StatusColors(
    charge = Color(0xFF2E7D32),
    chargeContainer = Color(0xFFE8F5E9),
    discharge = Color(0xFFB45309),
    dischargePill = Color(0xFFF6FAF8),
    dischargePillBorder = Color(0xFFDAE5E1),
    health = Color(0xFF5B21B6),
    healthContainer = Color(0xFFEBDDFF),
    onHealth = Color(0xFFFFFFFF),
    dischargeContainer = Color(0xFFFFEDE5),
    onDischarge = Color(0xFFFFFFFF),
)

private val DarkStatus = StatusColors(
    charge = Color(0xFF81C784),
    chargeContainer = Color(0xFF003909),
    discharge = Color(0xFFFFB74D),
    dischargePill = Color(0xFF532200),
    dischargePillBorder = Color.Transparent,
    health = Color(0xFFB39DDB),
    healthContainer = Color(0xFF3F008D),
    onHealth = Color(0xFF250059),
    dischargeContainer = Color(0xFF532200),
    onDischarge = Color(0xFF331200),
)

private val AmoledStatus = DarkStatus.copy(
    charge = Color(0xFF86EFAC),
    discharge = Color(0xFFFCD34D),
    health = Color(0xFFC4B5FD),
)

private val LightColors = lightColorScheme().with(
    background = Color(0xFFF6FAF8),
    surface = Color(0xFFFFFFFF),
    surfaceTonal = Color(0xFFEEF1EF),
    primary = Color(0xFF00695C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7F8EF),
    onPrimaryContainer = Color(0xFF00201B),
    onSurface = Color(0xFF171D1B),
    onSurfaceVariant = Color(0xFF434846),
    outline = Color(0xFF889390),
    outlineVariant = Color(0xFFDAE5E1),
)

private val DarkColors = darkColorScheme().with(
    background = Color(0xFF101413),
    surface = Color(0xFF1B211F),
    surfaceTonal = Color(0xFF242B28),
    primary = Color(0xFF4EBAAA),
    onPrimary = Color(0xFF00201B),
    primaryContainer = Color(0xFF003730),
    onPrimaryContainer = Color(0xFFA0F2E1),
    onSurface = Color(0xFFE0E3E1),
    onSurfaceVariant = Color(0xFFA8ACAA),
    outline = Color(0xFF6E7976),
    outlineVariant = Color(0xFF283230),
)

private val AmoledColors = darkColorScheme().with(
    background = Color(0xFF000000),
    surface = Color(0xFF0D0F0E),
    surfaceTonal = Color(0xFF141816),
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF00201B),
    primaryContainer = Color(0xFF003730),
    onPrimaryContainer = Color(0xFFB5FFEF),
    onSurface = Color(0xFFF2F4F3),
    onSurfaceVariant = Color(0xFFA8ACAA),
    outline = Color(0xFF6E7976),
    outlineVariant = Color(0xFF2A302E),
)

private fun ColorScheme.with(
    background: Color,
    surface: Color,
    surfaceTonal: Color,
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    onSurface: Color,
    onSurfaceVariant: Color,
    outline: Color,
    outlineVariant: Color,
) = copy(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = primary,
    onSecondary = onPrimary,
    // Navigation indicator and selected chips.
    secondaryContainer = primaryContainer,
    onSecondaryContainer = onPrimaryContainer,
    background = background,
    onBackground = onSurface,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceTonal,
    onSurfaceVariant = onSurfaceVariant,
    surfaceTint = primary,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    // Navigation bar and menus.
    surfaceContainer = surface,
    // Dialogs.
    surfaceContainerHigh = surface,
    // Default filled Card.
    surfaceContainerHighest = surfaceTonal,
    outline = outline,
    outlineVariant = outlineVariant,
    // Snackbar.
    inverseSurface = onSurface,
    inverseOnSurface = background,
    inversePrimary = inversePrimaryFor(background),
)

/** The snackbar is light in the dark themes and dark in the light one; its action must contrast. */
private fun inversePrimaryFor(background: Color) =
    if (background.luminance() > 0.5f) Color(0xFF4EBAAA) else Color(0xFF00695C)

private fun Typography.tabular(style: TextStyle, size: Int, line: Int) =
    style.copy(fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")

private val AppTypography = Typography().run {
    copy(
        displaySmall = tabular(displaySmall, 40, 48),
        headlineMedium = tabular(headlineMedium, 32, 38),
        headlineSmall = tabular(headlineSmall, 24, 32),
        titleLarge = tabular(titleLarge, 20, 28),
    )
}

@Composable
fun BatteryInsightTheme(themeMode: ThemeMode, darkTheme: Boolean, content: @Composable () -> Unit) {
    val (colors, status) = when {
        themeMode == ThemeMode.AMOLED -> AmoledColors to AmoledStatus
        darkTheme -> DarkColors to DarkStatus
        else -> LightColors to LightStatus
    }
    CompositionLocalProvider(LocalStatusColors provides status) {
        MaterialTheme(colorScheme = colors, typography = AppTypography, content = content)
    }
}
