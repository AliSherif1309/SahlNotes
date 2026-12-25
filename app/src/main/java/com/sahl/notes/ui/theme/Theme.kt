package com.sahl.notes.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sahl.notes.data.AppThemeMode
import com.sahl.notes.data.NoteColor

/**
 * Exact Light & Dark palette tokens matching `SahlTasks/SahlUi.kt` (`Palette(dark)`).
 */
@Immutable
data class SahlPalette(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val muted: Color,
    val subtle: Color,
    val ring: Color,
    val green: Color,
    val greenSoft: Color,
    val switchOff: Color,
    val gold: Color,
    val goldWhisper: Color,
    val goldSoft: Color,
    val banner: Color,
    val bannerInk: Color,
    val orange: Color,
    val blue: Color,
    val red: Color,
    val redSoft: Color
)

val DarkSahlPalette = SahlPalette(
    dark = true,
    bg = Color(0xFF0F1715),
    surface = Color(0xFF18221F),
    surfaceAlt = Color(0xFF1E2925),
    ink = Color(0xFFEDEBE4),
    muted = Color(0xFF9BA8A3),
    subtle = Color(0xFF7B8983),
    ring = Color(0xFF2A3531),
    green = Color(0xFF1E8A70),
    greenSoft = Color(0xFF16342A),
    switchOff = Color(0xFF2B3A35),
    gold = Color(0xFFE2C25B),
    goldWhisper = Color(0xFFE2C25B),
    goldSoft = Color(0xFF3A3015),
    banner = Color(0xFF1E2925),
    bannerInk = Color(0xFFEDEBE4),
    orange = Color(0xFFE7A15B),
    blue = Color(0xFF7FA8E8),
    red = Color(0xFFEF7B7B),
    redSoft = Color(0xFF3A1D1D)
)

val LightSahlPalette = SahlPalette(
    dark = false,
    bg = Color(0xFFF7F5EE),          // Classic Sahl warm parchment
    surface = Color(0xFFFFFFFF),     // Crisp white cards
    surfaceAlt = Color(0xFFF9F7F2),  // Elevated warm surface
    ink = Color(0xFF1B2A26),         // Deep charcoal-emerald ink
    muted = Color(0xFF5E6B66),       // Secondary ink
    subtle = Color(0xFF7B8983),      // Tertiary subtle ink
    ring = Color(0xFFDDD8CC),        // Crisp warm divider/border
    green = Color(0xFF0B5D4B),       // Primary emerald
    greenSoft = Color(0xFFE2F2EA),   // Soft emerald tint
    switchOff = Color(0xFFD5DCD9),   // Light off-switch track
    gold = Color(0xFFD4AF37),        // Classic Sahl gold (micro-accents only)
    goldWhisper = Color(0xFF94700D), // Legible gold whisper on light surfaces
    goldSoft = Color(0xFFFFF4D6),    // Soft gold tint
    banner = Color(0xFF18221F),      // High-contrast snackbar banner
    bannerInk = Color(0xFFEDEBE4),
    orange = Color(0xFFB5621A),
    blue = Color(0xFF3A6CB5),
    red = Color(0xFFB23A3A),
    redSoft = Color(0xFFF8E3E3)
)

val LocalSahlPalette = staticCompositionLocalOf { DarkSahlPalette }

@Composable
@ReadOnlyComposable
fun NoteColor.surfaceColor(): Color =
    if (LocalSahlPalette.current.dark) Color(backgroundHex) else Color(lightBackgroundHex)

@Composable
@ReadOnlyComposable
fun NoteColor.borderColor(): Color =
    if (LocalSahlPalette.current.dark) Color(borderHex) else Color(lightBorderHex)

fun NoteColor.swatchColor(): Color = Color(swatchHex)

private val SahlNotesDarkColorScheme = darkColorScheme(
    primary = DarkSahlPalette.green,
    onPrimary = Color.White,
    primaryContainer = DarkSahlPalette.greenSoft,
    onPrimaryContainer = DarkSahlPalette.green,
    secondary = DarkSahlPalette.gold,
    onSecondary = DarkSahlPalette.bg,
    secondaryContainer = DarkSahlPalette.goldSoft,
    onSecondaryContainer = DarkSahlPalette.gold,
    background = DarkSahlPalette.bg,
    onBackground = DarkSahlPalette.ink,
    surface = DarkSahlPalette.surface,
    onSurface = DarkSahlPalette.ink,
    surfaceVariant = DarkSahlPalette.surfaceAlt,
    onSurfaceVariant = DarkSahlPalette.muted,
    outline = DarkSahlPalette.ring,
    outlineVariant = Color(0xFF232E2A),
    error = DarkSahlPalette.red,
    onError = Color.White
)

private val SahlNotesLightColorScheme = lightColorScheme(
    primary = LightSahlPalette.green,
    onPrimary = Color.White,
    primaryContainer = LightSahlPalette.greenSoft,
    onPrimaryContainer = LightSahlPalette.green,
    secondary = LightSahlPalette.gold,
    onSecondary = Color.White,
    secondaryContainer = LightSahlPalette.goldSoft,
    onSecondaryContainer = LightSahlPalette.ink,
    background = LightSahlPalette.bg,
    onBackground = LightSahlPalette.ink,
    surface = LightSahlPalette.surface,
    onSurface = LightSahlPalette.ink,
    surfaceVariant = LightSahlPalette.surfaceAlt,
    onSurfaceVariant = LightSahlPalette.muted,
    outline = LightSahlPalette.ring,
    outlineVariant = Color(0xFFE8E3D8),
    error = LightSahlPalette.red,
    onError = Color.White
)

fun buildSahlTypography(fontFamily: FontFamily): Typography = Typography(
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun SahlNotesTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }
    val palette = if (isDark) DarkSahlPalette else LightSahlPalette
    val colorScheme = if (isDark) SahlNotesDarkColorScheme else SahlNotesLightColorScheme
    val context = LocalContext.current
    val fontFamily = remember(context) { ThmanyahFonts.fontFamily(context) }
    val typography = remember(fontFamily) { buildSahlTypography(fontFamily) }

    CompositionLocalProvider(LocalSahlPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
