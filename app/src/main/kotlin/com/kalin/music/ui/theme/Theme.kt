package com.kalin.music.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalin.music.R
import com.kalin.music.data.db.ThemeMode

// Tipografía geométrica redondeada y limpia
val KalinDisplayFont = FontFamily(
    Font(R.font.poppins, FontWeight.Normal),
    Font(R.font.poppins, FontWeight.Medium),
    Font(R.font.poppins, FontWeight.SemiBold),
    Font(R.font.poppins, FontWeight.Bold),
)

val KalinBodyFont = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
)

val KalinMonoFont = FontFamily(
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
)

// =========================================================================
// PALETA OFICIAL: AQUA NOVA – MIDNIGHT
// Base exclusiva: Midnight Blue (#000C3B), Nova Violet (#B000D8), Aqua Cyan (#00C9C9)
// =========================================================================
val MidnightBlue = Color(0xFF000C3B)       // Oficial
val NovaViolet = Color(0xFFB000D8)         // Oficial
val AquaCyan = Color(0xFF00C9C9)           // Oficial

// Variaciones de luminosidad y profundidad derivadas exclusivamente de la paleta oficial
val MidnightLyricsBase = Color(0xFF000519) // Base oscura exclusiva de Letras (Modo Midnight)
val MidnightDeep = Color(0xFF000723)
val MidnightIndigo = Color(0xFF0C0A42)     // Matiz sutil entre #000C3B y #B000D8
val MidnightLift = Color(0xFF041452)
val NovaVioletSoft = Color(0xFFD05CEB)     // Luz especular derivada de #B000D8
val NovaVioletDeep = Color(0xFF3E0054)     // Sombra translúcida derivada de #B000D8
val AquaCyanSoft = Color(0xFF66E6E6)       // Luz especular derivada de #00C9C9
val AquaCyanDeep = Color(0xFF004F5C)       // Sombra translúcida derivada de #00C9C9

// Alias semánticos compatibles con todos los componentes existentes
val AquaDeepTop = MidnightBlue
val AquaBrightGlow = AquaCyan
val AquaMidTeal = AquaCyanDeep
val AquaOceanBottom = MidnightDeep
val AquaAbyss = MidnightLyricsBase

// Superficies Liquid Glass translúcidas con bordes suaves y reflejos discretos
val FrostedGlass = Color(0x52000C3B)
val FrostedGlassHigh = Color(0x70021046)
val FrostedGlassPill = Color(0x8000092D)
val FrostedGlassMenu = Color(0xEE000A30)
val FrostedBorder = Color(0x4A66E6E6)
val FrostedBorderSubtle = Color(0x2EB000D8)

// Acentos luminosos sutiles derivados de #00C9C9 y #B000D8
val ElectricCyan = AquaCyan
val NeonAqua = AquaCyanSoft
val CobaltNeon = NovaViolet
val DeepCobalt = MidnightLift
val NeonPurple = NovaViolet
val NeonPurpleGlow = NovaVioletSoft
val NeonRingCyan = AquaCyan
val PlayerCoreNavy = MidnightLyricsBase

// Textos con contraste alto y elegante
val ChromeSilver = Color(0xFFFFFFFF)
val SteelSilver = Color(0xFFD4E2EE)
val MutedAquaText = Color(0xFF9FBCCE)
val NeonBorder = FrostedBorder
val SubtleBorder = FrostedBorderSubtle
val SuccessMint = AquaCyanSoft
val RoseLike = AquaCyanSoft
val SubtleBlackEdge = Color(0xBA000519)

val LiquidGlassBorderBrush: Brush = Brush.linearGradient(
    colors = listOf(
        AquaCyanSoft.copy(alpha = 0.42f),
        Color.White.copy(alpha = 0.22f),
        NovaVioletSoft.copy(alpha = 0.30f),
    ),
)

val LiquidGlassHighlightBrush: Brush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.09f),
        Color.Transparent,
    ),
)

val NeonTextGlow = Shadow(
    color = Color(0x99000519),
    offset = Offset(0f, 1.5f),
    blurRadius = 8f,
)

val KalinTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = KalinDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.2.sp,
        shadow = NeonTextGlow,
    ),
    headlineLarge = TextStyle(
        fontFamily = KalinDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.15.sp,
        shadow = NeonTextGlow,
    ),
    headlineMedium = TextStyle(
        fontFamily = KalinDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.1.sp,
        shadow = NeonTextGlow,
    ),
    titleLarge = TextStyle(
        fontFamily = KalinDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp,
        shadow = Shadow(
            color = Color(0x80000519),
            offset = Offset(0f, 1f),
            blurRadius = 5f,
        ),
    ),
    titleMedium = TextStyle(
        fontFamily = KalinDisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.05.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = KalinBodyFont,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = KalinBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = KalinDisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = KalinMonoFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.25.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = KalinMonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.3.sp,
    ),
)

val KalinShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

// =========================================================================
// TEMA: NEBULA PULSE (Abyss #014E6A · Nebula #28AFCB · Pulse #FF3D8E)
// =========================================================================
val NebulaAbyss = Color(0xFF014E6A)
val NebulaCyan = Color(0xFF28AFCB)
val NebulaPulse = Color(0xFFFF3D8E)
val NebulaDeepBase = Color(0xFF001C28)
val NebulaIndigo = Color(0xFF062C42)
val NebulaCyanSoft = Color(0xFF7AD4E7)
val NebulaPulseSoft = Color(0xFFFF82B6)

// =========================================================================
// TEMA: CRIMSON SLATE (Greige #C6B9AE · Slate Gray #6B6B6B · Crimson Red #B3242A)
// =========================================================================
val CrimsonGreige = Color(0xFFC6B9AE)
val CrimsonSlateGray = Color(0xFF6B6B6B)
val CrimsonRed = Color(0xFFB3242A)
val CrimsonDeepBase = Color(0xFF1A1819)
val CrimsonMidBase = Color(0xFF2D2A2B)
val CrimsonGreigeSoft = Color(0xFFE1D7CF)
val CrimsonRedSoft = Color(0xFFDF5A60)

data class ThemePaletteSpec(
    val baseColor: Color,
    val deepBaseColor: Color,
    val midColor: Color,
    val accentA: Color,
    val accentB: Color,
    val softA: Color,
    val softB: Color,
    val deepA: Color,
    val deepB: Color,
    val surfaceColor: Color,
    val borderColor: Color,
    val isDarker: Boolean,
)

fun themePaletteFor(themeMode: ThemeMode): ThemePaletteSpec = when (themeMode) {
    ThemeMode.NEBULA_PULSE -> ThemePaletteSpec(
        baseColor = NebulaAbyss,
        deepBaseColor = NebulaDeepBase,
        midColor = NebulaIndigo,
        accentA = NebulaPulse,
        accentB = NebulaCyan,
        softA = NebulaPulseSoft,
        softB = NebulaCyanSoft,
        deepA = Color(0xFF4F0E32),
        deepB = Color(0xFF01364A),
        surfaceColor = Color(0xCC013144),
        borderColor = Color(0x5A28AFCB),
        isDarker = false,
    )
    ThemeMode.CRIMSON_SLATE -> ThemePaletteSpec(
        baseColor = CrimsonMidBase,
        deepBaseColor = CrimsonDeepBase,
        midColor = Color(0xFF433F3E),
        accentA = CrimsonRed,
        accentB = CrimsonGreige,
        softA = CrimsonRedSoft,
        softB = CrimsonGreigeSoft,
        deepA = Color(0xFF4D1013),
        deepB = Color(0xFF4F4944),
        surfaceColor = Color(0xCC242122),
        borderColor = Color(0x5AC6B9AE),
        isDarker = false,
    )
    ThemeMode.PURE_BLACK -> ThemePaletteSpec(
        baseColor = MidnightDeep,
        deepBaseColor = MidnightLyricsBase,
        midColor = MidnightBlue,
        accentA = NovaViolet,
        accentB = AquaCyan,
        softA = NovaVioletSoft,
        softB = AquaCyanSoft,
        deepA = NovaVioletDeep,
        deepB = AquaCyanDeep,
        surfaceColor = Color(0xCC000519),
        borderColor = FrostedBorder,
        isDarker = true,
    )
    ThemeMode.OBSIDIAN, ThemeMode.SYSTEM -> ThemePaletteSpec(
        baseColor = MidnightBlue,
        deepBaseColor = MidnightLyricsBase,
        midColor = MidnightIndigo,
        accentA = NovaViolet,
        accentB = AquaCyan,
        softA = NovaVioletSoft,
        softB = AquaCyanSoft,
        deepA = NovaVioletDeep,
        deepB = AquaCyanDeep,
        surfaceColor = Color(0xCC000C3B),
        borderColor = FrostedBorder,
        isDarker = false,
    )
}

@Composable
fun KalinMusicTheme(
    themeMode: ThemeMode = ThemeMode.OBSIDIAN,
    accentColor: Color = AquaCyan,
    content: @Composable () -> Unit,
) {
    val paletteSpec = themePaletteFor(themeMode)
    val effectiveTargetAccent = if (accentColor == AquaCyan && (themeMode == ThemeMode.NEBULA_PULSE || themeMode == ThemeMode.CRIMSON_SLATE)) {
        paletteSpec.accentB
    } else accentColor

    val animatedAccent by animateColorAsState(
        targetValue = effectiveTargetAccent,
        animationSpec = tween(durationMillis = 700),
        label = "accent_anim",
    )

    val isDarker = paletteSpec.isDarker
    val colorScheme = darkColorScheme(
        primary = animatedAccent,
        onPrimary = paletteSpec.deepBaseColor,
        primaryContainer = paletteSpec.deepB.copy(alpha = 0.62f),
        onPrimaryContainer = ChromeSilver,
        secondary = paletteSpec.softB,
        onSecondary = paletteSpec.deepBaseColor,
        secondaryContainer = if (isDarker) Color(0x52000723) else paletteSpec.baseColor.copy(alpha = 0.56f),
        onSecondaryContainer = ChromeSilver,
        tertiary = paletteSpec.accentA,
        onTertiary = ChromeSilver,
        background = Color.Transparent,
        onBackground = ChromeSilver,
        surface = paletteSpec.surfaceColor,
        onSurface = ChromeSilver,
        surfaceVariant = paletteSpec.baseColor.copy(alpha = 0.42f),
        onSurfaceVariant = SteelSilver,
        surfaceContainerLowest = paletteSpec.deepBaseColor,
        surfaceContainerLow = paletteSpec.deepBaseColor.copy(alpha = 0.68f),
        surfaceContainer = paletteSpec.baseColor.copy(alpha = 0.52f),
        surfaceContainerHigh = paletteSpec.midColor.copy(alpha = 0.56f),
        surfaceContainerHighest = paletteSpec.deepA.copy(alpha = 0.62f),
        outline = paletteSpec.borderColor,
        outlineVariant = paletteSpec.accentA.copy(alpha = 0.24f),
        error = Color(0xFFF49AC1),
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KalinTypography,
        shapes = KalinShapes,
        content = content,
    )
}
