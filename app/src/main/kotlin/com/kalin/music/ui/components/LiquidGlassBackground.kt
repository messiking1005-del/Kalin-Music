package com.kalin.music.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kalin.music.data.db.ThemeMode
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanDeep
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.MidnightBlue
import com.kalin.music.ui.theme.MidnightDeep
import com.kalin.music.ui.theme.MidnightIndigo
import com.kalin.music.ui.theme.MidnightLyricsBase
import com.kalin.music.ui.theme.NovaViolet
import com.kalin.music.ui.theme.NovaVioletDeep
import com.kalin.music.ui.theme.NovaVioletSoft
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modos del sistema de fondos ambientales Liquid Glass.
 * - AMBIENT: AQUA NOVA – MIDNIGHT con efecto prisma líquido sedoso SIN líneas definidas,
 *   mezclando #000C3B, #B000D8 y #00C9C9 de forma continua.
 * - MIDNIGHT_LYRICS: Base notablemente más oscura (#000519) con flujo líquido muy tenue
 *   y sin orbes brillantes detrás del texto para priorizar legibilidad absoluta.
 */
enum class LiquidGlassMode {
    AMBIENT,
    MIDNIGHT_LYRICS,
}

/**
 * Detecta la preferencia del sistema de reducir/desactivar animaciones.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
            scale <= 0.01f
        }.getOrDefault(false)
    }
}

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
    AmbientOrbSpec(0.20f, 0.25f, 0.09f, 0.06f, 1, 1, 0.3f, 0.60f, isCyan = false, alpha = 0.12f),
    AmbientOrbSpec(0.82f, 0.38f, 0.08f, 0.07f, 1, 2, 1.9f, 0.56f, isCyan = true, alpha = 0.12f),
    AmbientOrbSpec(0.26f, 0.78f, 0.10f, 0.05f, 2, 1, 3.4f, 0.64f, isCyan = true, alpha = 0.10f),
    AmbientOrbSpec(0.76f, 0.80f, 0.08f, 0.06f, 1, 1, 4.7f, 0.52f, isCyan = false, alpha = 0.09f),
)

private val ambientParticles = listOf(
    AmbientParticleSpec(0.14f, 0.06f, 0.024f, 0.2f, 2.2f, isCyan = true, alpha = 0.20f),
    AmbientParticleSpec(0.30f, 0.24f, 0.028f, 1.4f, 1.8f, isCyan = false, alpha = 0.18f),
    AmbientParticleSpec(0.47f, 0.43f, 0.020f, 2.6f, 2.4f, isCyan = true, alpha = 0.16f),
    AmbientParticleSpec(0.65f, 0.60f, 0.026f, 3.8f, 1.7f, isCyan = false, alpha = 0.17f),
    AmbientParticleSpec(0.80f, 0.74f, 0.022f, 4.5f, 2.6f, isCyan = true, alpha = 0.18f),
    AmbientParticleSpec(0.88f, 0.16f, 0.020f, 5.2f, 2.0f, isCyan = false, alpha = 0.15f),
    AmbientParticleSpec(0.22f, 0.86f, 0.022f, 0.9f, 2.2f, isCyan = false, alpha = 0.16f),
    AmbientParticleSpec(0.68f, 0.31f, 0.025f, 2.1f, 1.9f, isCyan = true, alpha = 0.16f),
)

/**
 * Shader AGSL (Android 13+) de prisma líquido orgánico sin líneas ni bordes duros.
 * Usa deformación de dominio continua (domain warping) exclusivamente con
 * Midnight Blue (#000C3B), Nova Violet (#B000D8), Aqua Cyan (#00C9C9) y
 * base oscura #000519 en modo letras.
 */
private const val LIQUID_PRISM_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float uGlow;
uniform float uIsLyrics;
uniform float uDarker;

float2 warp(float2 p, float t) {
    float2 q = p;
    q.x += 0.34 * sin(p.y * 2.1 + t) + 0.16 * cos(p.x * 1.7 - t * 2.0);
    q.y += 0.32 * cos(p.x * 2.0 - t) + 0.15 * sin(p.y * 1.6 + t);
    return q;
}

half4 main(float2 fragCoord) {
    float2 res = max(uResolution, float2(1.0));
    float2 uv = (fragCoord - 0.5 * res) / min(res.x, res.y);
    float t = uTime;

    float2 p = uv * 1.32;
    float2 q = warp(p, t);
    float2 r = warp(q * 0.92 + float2(0.42 * sin(t), 0.32 * cos(t)), -t);
    float2 s = warp(r * 0.85 + float2(0.26 * cos(t), -0.30 * sin(t)), t);

    float foldA = 0.5 + 0.5 * sin(q.x * 1.80 + r.y * 1.50 + t);
    float foldB = 0.5 + 0.5 * cos(r.x * 1.60 - s.y * 1.70 - t);
    float sheen = 0.5 + 0.5 * sin(s.x * 2.10 + q.y * 1.85 + r.x * 0.75);

    float violetFlow = smoothstep(0.18, 0.94, foldA);
    float cyanFlow = smoothstep(0.20, 0.95, foldB);
    float pearl = pow(smoothstep(0.30, 0.98, sheen), 2.1);

    float3 midnight = float3(0.0, 0.047, 0.231);
    float3 lyricsBase = float3(0.0, 0.020, 0.098);
    float3 novaViolet = float3(0.690, 0.0, 0.847);
    float3 aquaCyan = float3(0.0, 0.788, 0.788);
    float3 softCyan = float3(0.38, 0.90, 0.90);
    float3 softViolet = float3(0.82, 0.36, 0.92);

    float intensity = (0.38 + 0.62 * uGlow) * mix(1.0, 0.72, uDarker);

    float3 col = mix(midnight, lyricsBase, 0.42 + 0.38 * uDarker);
    col = mix(col, novaViolet * 0.82, violetFlow * 0.54 * intensity);
    col = mix(col, aquaCyan * 0.82, cyanFlow * 0.50 * intensity);

    float3 pearlTint = mix(softViolet, softCyan, foldB);
    col += pearlTint * pearl * (0.26 * intensity) * (0.32 + 0.68 * max(violetFlow, cyanFlow));

    float vig = smoothstep(1.65, 0.20, length(uv));
    col = mix(lyricsBase, col, 0.56 + 0.44 * vig);

    if (uIsLyrics > 0.5) {
        // Modo Letras: cambio tenue respecto al fondo principal.
        // Mantiene claramente visibles las ondas de prisma líquido en toda la pantalla
        // con una caída de brillo suave (~58–66%) para conservar legibilidad perfecta.
        float lyricsDim = 0.64;
        float3 subtleMid = mix(midnight, lyricsBase, 0.56);
        float3 darkCol = subtleMid;
        darkCol = mix(darkCol, novaViolet * 0.62, violetFlow * 0.42 * intensity * lyricsDim);
        darkCol = mix(darkCol, aquaCyan * 0.62, cyanFlow * 0.40 * intensity * lyricsDim);
        darkCol += pearlTint * pearl * (0.14 * intensity * lyricsDim) * (0.35 + 0.65 * max(violetFlow, cyanFlow));
        float lyricsVig = smoothstep(1.75, 0.18, length(uv));
        col = mix(lyricsBase, darkCol, 0.68 + 0.32 * lyricsVig);
    }

    return half4(clamp(col, 0.0, 1.0), 1.0);
}
"""

/**
 * Fondo ambiental Liquid Glass estilo prisma líquido sedoso SIN líneas definidas.
 * - Android 13+ (API 33+): usa shader AGSL nativo para pliegues líquidos orgánicos suaves.
 * - Android 7–12 (API 24–32): usa una malla de gradientes radiales/elípticos difuminados
 *   sin ningún borde ni trazo lineal.
 */
@Composable
fun LiquidGlassBackground(
    themeMode: ThemeMode,
    mode: LiquidGlassMode = LiquidGlassMode.AMBIENT,
    modifier: Modifier = Modifier,
) {
    val glowStrength = LocalGlowIntensity.current.coerceIn(0f, 1f)
    val reduceMotion = rememberReducedMotionEnabled()

    val phase = if (reduceMotion) {
        0.24f
    } else {
        val transition = rememberInfiniteTransition(label = "liquid_glass_prism")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 30000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "lg_phase",
        )
        p
    }

    val isDarker = themeMode == ThemeMode.PURE_BLACK
    val isLyricsMode = mode == LiquidGlassMode.MIDNIGHT_LYRICS

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { createLiquidPrismShader() }.getOrNull()
        } else null
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val angle = phase * 2f * PI.toFloat()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
            drawShaderLiquidPrism(
                shader = shader,
                w = w,
                h = h,
                angle = angle,
                glowStrength = glowStrength,
                isLyricsMode = isLyricsMode,
                isDarker = isDarker,
            )
        } else {
            if (isLyricsMode) {
                drawSoftMidnightLyricsFallback(w, h, angle, glowStrength)
            } else {
                drawSoftLiquidPrismFallback(w, h, angle, glowStrength, isDarker)
            }
        }

        // Orbes y partículas muy sutiles únicamente fuera del modo letras
        if (!isLyricsMode && glowStrength > 0.04f) {
            val intensity = (0.35f + 0.65f * glowStrength) * if (isDarker) 0.72f else 1f
            drawSubtleOrbsAndParticles(w, h, angle, intensity)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidPrismShader(): RuntimeShader =
    RuntimeShader(LIQUID_PRISM_AGSL)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun DrawScope.drawShaderLiquidPrism(
    shader: RuntimeShader,
    w: Float,
    h: Float,
    angle: Float,
    glowStrength: Float,
    isLyricsMode: Boolean,
    isDarker: Boolean,
) {
    shader.setFloatUniform("uResolution", w, h)
    shader.setFloatUniform("uTime", angle)
    shader.setFloatUniform("uGlow", glowStrength)
    shader.setFloatUniform("uIsLyrics", if (isLyricsMode) 1f else 0f)
    shader.setFloatUniform("uDarker", if (isDarker) 1f else 0f)
    drawRect(brush = ShaderBrush(shader))
}

/**
 * Fallback aterciopelado sin ninguna línea ni trazo para Android 7–12 (API 24–32):
 * elipses suaves y gradientes radiales superpuestos que simulan pliegues de prisma líquido.
 */
private fun DrawScope.drawSoftLiquidPrismFallback(
    w: Float,
    h: Float,
    angle: Float,
    glowStrength: Float,
    isDarker: Boolean,
) {
    val topBase = if (isDarker) MidnightLyricsBase else MidnightDeep
    val midBase = if (isDarker) MidnightDeep else MidnightBlue
    val lowerBase = if (isDarker) MidnightLyricsBase else MidnightIndigo

    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to topBase,
                0.38f to midBase,
                0.72f to lowerBase,
                1.0f to MidnightLyricsBase,
            ),
            start = Offset(0f, 0f),
            end = Offset(w * (0.85f + 0.15f * sin(angle)), h),
        ),
    )

    val intensity = (0.38f + 0.62f * glowStrength) * if (isDarker) 0.72f else 1f

    // Pliegues líquidos difuminados (elipses rotadas con caída radial suave hasta transparente)
    drawSoftLiquidLobe(
        center = Offset(w * (0.18f + 0.10f * sin(angle)), h * (0.20f + 0.06f * cos(angle))),
        width = w * 1.45f,
        height = h * 0.72f,
        rotationDeg = -22f + 10f * sin(angle),
        innerColor = NovaVioletSoft.copy(alpha = 0.24f * intensity),
        midColor = NovaViolet.copy(alpha = 0.18f * intensity),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.84f + 0.09f * cos(angle)), h * (0.38f + 0.07f * sin(angle))),
        width = w * 1.50f,
        height = h * 0.68f,
        rotationDeg = 28f + 12f * cos(angle),
        innerColor = AquaCyanSoft.copy(alpha = 0.24f * intensity),
        midColor = AquaCyan.copy(alpha = 0.18f * intensity),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.48f + 0.12f * cos(angle + 1.4f)), h * (0.56f + 0.07f * sin(angle))),
        width = w * 1.55f,
        height = h * 0.58f,
        rotationDeg = -14f + 9f * sin(angle * 2f),
        innerColor = AquaCyan.copy(alpha = 0.22f * intensity),
        midColor = NovaVioletDeep.copy(alpha = 0.18f * intensity),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.26f + 0.11f * sin(angle + 2.5f)), h * (0.82f + 0.05f * cos(angle))),
        width = w * 1.42f,
        height = h * 0.62f,
        rotationDeg = 18f - 8f * cos(angle),
        innerColor = NovaViolet.copy(alpha = 0.22f * intensity),
        midColor = AquaCyanDeep.copy(alpha = 0.16f * intensity),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.76f + 0.08f * cos(angle + 3.1f)), h * (0.86f - 0.05f * sin(angle))),
        width = w * 1.38f,
        height = h * 0.54f,
        rotationDeg = -26f + 8f * sin(angle),
        innerColor = AquaCyanSoft.copy(alpha = 0.18f * intensity),
        midColor = MidnightBlue.copy(alpha = 0.14f),
    )

    // Destello perlado muy sutil y completamente difuminado
    val sheenX = w * (0.5f + 0.42f * sin(angle))
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                AquaCyanSoft.copy(alpha = 0.05f * intensity),
                NovaVioletSoft.copy(alpha = 0.04f * intensity),
                Color.Transparent,
            ),
            start = Offset(sheenX - w * 0.6f, 0f),
            end = Offset(sheenX + w * 0.6f, h),
        ),
    )
}

/**
 * MODO LETRAS (fallback Android 7–12) sin líneas definidas:
 * mantiene claramente visibles las mismas ondas líquidas suaves de prisma
 * con un cambio de tono tenue hacia tonos más profundos para cuidar la legibilidad.
 */
private fun DrawScope.drawSoftMidnightLyricsFallback(
    w: Float,
    h: Float,
    angle: Float,
    glowStrength: Float,
) {
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF000622),
                0.42f to MidnightDeep,
                0.78f to Color(0xFF060830),
                1.0f to MidnightLyricsBase,
            ),
            start = Offset(0f, 0f),
            end = Offset(w * (0.85f + 0.15f * sin(angle)), h),
        ),
    )

    val subtle = (0.38f + 0.62f * glowStrength) * 0.66f

    drawSoftLiquidLobe(
        center = Offset(w * (0.18f + 0.10f * sin(angle)), h * (0.20f + 0.06f * cos(angle))),
        width = w * 1.45f,
        height = h * 0.72f,
        rotationDeg = -22f + 10f * sin(angle),
        innerColor = NovaVioletSoft.copy(alpha = 0.20f * subtle),
        midColor = NovaViolet.copy(alpha = 0.14f * subtle),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.84f + 0.09f * cos(angle)), h * (0.38f + 0.07f * sin(angle))),
        width = w * 1.50f,
        height = h * 0.68f,
        rotationDeg = 28f + 12f * cos(angle),
        innerColor = AquaCyanSoft.copy(alpha = 0.20f * subtle),
        midColor = AquaCyan.copy(alpha = 0.14f * subtle),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.48f + 0.12f * cos(angle + 1.4f)), h * (0.56f + 0.07f * sin(angle))),
        width = w * 1.55f,
        height = h * 0.58f,
        rotationDeg = -14f + 9f * sin(angle * 2f),
        innerColor = AquaCyan.copy(alpha = 0.18f * subtle),
        midColor = NovaVioletDeep.copy(alpha = 0.14f * subtle),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.26f + 0.11f * sin(angle + 2.5f)), h * (0.82f + 0.05f * cos(angle))),
        width = w * 1.42f,
        height = h * 0.62f,
        rotationDeg = 18f - 8f * cos(angle),
        innerColor = NovaViolet.copy(alpha = 0.18f * subtle),
        midColor = AquaCyanDeep.copy(alpha = 0.14f * subtle),
    )
    drawSoftLiquidLobe(
        center = Offset(w * (0.76f + 0.08f * cos(angle + 3.1f)), h * (0.86f - 0.05f * sin(angle))),
        width = w * 1.38f,
        height = h * 0.54f,
        rotationDeg = -26f + 8f * sin(angle),
        innerColor = AquaCyanSoft.copy(alpha = 0.15f * subtle),
        midColor = MidnightBlue.copy(alpha = 0.12f),
    )

    val sheenX = w * (0.5f + 0.42f * sin(angle))
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                AquaCyanSoft.copy(alpha = 0.035f * subtle),
                NovaVioletSoft.copy(alpha = 0.03f * subtle),
                Color.Transparent,
            ),
            start = Offset(sheenX - w * 0.6f, 0f),
            end = Offset(sheenX + w * 0.6f, h),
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
) {
    ambientOrbs.forEach { orb ->
        val cx = w * (orb.baseX + orb.driftX * sin(angle * orb.freqX + orb.phase))
        val cy = h * (orb.baseY + orb.driftY * cos(angle * orb.freqY + orb.phase))
        val radius = w * orb.radiusFactor
        val baseColor = if (orb.isCyan) AquaCyan else NovaViolet
        val coreColor = if (orb.isCyan) AquaCyanSoft else NovaVioletSoft
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to coreColor.copy(alpha = orb.alpha * 0.55f * intensity),
                    0.40f to baseColor.copy(alpha = orb.alpha * 0.28f * intensity),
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
        val color = if (pt.isCyan) AquaCyanSoft else NovaVioletSoft
        val r = pt.radiusDp.dp.toPx()

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = a), Color.Transparent),
                center = Offset(px, py),
                radius = r * 3.0f,
            ),
            radius = r * 3.0f,
            center = Offset(px, py),
        )
    }
}
