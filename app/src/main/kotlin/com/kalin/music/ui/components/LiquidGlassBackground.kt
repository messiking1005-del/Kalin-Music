package com.kalin.music.ui.components

import android.graphics.Paint as AndroidPaint
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.kalin.music.data.db.ThemeMode
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanDeep
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.LocalArtworkPalette
import com.kalin.music.ui.theme.MidnightBlue
import com.kalin.music.ui.theme.MidnightDeep
import com.kalin.music.ui.theme.MidnightIndigo
import com.kalin.music.ui.theme.MidnightLyricsBase
import com.kalin.music.ui.theme.NovaViolet
import com.kalin.music.ui.theme.NovaVioletDeep
import com.kalin.music.ui.theme.NovaVioletSoft
import com.kalin.music.ui.theme.ThemePaletteSpec
import com.kalin.music.ui.theme.themePaletteFor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modos del sistema de fondos ambientales Liquid Glass.
 * - AMBIENT: AQUA NOVA – MIDNIGHT con efecto prisma líquido sedoso SIN líneas definidas,
 *   mezclando #000C3B, #B000D8 y #00C9C9 de forma continua.
 * - MIDNIGHT_LYRICS: cambio tenue respecto al fondo principal manteniendo visibles
 *   las ondas líquidas suaves para cuidar la legibilidad de las letras.
 */
enum class LiquidGlassMode {
    AMBIENT,
    MIDNIGHT_LYRICS,
}

/**
 * Mantenida por compatibilidad con otros módulos.
 * El reloj global withFrameNanos garantiza animaciones fluidas incluso si el sistema
 * o emulador tiene ANIMATOR_DURATION_SCALE = 0.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean = false

private data class AmbientOrbSpec(
    val baseX: Float,
    val baseY: Float,
    val driftX: Float,
    val driftY: Float,
    val freqX: Int,
    val freqY: Int,
    val phase: Float,
    val radiusFactor: Float,
    val isCyan: Boolean,
    val alpha: Float,
)

private data class AmbientParticleSpec(
    val baseX: Float,
    val offsetProgress: Float,
    val driftX: Float,
    val phase: Float,
    val radiusDp: Float,
    val isCyan: Boolean,
    val alpha: Float,
)

private val ambientOrbs = listOf(
    AmbientOrbSpec(0.20f, 0.24f, 0.14f, 0.10f, 1, 1, 0.3f, 0.62f, isCyan = false, alpha = 0.18f),
    AmbientOrbSpec(0.82f, 0.36f, 0.13f, 0.11f, 1, 2, 1.9f, 0.58f, isCyan = true, alpha = 0.18f),
    AmbientOrbSpec(0.24f, 0.78f, 0.14f, 0.09f, 2, 1, 3.4f, 0.64f, isCyan = true, alpha = 0.15f),
    AmbientOrbSpec(0.76f, 0.80f, 0.12f, 0.10f, 1, 1, 4.7f, 0.54f, isCyan = false, alpha = 0.14f),
)

private val ambientParticles = listOf(
    AmbientParticleSpec(0.14f, 0.06f, 0.040f, 0.2f, 2.5f, isCyan = true, alpha = 0.32f),
    AmbientParticleSpec(0.30f, 0.24f, 0.044f, 1.4f, 2.1f, isCyan = false, alpha = 0.28f),
    AmbientParticleSpec(0.47f, 0.43f, 0.036f, 2.6f, 2.7f, isCyan = true, alpha = 0.26f),
    AmbientParticleSpec(0.65f, 0.60f, 0.042f, 3.8f, 2.0f, isCyan = false, alpha = 0.27f),
    AmbientParticleSpec(0.80f, 0.74f, 0.038f, 4.5f, 2.8f, isCyan = true, alpha = 0.30f),
    AmbientParticleSpec(0.88f, 0.16f, 0.035f, 5.2f, 2.3f, isCyan = false, alpha = 0.24f),
    AmbientParticleSpec(0.22f, 0.86f, 0.038f, 0.9f, 2.4f, isCyan = false, alpha = 0.26f),
    AmbientParticleSpec(0.68f, 0.31f, 0.041f, 2.1f, 2.2f, isCyan = true, alpha = 0.26f),
)

/**
 * Shader AGSL (Android 13+) de prisma líquido orgánico SIN líneas ni bordes duros.
 * Usa deformación de dominio continua (domain warping) exclusivamente con
 * Midnight Blue (#000C3B), Nova Violet (#B000D8), Aqua Cyan (#00C9C9) y
 * tono suavemente más profundo en el apartado de letras.
 */
private const val LIQUID_PRISM_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float uGlow;
uniform float uIsLyrics;
uniform float uDarker;
uniform float3 uBase;
uniform float3 uDeep;
uniform float3 uAccentA;
uniform float3 uAccentB;

float2 warp(float2 p, float t) {
    float2 q = p;
    q.x += 0.38 * sin(p.y * 2.1 + t) + 0.18 * cos(p.x * 1.7 - t * 2.0);
    q.y += 0.36 * cos(p.x * 2.0 - t) + 0.17 * sin(p.y * 1.6 + t);
    return q;
}

half4 main(float2 fragCoord) {
    float2 res = max(uResolution, float2(1.0, 1.0));
    float2 uv = (fragCoord - 0.5 * res) / min(res.x, res.y);
    float t = uTime;

    float2 p = uv * 1.30;
    float2 q = warp(p, t);
    float2 r = warp(q * 0.92 + float2(0.46 * sin(t), 0.36 * cos(t)), -t);
    float2 s = warp(r * 0.85 + float2(0.30 * cos(t), -0.34 * sin(t)), t);

    float foldA = 0.5 + 0.5 * sin(q.x * 1.85 + r.y * 1.55 + t);
    float foldB = 0.5 + 0.5 * cos(r.x * 1.65 - s.y * 1.75 - t);
    float sheen = 0.5 + 0.5 * sin(s.x * 2.15 + q.y * 1.90 + r.x * 0.80);

    float violetFlow = smoothstep(0.16, 0.92, foldA);
    float cyanFlow = smoothstep(0.18, 0.94, foldB);
    float pearl = pow(smoothstep(0.28, 0.97, sheen), 2.0);

    float3 midnight = uBase;
    float3 lyricsBase = uDeep;
    float3 novaViolet = uAccentA;
    float3 aquaCyan = uAccentB;
    float3 softCyan = mix(uAccentB, float3(1.0, 1.0, 1.0), 0.36);
    float3 softViolet = mix(uAccentA, float3(1.0, 1.0, 1.0), 0.36);

    float intensity = (0.48 + 0.52 * uGlow) * mix(1.0, 0.76, uDarker);

    float3 col = mix(midnight, lyricsBase, 0.38 + 0.34 * uDarker);
    col = mix(col, novaViolet * 0.88, violetFlow * 0.58 * intensity);
    col = mix(col, aquaCyan * 0.88, cyanFlow * 0.54 * intensity);

    float3 pearlTint = mix(softViolet, softCyan, foldB);
    col += pearlTint * pearl * (0.28 * intensity) * (0.34 + 0.66 * max(violetFlow, cyanFlow));

    float vig = smoothstep(1.70, 0.20, length(uv));
    col = mix(lyricsBase, col, 0.58 + 0.42 * vig);

    if (uIsLyrics > 0.5) {
        // Modo Letras (LYRIC FLOW CINEMATIC): azul medianoche profundo con ondas suaves y violeta muy discreto.
        float lyricsDim = 0.58;
        float3 subtleMid = mix(midnight, lyricsBase, 0.72);
        float3 darkCol = subtleMid;
        darkCol = mix(darkCol, aquaCyan * 0.62, cyanFlow * 0.36 * intensity * lyricsDim);
        darkCol = mix(darkCol, novaViolet * 0.52, violetFlow * 0.24 * intensity * lyricsDim);
        darkCol += pearlTint * pearl * (0.11 * intensity * lyricsDim) * (0.32 + 0.68 * cyanFlow);
        float lyricsVig = smoothstep(1.68, 0.16, length(uv));
        col = mix(lyricsBase, darkCol, 0.66 + 0.34 * lyricsVig);
    }

    return half4(clamp(col, 0.0, 1.0), 1.0);
}
"""

/**
 * Fondo ambiental Liquid Glass estilo prisma líquido sedoso SIN líneas definidas.
 * Impulsado por el reloj global withFrameNanos (LocalAmbientClock) en un ciclo fluido
 * de 11 segundos: siempre visible, siempre en movimiento, cero saltos.
 */
@Composable
fun LiquidGlassBackground(
    themeMode: ThemeMode,
    mode: LiquidGlassMode = LiquidGlassMode.AMBIENT,
    modifier: Modifier = Modifier,
) {
    val visualStyle = LocalVisualStyle.current
    val meshAlpha by animateFloatAsState(
        targetValue = if (visualStyle == com.kalin.music.data.db.AppVisualStyle.MESH_GLASS_GRAIN) 1f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "visual_style_fade",
    )

    val isLyricsMode = mode == LiquidGlassMode.MIDNIGHT_LYRICS

    Box(modifier = modifier.fillMaxSize()) {
        if (meshAlpha < 0.999f) {
            ClassicLiquidGlassCanvas(
                themeMode = themeMode,
                isLyricsMode = isLyricsMode,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (meshAlpha > 0.001f) {
            MeshGrainBackground(
                themeMode = themeMode,
                isLyricsMode = isLyricsMode,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(meshAlpha),
            )
        }
    }
}

@Composable
private fun ClassicLiquidGlassCanvas(
    themeMode: ThemeMode,
    isLyricsMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val glowStrength = LocalGlowIntensity.current.coerceIn(0.25f, 1f)
    val clock = LocalAmbientClock.current
    val palette = LocalArtworkPalette.current
    val themeSpec = remember(themeMode) { themePaletteFor(themeMode) }

    val isDarker = themeSpec.isDarker

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { createLiquidPrismShader() }.getOrNull()
        } else null
    }
    val nativePaint = remember { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Ciclo fluido de 11 segundos: suficientemente lento para verse elegante,
        // pero claramente vivo desde el primer segundo en pantalla.
        val tSec = clock.value
        val angle = ((tSec % 11f) / 11f) * 2f * PI.toFloat()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
            drawShaderLiquidPrism(
                shader = shader,
                nativePaint = nativePaint,
                w = w,
                h = h,
                angle = angle,
                glowStrength = glowStrength,
                isLyricsMode = isLyricsMode,
                isDarker = isDarker,
                themeSpec = themeSpec,
                accentA = palette.primary,
                accentB = palette.secondary,
            )
        } else {
            if (isLyricsMode) {
                drawSoftMidnightLyricsFallback(
                    w, h, angle, glowStrength, themeSpec,
                    palette.primary, palette.secondary, palette.softPrimary, palette.softSecondary, palette.deepPrimary, palette.deepSecondary
                )
            } else {
                drawSoftLiquidPrismFallback(
                    w, h, angle, glowStrength, isDarker, themeSpec,
                    palette.primary, palette.secondary, palette.softPrimary, palette.softSecondary, palette.deepPrimary, palette.deepSecondary
                )
            }
        }

        // Orbes y partículas luminosas sutiles en constante desplazamiento fuera de Letras
        if (!isLyricsMode) {
            val intensity = (0.48f + 0.52f * glowStrength) * if (isDarker) 0.78f else 1f
            drawSubtleOrbsAndParticles(w, h, angle, intensity, palette.primary, palette.secondary, palette.softPrimary, palette.softSecondary)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidPrismShader(): RuntimeShader =
    RuntimeShader(LIQUID_PRISM_AGSL)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun DrawScope.drawShaderLiquidPrism(
    shader: RuntimeShader,
    nativePaint: AndroidPaint,
    w: Float,
    h: Float,
    angle: Float,
    glowStrength: Float,
    isLyricsMode: Boolean,
    isDarker: Boolean,
    themeSpec: ThemePaletteSpec,
    accentA: Color,
    accentB: Color,
) {
    shader.setFloatUniform("uResolution", w, h)
    shader.setFloatUniform("uTime", angle)
    shader.setFloatUniform("uGlow", glowStrength)
    shader.setFloatUniform("uIsLyrics", if (isLyricsMode) 1f else 0f)
    shader.setFloatUniform("uDarker", if (isDarker) 1f else 0f)
    shader.setFloatUniform("uBase", themeSpec.baseColor.red, themeSpec.baseColor.green, themeSpec.baseColor.blue)
    shader.setFloatUniform("uDeep", themeSpec.deepBaseColor.red, themeSpec.deepBaseColor.green, themeSpec.deepBaseColor.blue)
    shader.setFloatUniform("uAccentA", accentA.red, accentA.green, accentA.blue)
    shader.setFloatUniform("uAccentB", accentB.red, accentB.green, accentB.blue)
    drawIntoCanvas { canvas ->
        nativePaint.shader = shader
        canvas.nativeCanvas.drawRect(0f, 0f, w, h, nativePaint)
    }
}

/**
 * Fallback aterciopelado sin ninguna línea ni trazo para Android 7–12 (API 24–32):
 * elipses suaves y gradientes radiales superpuestos en movimiento fluido continuo.
 */
private fun DrawScope.drawSoftLiquidPrismFallback(
    w: Float,
    h: Float,
    angle: Float,
    glowStrength: Float,
    isDarker: Boolean,
    themeSpec: ThemePaletteSpec,
    accentA: Color,
    accentB: Color,
    softA: Color,
    softB: Color,
    deepA: Color,
    deepB: Color,
) {
    val topBase = if (isDarker) themeSpec.deepBaseColor else themeSpec.baseColor
    val midBase = if (isDarker) themeSpec.deepBaseColor else themeSpec.midColor
    val lowerBase = if (isDarker) themeSpec.deepBaseColor else themeSpec.baseColor

    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to topBase,
                0.38f to midBase,
                0.72f to lowerBase,
                1.0f to themeSpec.deepBaseColor,
            ),
            start = Offset(w * (0.15f + 0.15f * cos(angle)), 0f),
            end = Offset(w * (0.75f + 0.25f * sin(angle)), h),
        ),
    )

    val intensity = (0.48f + 0.52f * glowStrength) * if (isDarker) 0.78f else 1f

    drawSoftLiquidLobe(
        center = Offset(w * (0.20f + 0.22f * sin(angle)), h * (0.22f + 0.12f * cos(angle))),
        width = w * 1.48f,
        height = h * 0.74f,
        rotationDeg = -22f + 16f * sin(angle),
        innerColor = softA.copy(alpha = 0.28f * intensity),
        midColor = accentA.copy(alpha = 0.20f * intensity),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.82f + 0.20f * cos(angle)), h * (0.38f + 0.14f * sin(angle))),
        width = w * 1.52f,
        height = h * 0.70f,
        rotationDeg = 28f + 18f * cos(angle),
        innerColor = softB.copy(alpha = 0.28f * intensity),
        midColor = accentB.copy(alpha = 0.20f * intensity),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.48f + 0.24f * cos(angle + 1.4f)), h * (0.56f + 0.13f * sin(angle))),
        width = w * 1.58f,
        height = h * 0.60f,
        rotationDeg = -14f + 14f * sin(angle * 2f),
        innerColor = accentB.copy(alpha = 0.25f * intensity),
        midColor = deepA.copy(alpha = 0.20f * intensity),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.26f + 0.22f * sin(angle + 2.5f)), h * (0.80f + 0.10f * cos(angle))),
        width = w * 1.46f,
        height = h * 0.64f,
        rotationDeg = 18f - 14f * cos(angle),
        innerColor = accentA.copy(alpha = 0.26f * intensity),
        midColor = deepB.copy(alpha = 0.18f * intensity),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.76f + 0.18f * cos(angle + 3.1f)), h * (0.84f - 0.10f * sin(angle))),
        width = w * 1.40f,
        height = h * 0.56f,
        rotationDeg = -26f + 14f * sin(angle),
        innerColor = softB.copy(alpha = 0.22f * intensity),
        midColor = MidnightBlue.copy(alpha = 0.16f),
    )

    val sheenX = w * (0.5f + 0.45f * sin(angle))
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                softB.copy(alpha = 0.08f * intensity),
                softA.copy(alpha = 0.06f * intensity),
                Color.Transparent,
            ),
            start = Offset(sheenX - w * 0.55f, 0f),
            end = Offset(sheenX + w * 0.55f, h),
        ),
    )
}

/**
 * MODO LETRAS (fallback Android 7–12) sin líneas definidas:
 * mantiene claramente visibles las mismas ondas líquidas suaves en movimiento
 * con un cambio de tono tenue para cuidar la legibilidad.
 */
private fun DrawScope.drawSoftMidnightLyricsFallback(
    w: Float,
    h: Float,
    angle: Float,
    glowStrength: Float,
    themeSpec: ThemePaletteSpec,
    accentA: Color,
    accentB: Color,
    softA: Color,
    softB: Color,
    deepA: Color,
    deepB: Color,
) {
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to themeSpec.deepBaseColor,
                0.42f to themeSpec.deepBaseColor,
                0.78f to themeSpec.baseColor.copy(alpha = 0.85f),
                1.0f to themeSpec.deepBaseColor,
            ),
            start = Offset(w * (0.15f + 0.15f * cos(angle)), 0f),
            end = Offset(w * (0.75f + 0.25f * sin(angle)), h),
        ),
    )

    val subtle = (0.48f + 0.52f * glowStrength) * 0.62f

    drawSoftLiquidLobe(
        center = Offset(w * (0.20f + 0.22f * sin(angle)), h * (0.22f + 0.12f * cos(angle))),
        width = w * 1.48f,
        height = h * 0.74f,
        rotationDeg = -22f + 16f * sin(angle),
        innerColor = softA.copy(alpha = 0.11f * subtle),
        midColor = accentA.copy(alpha = 0.08f * subtle),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.82f + 0.20f * cos(angle)), h * (0.38f + 0.14f * sin(angle))),
        width = w * 1.52f,
        height = h * 0.70f,
        rotationDeg = 28f + 18f * cos(angle),
        innerColor = softB.copy(alpha = 0.20f * subtle),
        midColor = accentB.copy(alpha = 0.14f * subtle),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.48f + 0.24f * cos(angle + 1.4f)), h * (0.56f + 0.13f * sin(angle))),
        width = w * 1.58f,
        height = h * 0.60f,
        rotationDeg = -14f + 14f * sin(angle * 2f),
        innerColor = accentB.copy(alpha = 0.18f * subtle),
        midColor = deepA.copy(alpha = 0.09f * subtle),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.26f + 0.22f * sin(angle + 2.5f)), h * (0.80f + 0.10f * cos(angle))),
        width = w * 1.46f,
        height = h * 0.64f,
        rotationDeg = 18f - 14f * cos(angle),
        innerColor = accentA.copy(alpha = 0.10f * subtle),
        midColor = deepB.copy(alpha = 0.13f * subtle),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.76f + 0.18f * cos(angle + 3.1f)), h * (0.84f - 0.10f * sin(angle))),
        width = w * 1.40f,
        height = h * 0.56f,
        rotationDeg = -26f + 14f * sin(angle),
        innerColor = softB.copy(alpha = 0.14f * subtle),
        midColor = MidnightBlue.copy(alpha = 0.12f),
    )

    val sheenX = w * (0.5f + 0.45f * sin(angle))
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                softB.copy(alpha = 0.05f * subtle),
                softA.copy(alpha = 0.04f * subtle),
                Color.Transparent,
            ),
            start = Offset(sheenX - w * 0.55f, 0f),
            end = Offset(sheenX + w * 0.55f, h),
        ),
    )
}

private fun DrawScope.drawSoftLiquidLobe(
    center: Offset,
    width: Float,
    height: Float,
    rotationDeg: Float,
    innerColor: Color,
    midColor: Color,
) {
    val maxDim = maxOf(width, height)
    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = rotationDeg, pivot = Offset.Zero)
        scale(scaleX = width / maxDim, scaleY = height / maxDim, pivot = Offset.Zero)
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to innerColor,
                    0.42f to midColor,
                    1.0f to Color.Transparent,
                ),
                center = Offset.Zero,
                radius = maxDim / 2f,
            ),
            radius = maxDim / 2f,
            center = Offset.Zero,
        )
    }
}

private fun DrawScope.drawSubtleOrbsAndParticles(
    w: Float,
    h: Float,
    angle: Float,
    intensity: Float,
    accentA: Color,
    accentB: Color,
    softA: Color,
    softB: Color,
) {
    ambientOrbs.forEach { orb ->
        val cx = w * (orb.baseX + orb.driftX * sin(angle * orb.freqX + orb.phase))
        val cy = h * (orb.baseY + orb.driftY * cos(angle * orb.freqY + orb.phase))
        val radius = w * orb.radiusFactor
        val baseColor = if (orb.isCyan) accentB else accentA
        val coreColor = if (orb.isCyan) softB else softA
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to coreColor.copy(alpha = orb.alpha * 0.60f * intensity),
                    0.40f to baseColor.copy(alpha = orb.alpha * 0.30f * intensity),
                    1.0f to Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = radius,
            ),
            center = Offset(cx, cy),
            radius = radius,
        )
    }

    ambientParticles.forEach { pt ->
        val progress = ((angle / (2f * PI.toFloat())) + pt.offsetProgress) % 1f
        val px = w * (pt.baseX + pt.driftX * sin(angle + pt.phase))
        val py = h * (1.04f - progress * 1.12f)
        val fade = sin(progress * PI).toFloat().coerceIn(0f, 1f)
        val a = fade * pt.alpha * intensity
        val color = if (pt.isCyan) softB else softA
        val r = pt.radiusDp.dp.toPx()

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = a), Color.Transparent),
                center = Offset(px, py),
                radius = r * 3.2f,
            ),
            radius = r * 3.2f,
            center = Offset(px, py),
        )
    }
}
