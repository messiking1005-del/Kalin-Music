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

// Tipografía geométrica redondeada y limpia idéntica al estilo de la imagen de referencia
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

// Paleta exacta extraída de la imagen de referencia (turquesa océano brillante + vidrio esmerilado + anillo neón púrpura/cian)
val AquaDeepTop = Color(0xFF0E6C7A)
val AquaBrightGlow = Color(0xFF15D8D6)
val AquaMidTeal = Color(0xFF1198A6)
val AquaOceanBottom = Color(0xFF094552)
val AquaAbyss = Color(0xFF052B34)

// Superficies tipo vidrio esmerilado sobre fondo turquesa
val FrostedGlass = Color(0x36043A46)
val FrostedGlassHigh = Color(0x4D074A59)
val FrostedGlassPill = Color(0x420A4D5C)
val FrostedBorder = Color(0x52B7F7FA)
val FrostedBorderSubtle = Color(0x2E9CF2F8)

// Acentos brillantes y neón púrpura/cian del botón central de reproducción
val ElectricCyan = Color(0xFF22E5E2)
val NeonAqua = Color(0xFF7CF7F6)
val CobaltNeon = Color(0xFF7C3AED)
val DeepCobalt = Color(0xFF0B5868)
val NeonPurple = Color(0xFFA855F7)
val NeonPurpleGlow = Color(0xFFC084FC)
val NeonRingCyan = Color(0xFF22D3EE)
val PlayerCoreNavy = Color(0xFF081427)

// Textos y bordes nítidos con contraste alto
val ChromeSilver = Color(0xFFFFFFFF)
val SteelSilver = Color(0xFFD5F3F7)
val MutedAquaText = Color(0xFFAADFE6)
val NeonBorder = FrostedBorder
val SubtleBorder = FrostedBorderSubtle
val SuccessMint = Color(0xFF5EEAD4)
val RoseLike = Color(0xFF7CF7F6)
val SubtleBlackEdge = Color(0xDE031D24)

val NeonTextGlow = Shadow(
    color = Color(0x8002222A),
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
            color = Color(0x6602222A),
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

@Composable
fun KalinMusicTheme(
    themeMode: ThemeMode = ThemeMode.OBSIDIAN,
    accentColor: Color = ElectricCyan,
    content: @Composable () -> Unit,
) {
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 500),
        label = "accent_anim",
    )

    val isDarker = themeMode == ThemeMode.PURE_BLACK
    val colorScheme = darkColorScheme(
        primary = animatedAccent,
        onPrimary = Color(0xFF03232B),
        primaryContainer = if (isDarker) Color(0x66063440) else Color(0x55128E9C),
        onPrimaryContainer = ChromeSilver,
        secondary = NeonAqua,
        onSecondary = AquaAbyss,
        secondaryContainer = if (isDarker) Color(0x4D052D38) else FrostedGlassHigh,
        onSecondaryContainer = ChromeSilver,
        tertiary = NeonPurple,
        onTertiary = ChromeSilver,
        background = Color.Transparent,
        onBackground = ChromeSilver,
        surface = if (isDarker) Color(0xCC062831) else Color(0xCC0A5564),
        onSurface = ChromeSilver,
        surfaceVariant = if (isDarker) Color(0x5904252E) else FrostedGlass,
        onSurfaceVariant = SteelSilver,
        surfaceContainerLowest = Color(0xFF052B34),
        surfaceContainerLow = Color(0x66073E4B),
        surfaceContainer = if (isDarker) Color(0x77052D37) else FrostedGlassHigh,
        surfaceContainerHigh = Color(0x660C6172),
        surfaceContainerHighest = Color(0x8810778B),
        outline = FrostedBorder,
        outlineVariant = FrostedBorderSubtle,
        error = Color(0xFFFDA4AF),
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KalinTypography,
        shapes = KalinShapes,
        content = content,
    )
}
