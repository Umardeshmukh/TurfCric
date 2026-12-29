package com.scoree.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/**
 * Semantic cricket scoring palette shared across light daylight & dark floodlight modes.
 */
data class ScoreeExtendedColors(
    val turfHeader: Color,
    val turfHeaderDeep: Color,
    val turfOnHeader: Color,
    val turfOnHeaderMuted: Color,
    val limeAccent: Color,
    val limeOnAccent: Color,
    val runDotBg: Color,
    val runDotFg: Color,
    val runFourBg: Color,
    val runFourFg: Color,
    val runSixBg: Color,
    val runSixFg: Color,
    val wicketBg: Color,
    val wicketFg: Color,
    val extraBg: Color,
    val extraFg: Color,
    val extraTintBg: Color,
    val extraTintFg: Color,
    val neutralTileBg: Color,
    val neutralTileFg: Color,
    val surfaceSubtle: Color,
    val hairline: Color
)

private val LightExtendedColors = ScoreeExtendedColors(
    turfHeader = Color(0xFF0F3D2E),
    turfHeaderDeep = Color(0xFF0B2D22),
    turfOnHeader = Color(0xFFF6FBF4),
    turfOnHeaderMuted = Color(0xFFB5D6C7),
    limeAccent = Color(0xFFD9F24D),
    limeOnAccent = Color(0xFF10241A),
    runDotBg = Color(0xFFE7EDE8),
    runDotFg = Color(0xFF213028),
    runFourBg = Color(0xFF157A3D),
    runFourFg = Color(0xFFFFFFFF),
    runSixBg = Color(0xFF1B57C9),
    runSixFg = Color(0xFFFFFFFF),
    wicketBg = Color(0xFFC62828),
    wicketFg = Color(0xFFFFFFFF),
    extraBg = Color(0xFFB86500),
    extraFg = Color(0xFFFFFFFF),
    extraTintBg = Color(0xFFFFF0D9),
    extraTintFg = Color(0xFF6B3900),
    neutralTileBg = Color(0xFFFFFFFF),
    neutralTileFg = Color(0xFF101D17),
    surfaceSubtle = Color(0xFFECF0EA),
    hairline = Color(0xFFD6DDD4)
)

private val DarkExtendedColors = ScoreeExtendedColors(
    turfHeader = Color(0xFF123F30),
    turfHeaderDeep = Color(0xFF0B2B20),
    turfOnHeader = Color(0xFFF4FAF1),
    turfOnHeaderMuted = Color(0xFFA7CBB9),
    limeAccent = Color(0xFFD9F24D),
    limeOnAccent = Color(0xFF0F2118),
    runDotBg = Color(0xFF24302A),
    runDotFg = Color(0xFFE5EDE7),
    runFourBg = Color(0xFF1C8A48),
    runFourFg = Color(0xFFFFFFFF),
    runSixBg = Color(0xFF2E6CE0),
    runSixFg = Color(0xFFFFFFFF),
    wicketBg = Color(0xFFD63636),
    wicketFg = Color(0xFFFFFFFF),
    extraBg = Color(0xFFD47B0A),
    extraFg = Color(0xFFFFFFFF),
    extraTintBg = Color(0xFF3A2810),
    extraTintFg = Color(0xFFFFD08F),
    neutralTileBg = Color(0xFF1B241F),
    neutralTileFg = Color(0xFFF1F5F2),
    surfaceSubtle = Color(0xFF161E1A),
    hairline = Color(0xFF2B3831)
)

val LocalScoreeColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0F513B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5EDE0),
    onPrimaryContainer = Color(0xFF0B2F22),
    secondary = Color(0xFF395246),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDFE9E2),
    onSecondaryContainer = Color(0xFF14241C),
    tertiary = Color(0xFFB86500),
    onTertiary = Color(0xFFFFFFFF),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF),
    background = Color(0xFFF4F7F2),
    onBackground = Color(0xFF101D17),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF101D17),
    surfaceVariant = Color(0xFFE8EDE6),
    onSurfaceVariant = Color(0xFF42524A),
    outline = Color(0xFFC4CEC4),
    outlineVariant = Color(0xFFDCE3DA)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF66C799),
    onPrimary = Color(0xFF072B1C),
    primaryContainer = Color(0xFF124432),
    onPrimaryContainer = Color(0xFFD8F3E4),
    secondary = Color(0xFFB4CCC0),
    onSecondary = Color(0xFF1B2F26),
    secondaryContainer = Color(0xFF223029),
    onSecondaryContainer = Color(0xFFD9EAE1),
    tertiary = Color(0xFFFFB74D),
    onTertiary = Color(0xFF3A2100),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3B0909),
    background = Color(0xFF0D1410),
    onBackground = Color(0xFFEDF3EE),
    surface = Color(0xFF161F1B),
    onSurface = Color(0xFFEDF3EE),
    surfaceVariant = Color(0xFF222E28),
    onSurfaceVariant = Color(0xFFAABAB1),
    outline = Color(0xFF3E4E45),
    outlineVariant = Color(0xFF26332C)
)

private val ScoreeTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 54.sp,
        lineHeight = 58.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontSize = 36.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Bold
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold
    )
)

object ScoreeThemeExtras {
    val colors: ScoreeExtendedColors
        @Composable get() = LocalScoreeColors.current
}

@Composable
fun ScoreeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalScoreeColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ScoreeTypography,
            content = content
        )
    }
}
