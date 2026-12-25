package com.sahl.notes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sahl.notes.data.NoteColor

// Core SahlNotes palette
val EmeraldBackground = Color(0xFF091E18)
val EmeraldSurface = Color(0xFF0E2A22)
val EmeraldSurfaceElevated = Color(0xFF13362C)
val EmeraldChip = Color(0xFF173D32)
val EmeraldBorder = Color(0xFF1E4D3E)
val GoldAccent = Color(0xFFE5BC54)
val GoldAccentDim = Color(0x33E5BC54)
val MintConfirm = Color(0xFF1FD199)
val MintConfirmDim = Color(0x2E1FD199)
val TextPrimary = Color(0xFFF3F8F5)
val TextSecondary = Color(0xFFA7C2B7)
val TextMuted = Color(0xFF78988C)
val DangerRed = Color(0xFFE05A5A)

fun NoteColor.surfaceColor(): Color = Color(backgroundHex)
fun NoteColor.borderColor(): Color = Color(borderHex)
fun NoteColor.swatchColor(): Color = Color(swatchHex)

private val SahlNotesColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = EmeraldBackground,
    primaryContainer = GoldAccentDim,
    onPrimaryContainer = GoldAccent,
    secondary = MintConfirm,
    onSecondary = EmeraldBackground,
    secondaryContainer = EmeraldChip,
    onSecondaryContainer = TextPrimary,
    background = EmeraldBackground,
    onBackground = TextPrimary,
    surface = EmeraldSurface,
    onSurface = TextPrimary,
    surfaceVariant = EmeraldSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = EmeraldBorder,
    outlineVariant = Color(0xFF173A2F),
    error = DangerRed,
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
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val fontFamily = remember(context) { ThmanyahFonts.fontFamily(context) }
    val typography = remember(fontFamily) { buildSahlTypography(fontFamily) }
    MaterialTheme(
        colorScheme = SahlNotesColorScheme,
        typography = typography,
        content = content
    )
}
