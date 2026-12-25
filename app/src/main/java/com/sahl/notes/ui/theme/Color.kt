package com.sahl.notes.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Brand constants (fixed across themes, matching SahlTasks/SahlUi.kt)
val EmeraldBrand = Color(0xFF0B5D4B)          // SahlUi.EMERALD
val EmeraldDeep = Color(0xFF073D32)           // SahlUi.EMERALD_DEEP (drawer header)
val GoldButtonFill = Color(0xFFD4AF37)        // SahlUi.GOLD (always crisp gold for primary pills)
val GoldButtonInk = Color(0xFF0E1513)         // High-contrast ink on gold pill buttons

// Dynamic Light/Dark palette tokens matching SahlTasks/SahlUi.kt Palette(dark)
val EmeraldAccent: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.green

val EmeraldSoft: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.greenSoft

val EmeraldBackground: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.bg

val EmeraldSurface: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.surface

val EmeraldSurfaceElevated: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.surfaceAlt

val EmeraldChip: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.greenSoft

val EmeraldBanner: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.banner

val EmeraldBorder: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.ring

val GoldAccent: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.gold

val GoldWhisper: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.goldWhisper

val GoldAccentDim: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.goldSoft

val MintConfirm: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.green

val MintConfirmDim: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.greenSoft

val TextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.ink

val TextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.muted

val TextMuted: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.subtle

val DangerRed: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.red

val DangerRedSoft: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.redSoft

val OrangeAccent: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.orange

val BlueAccent: Color
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.blue
