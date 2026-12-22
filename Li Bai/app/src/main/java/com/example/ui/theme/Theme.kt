package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class LiBaiColors(
    val isDark: Boolean,
    val bambooBackground: Color,
    val agedXuanSurface: Color,
    val ivoryXuanCard: Color,
    val borderHairline: Color,
    val pineSootInk: Color,
    val dilutedInk: Color,
    val mutedWash: Color,
    val cinnabarSeal: Color,
    val celadonJade: Color,
    val mineralIndigo: Color,
    val ochreGold: Color,
    val plumInk: Color,
    val tone1: Color,
    val tone2: Color,
    val tone3: Color,
    val tone4: Color,
    val tone5: Color
)

private val LightLiBaiColors = LiBaiColors(
    isDark = false,
    bambooBackground = BambooBackground,
    agedXuanSurface = AgedXuanSurface,
    ivoryXuanCard = IvoryXuanCard,
    borderHairline = XuanBorder,
    pineSootInk = PineSootInk,
    dilutedInk = DilutedInk,
    mutedWash = MutedWash,
    cinnabarSeal = CinnabarSeal,
    celadonJade = CeladonJade,
    mineralIndigo = MineralIndigo,
    ochreGold = OchreGold,
    plumInk = PlumInk,
    tone1 = Tone1Light,
    tone2 = Tone2Light,
    tone3 = Tone3Light,
    tone4 = Tone4Light,
    tone5 = Tone5Light
)

private val DarkLiBaiColors = LiBaiColors(
    isDark = true,
    bambooBackground = InkstoneBackground,
    agedXuanSurface = InkstoneSurface,
    ivoryXuanCard = InkstoneCard,
    borderHairline = InkstoneBorder,
    pineSootInk = WarmScrollInk,
    dilutedInk = WarmScrollMuted,
    mutedWash = WarmScrollWash,
    cinnabarSeal = CinnabarSealDark,
    celadonJade = CeladonJadeDark,
    mineralIndigo = MineralIndigoDark,
    ochreGold = OchreGoldDark,
    plumInk = PlumInkDark,
    tone1 = Tone1Dark,
    tone2 = Tone2Dark,
    tone3 = Tone3Dark,
    tone4 = Tone4Dark,
    tone5 = Tone5Dark
)

private val LightColorScheme = lightColorScheme(
    primary = CinnabarSeal,
    onPrimary = IvoryXuanCard,
    primaryContainer = Color(0xFFF2D8D3),
    onPrimaryContainer = Color(0xFF5C1913),
    secondary = CeladonJade,
    onSecondary = IvoryXuanCard,
    secondaryContainer = Color(0xFFD6E5DC),
    onSecondaryContainer = Color(0xFF1A3625),
    tertiary = MineralIndigo,
    onTertiary = IvoryXuanCard,
    tertiaryContainer = Color(0xFFD7E1EA),
    onTertiaryContainer = Color(0xFF1A2D3E),
    background = BambooBackground,
    onBackground = PineSootInk,
    surface = AgedXuanSurface,
    onSurface = PineSootInk,
    surfaceVariant = IvoryXuanCard,
    onSurfaceVariant = DilutedInk,
    outline = XuanBorder,
    outlineVariant = Color(0xFFE0D4BC),
    error = CinnabarSeal,
    onError = IvoryXuanCard
)

private val DarkColorScheme = darkColorScheme(
    primary = CinnabarSealDark,
    onPrimary = Color(0xFF1C1915),
    primaryContainer = Color(0xFF58221C),
    onPrimaryContainer = Color(0xFFF5D0CB),
    secondary = CeladonJadeDark,
    onSecondary = Color(0xFF142119),
    secondaryContainer = Color(0xFF274231),
    onSecondaryContainer = Color(0xFFCDE5D6),
    tertiary = MineralIndigoDark,
    onTertiary = Color(0xFF131D26),
    tertiaryContainer = Color(0xFF24394B),
    onTertiaryContainer = Color(0xFFD0E1F0),
    background = InkstoneBackground,
    onBackground = WarmScrollInk,
    surface = InkstoneSurface,
    onSurface = WarmScrollInk,
    surfaceVariant = InkstoneCard,
    onSurfaceVariant = WarmScrollMuted,
    outline = InkstoneBorder,
    outlineVariant = Color(0xFF383128),
    error = CinnabarSealDark,
    onError = Color(0xFF1C1915)
)

val LiBaiShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val LocalLiBaiColors = staticCompositionLocalOf { LightLiBaiColors }

object LiBaiTheme {
    val colors: LiBaiColors
        @Composable get() = LocalLiBaiColors.current
}

@Composable
fun LiBaiTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val customColors = if (darkTheme) DarkLiBaiColors else LightLiBaiColors
    val m3Scheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalLiBaiColors provides customColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = LiBaiTypography,
            shapes = LiBaiShapes,
            content = content
        )
    }
}
