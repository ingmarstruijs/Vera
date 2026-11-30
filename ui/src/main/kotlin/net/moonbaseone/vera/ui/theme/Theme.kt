package net.moonbaseone.vera.ui.theme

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
import net.moonbaseone.vera.shared.theme.ThemeChoice
import net.moonbaseone.vera.shared.ui.DesignTokens

private val PrimaryTeal = Color(DesignTokens.PRIMARY_GREEN)
private val PrimaryContainer = Color(DesignTokens.PRIMARY_CONTAINER)
private val AccentPurple = Color(DesignTokens.ACCENT_PURPLE)
private val AccentPurpleContainer = Color(DesignTokens.ACCENT_PURPLE_CONTAINER)
private val ErrorRed = Color(DesignTokens.ERROR_RED)
private val TextDark = Color(DesignTokens.TEXT_DARK)
private val TextSecondary = Color(DesignTokens.TEXT_SECONDARY)
private val SurfaceLight = Color(DesignTokens.SURFACE_LIGHT)
private val OutlineSubtle = Color(DesignTokens.OUTLINE_SUBTLE)

private val LightColors = lightColorScheme(
    primary = PrimaryTeal,
    onPrimary = Color.White,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = TextDark,
    secondary = AccentPurple,
    onSecondary = Color.White,
    secondaryContainer = AccentPurpleContainer,
    onSecondaryContainer = Color(0xFF2A1B55),
    tertiary = PrimaryTeal,
    error = ErrorRed,
    errorContainer = Color(DesignTokens.BANNER_ERROR_BG),
    onErrorContainer = ErrorRed,
    surface = SurfaceLight,
    onSurface = TextDark,
    surfaceVariant = Color(DesignTokens.SURFACE_MINT),
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    outlineVariant = OutlineSubtle,
    background = SurfaceLight,
    onBackground = TextDark,
)

private val DarkColors = darkColorScheme(
    primary = Color(DesignTokens.PRIMARY_GREEN_DARK),
    onPrimary = Color(DesignTokens.ON_PRIMARY_DARK),
    primaryContainer = Color(DesignTokens.PRIMARY_CONTAINER_DARK),
    onPrimaryContainer = Color(DesignTokens.ON_PRIMARY_CONTAINER_DARK),
    secondary = Color(DesignTokens.ACCENT_PURPLE_DARK),
    onSecondary = Color(0xFF1A1035),
    secondaryContainer = Color(DesignTokens.ACCENT_PURPLE_CONTAINER_DARK),
    onSecondaryContainer = Color(DesignTokens.TEXT_ON_DARK),
    tertiary = Color(DesignTokens.PRIMARY_GREEN_DARK),
    error = Color(DesignTokens.ERROR_RED_DARK),
    errorContainer = Color(DesignTokens.BANNER_ERROR_BG_DARK),
    onErrorContainer = Color(DesignTokens.ERROR_RED_DARK),
    surface = Color(DesignTokens.SURFACE_DARK),
    onSurface = Color(DesignTokens.TEXT_ON_DARK),
    surfaceVariant = Color(DesignTokens.SURFACE_VARIANT_DARK),
    onSurfaceVariant = Color(DesignTokens.TEXT_SECONDARY_DARK),
    outline = Color(DesignTokens.OUTLINE_DARK),
    outlineVariant = Color(DesignTokens.OUTLINE_VARIANT_DARK),
    background = Color(DesignTokens.SURFACE_DARK),
    onBackground = Color(DesignTokens.TEXT_ON_DARK),
)

/** Slightly calmer type scale: clearer hierarchy for clinical reading. */
private val VeraTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
)

/** True when Vera is drawing the dark palette, including an explicit Light or Dark choice. */
val LocalVeraDarkTheme = staticCompositionLocalOf { false }

@Composable
fun VeraTheme(
    themeChoice: ThemeChoice = ThemeChoice.System,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeChoice) {
        ThemeChoice.System -> isSystemInDarkTheme()
        ThemeChoice.Light -> false
        ThemeChoice.Dark -> true
    }
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    CompositionLocalProvider(LocalVeraDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VeraTypography,
            content = content,
        )
    }
}

@Composable
private fun veraInDarkTheme(): Boolean = LocalVeraDarkTheme.current

@Composable
fun statusColor(fhirStatus: String?): Color =
    Color(DesignTokens.statusColorArgb(fhirStatus, dark = veraInDarkTheme()))

@Composable
fun warningBannerBackground(): Color =
    Color(
        if (veraInDarkTheme()) DesignTokens.BANNER_WARNING_BG_DARK
        else DesignTokens.BANNER_WARNING_BG,
    )

@Composable
fun warningBannerForeground(): Color =
    Color(if (veraInDarkTheme()) DesignTokens.AMBER_DARK else DesignTokens.AMBER)

@Composable
fun errorBannerBackground(): Color =
    Color(
        if (veraInDarkTheme()) DesignTokens.BANNER_ERROR_BG_DARK
        else DesignTokens.BANNER_ERROR_BG,
    )

@Composable
fun sentinelBackground(): Color =
    Color(
        if (veraInDarkTheme()) DesignTokens.SENTINEL_BG_DARK
        else DesignTokens.SENTINEL_BG,
    )

@Composable
fun sentinelAccent(): Color =
    Color(
        if (veraInDarkTheme()) DesignTokens.SENTINEL_GREEN_DARK
        else DesignTokens.SENTINEL_GREEN,
    )

@Composable
fun mintWash(): Color =
    Color(
        if (veraInDarkTheme()) DesignTokens.PRIMARY_CONTAINER_DARK
        else DesignTokens.SURFACE_MINT,
    )

@Composable
fun lavenderWash(): Color =
    Color(
        if (veraInDarkTheme()) DesignTokens.ACCENT_PURPLE_CONTAINER_DARK
        else DesignTokens.SURFACE_LAVENDER,
    )
