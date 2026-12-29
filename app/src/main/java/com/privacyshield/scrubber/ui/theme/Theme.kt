package com.privacyshield.scrubber.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ShieldEmerald = Color(0xFF10B981)
val ShieldEmeraldLight = Color(0xFF34D399)
val ShieldEmeraldDark = Color(0xFF047857)
val RiskHighCoral = Color(0xFFEF4444)
val RiskMediumAmber = Color(0xFFF59E0B)
val RiskLowSlate = Color(0xFF64748B)

private val DarkColorScheme = darkColorScheme(
    primary = ShieldEmeraldLight,
    onPrimary = Color(0xFF032318),
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF6EE7B7),
    onSecondary = Color(0xFF052E22),
    secondaryContainer = Color(0xFF162B25),
    onSecondaryContainer = Color(0xFFD1FAE5),
    background = Color(0xFF0B1210),
    onBackground = Color(0xFFE6F0EC),
    surface = Color(0xFF0B1210),
    onSurface = Color(0xFFE6F0EC),
    surfaceContainerLow = Color(0xFF121C19),
    surfaceContainer = Color(0xFF172420),
    surfaceContainerHigh = Color(0xFF1E2E29),
    onSurfaceVariant = Color(0xFF9FB5AC),
    outline = Color(0xFF364C44),
    outlineVariant = Color(0xFF23352F),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF451518),
    onErrorContainer = Color(0xFFFECACA),
)

private val LightColorScheme = lightColorScheme(
    primary = ShieldEmeraldDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0F766E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    background = Color(0xFFF4F8F6),
    onBackground = Color(0xFF0F1D18),
    surface = Color(0xFFF4F8F6),
    onSurface = Color(0xFF0F1D18),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFECF3F0),
    surfaceContainerHigh = Color(0xFFE2ECE8),
    onSurfaceVariant = Color(0xFF485E56),
    outline = Color(0xFFB3C5BD),
    outlineVariant = Color(0xFFD6E2DD),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

@Composable
fun PrivacyScrubberTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
