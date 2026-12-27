package com.kalin.music.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalin.music.R
import com.kalin.music.data.db.ThemeMode

// Display typography matching the metallic chrome/neon geometric vibe of Kalin Music 503
val OrbitronDisplay = FontFamily(
    Font(R.font.orbitron, FontWeight.Normal),
    Font(R.font.orbitron, FontWeight.Medium),
    Font(R.font.orbitron, FontWeight.SemiBold),
    Font(R.font.orbitron, FontWeight.Bold),
)

// Clean sharp futuristic sans for body & UI elements
val Exo2Body = FontFamily(
    Font(R.font.exo_2, FontWeight.Normal),
    Font(R.font.exo_2, FontWeight.Medium),
    Font(R.font.exo_2, FontWeight.SemiBold),
    Font(R.font.exo_2, FontWeight.Bold),
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold),
)

// Palette sampled directly from the Kalin Music 503 neon emblem
val CarbonNavyBg = Color(0xFF030615)
val DeepNavySurface = Color(0xFF070F26)
val RoyalNavyCard = Color(0xFF0B183B)
val RoyalNavyCardHigh = Color(0xFF102454)
val ElectricCyan = Color(0xFF159DEE)
val NeonAqua = Color(0xFF3CC1E7)
val CobaltNeon = Color(0xFF0D62E4)
val DeepCobalt = Color(0xFF04249B)
val ChromeSilver = Color(0xFFE3E8F1)
val SteelSilver = Color(0xFF9EB3CF)
val NeonBorder = Color(0x383CC1E7)
val SubtleBorder = Color(0x22159DEE)
val SuccessMint = Color(0xFF2DD4BF)
val RoseLike = Color(0xFF3CC1E7)
val SubtleBlackEdge = Color(0xE6000000)

// Ambient glow shadow helper applied softly to key labels & titles
val NeonTextGlow = Shadow(
    color = ElectricCyan.copy(alpha = 0.55f),
    offset = Offset.Zero,
    blurRadius = 10f,
)

val KalinTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = OrbitronDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        letterSpacing = 1.2.sp,
        shadow = NeonTextGlow,
    ),
    headlineLarge = TextStyle(
        fontFamily = OrbitronDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.8.sp,
        shadow = NeonTextGlow,
    ),
    headlineMedium = TextStyle(
        fontFamily = OrbitronDisplay,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.5.sp,
        shadow = NeonTextGlow,
    ),
    titleLarge = TextStyle(
        fontFamily = OrbitronDisplay,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.4.sp,
        shadow = Shadow(
            color = ElectricCyan.copy(alpha = 0.35f),
            offset = Offset.Zero,
            blurRadius = 7f,
        ),
    ),
    titleMedium = TextStyle(
        fontFamily = Exo2Body,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Exo2Body,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Exo2Body,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = Exo2Body,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.3.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.6.sp,
    ),
)

val KalinShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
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
        animationSpec = tween(durationMillis = 450),
        label = "accent_anim",
    )
    val context = LocalContext.current
    val useDark = when (themeMode) {
        ThemeMode.OBSIDIAN, ThemeMode.PURE_BLACK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        themeMode == ThemeMode.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context).copy(primary = animatedAccent)
            else dynamicLightColorScheme(context).copy(primary = animatedAccent)
        }
        useDark -> {
            val bg = if (themeMode == ThemeMode.PURE_BLACK) Color.Black else CarbonNavyBg
            val surf = if (themeMode == ThemeMode.PURE_BLACK) Color(0xFF040814) else DeepNavySurface
            val card = if (themeMode == ThemeMode.PURE_BLACK) Color(0xFF081024) else RoyalNavyCard
            val cardHigh = if (themeMode == ThemeMode.PURE_BLACK) Color(0xFF0D1B3B) else RoyalNavyCardHigh
            darkColorScheme(
                primary = animatedAccent,
                onPrimary = Color(0xFF020712),
                primaryContainer = animatedAccent.copy(alpha = 0.20f),
                onPrimaryContainer = NeonAqua,
                secondary = NeonAqua,
                onSecondary = CarbonNavyBg,
                secondaryContainer = cardHigh,
                onSecondaryContainer = ChromeSilver,
                tertiary = CobaltNeon,
                onTertiary = Color.White,
                background = bg,
                onBackground = ChromeSilver,
                surface = surf,
                onSurface = ChromeSilver,
                surfaceVariant = card,
                onSurfaceVariant = SteelSilver,
                surfaceContainerLowest = bg,
                surfaceContainerLow = surf,
                surfaceContainer = card,
                surfaceContainerHigh = cardHigh,
                surfaceContainerHighest = Color(0xFF132D6B),
                outline = NeonBorder,
                outlineVariant = SubtleBorder,
            )
        }
        else -> lightColorScheme(
            primary = CobaltNeon,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD6EFFF),
            onPrimaryContainer = DeepCobalt,
            secondary = ElectricCyan,
            background = Color(0xFFF0F6FC),
            onBackground = Color(0xFF061124),
            surface = Color.White,
            onSurface = Color(0xFF061124),
            surfaceVariant = Color(0xFFDCEBF8),
            onSurfaceVariant = Color(0xFF3E536C),
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KalinTypography,
        shapes = KalinShapes,
        content = content,
    )
}
