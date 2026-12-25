package com.sahl.notes.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Brand constants (fixed across themes, matching SahlAdhan & SahlTasks classic SahlOS palette)
val EmeraldBrand = Color(0xFF0B5D4B)          // Light primary emerald
val EmeraldDeep = Color(0xFF0A2A23)           // Canonical Sahl emerald dark (drawer header)
val PrimaryFill: Color                        // Primary CTA / FAB / Save button fill
    @Composable @ReadOnlyComposable get() = LocalSahlPalette.current.green
val PrimaryInk = Color.White                  // Crisp white text/icon on emerald primary fills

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
