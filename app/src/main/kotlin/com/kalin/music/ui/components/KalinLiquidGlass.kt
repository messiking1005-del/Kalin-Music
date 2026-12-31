package com.kalin.music.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader as AndroidShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.LocalArtworkPalette
import com.kalin.music.ui.theme.MidnightLyricsBase
import com.kalin.music.ui.theme.NovaViolet
import com.kalin.music.ui.theme.NovaVioletSoft
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Configuración global del sistema visual Liquid Glass nativo de Kalin Music.
 * Permite respetar el ajuste de usuario, el modo de ahorro de energía del sistema
 * y pausar animaciones cuando la app no está visible.
 */
@Immutable
data class LiquidGlassConfig(
    val blurRefractionEnabled: Boolean = true,
    val isPowerSave: Boolean = false,
    val isAppVisible: Boolean = true,
) {
    val activeEffects: Boolean
        get() = blurRefractionEnabled && !isPowerSave

    val animateHighlights: Boolean
        get() = isAppVisible && !isPowerSave
}

val LocalLiquidGlassConfig = compositionLocalOf { LiquidGlassConfig() }

/**
 * Nivel de calidad del material cristalino para balancear realismo óptico y rendimiento
 * en teléfonos de gama media.
 */
enum class LiquidGlassTier {
    /** Para barra inferior, mini reproductor, reproductor, menús flotantes y búsqueda. */
    HERO,
    /** Para tarjetas de ajustes, ecualizador, playlists y álbumes. */
    CARD,
    /** Para controles compactos, cápsulas, botones circulares y chips. */
    CONTROL,
}

/**
 * Shader AGSL (Android 13+) nativo inspirado en:
 *   backdrop-filter: blur(14px) saturate(180%);
 *   feTurbulence + feDisplacementMap (scale 40 adaptado a densidad y bordes Fresnel).
 *
 * Genera refracción líquida sutil con ruido suave animado, dispersión cromática holográfica
 * (cian, violeta y magenta), saturación 1.8x y reflejos especulares internos sin deformar
 * nunca el texto ni los íconos que se dibujan encima.
 */
private const val LIQUID_GLASS_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float uScalePx;
uniform float uSaturation;
uniform float uStrength;
uniform float uPressGlow;
uniform float3 uBase;
uniform float3 uCyan;
uniform float3 uViolet;
uniform float3 uMagenta;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float valueNoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.52;
    v += a * valueNoise(p);
    p = p * 2.03 + float2(13.7, 7.9);
    a *= 0.5;
    v += a * valueNoise(p);
    p = p * 2.01 + float2(5.1, 19.3);
    a *= 0.5;
    v += a * valueNoise(p);
    return v;
}

float3 applySaturation(float3 c, float sat) {
    float luma = dot(c, float3(0.2126, 0.7152, 0.0722));
    return mix(float3(luma, luma, luma), c, sat);
}

half4 main(float2 fragCoord) {
    float2 res = max(uResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;

    // Máscara Fresnel: concentra la refracción líquida cerca del perímetro para mantener el centro cristalino.
    float2 edgeVec = abs(uv - 0.5) * 2.0;
    float edgeDist = clamp(max(edgeVec.x, edgeVec.y), 0.0, 1.0);
    float rimMask = smoothstep(0.18, 1.0, edgeDist);

    // Campo de turbulencia suave inspirado en feTurbulence + feDisplacementMap (scale 40).
    float t = uTime;
    float2 nCoord = uv * float2(3.2, 2.4) + float2(t * 0.16, -t * 0.11);
    float nX = fbm(nCoord) - 0.5;
    float nY = fbm(nCoord + float2(4.7, 9.2)) - 0.5;

    float2 displaceUv = float2(nX, nY) * (uScalePx / res) * (0.28 + 0.72 * rimMask);
    float2 rUv = clamp(uv + displaceUv, 0.0, 1.0);

    // Dispersión cromática sutil (refracción prismática cian ↔ violeta ↔ magenta).
    float2 dispShift = displaceUv * 1.65;
    float waveA = 0.5 + 0.5 * sin((rUv.x + dispShift.x) * 4.4 + rUv.y * 2.6 + t * 0.55);
    float waveB = 0.5 + 0.5 * cos((rUv.y - dispShift.y) * 4.1 - rUv.x * 2.9 - t * 0.48);
    float waveC = 0.5 + 0.5 * sin((rUv.x - rUv.y) * 3.6 + t * 0.42);

    float3 refracted = uBase * 0.76;
    refracted += uCyan * (0.34 * waveA + 0.22 * (1.0 - uv.x) * rimMask);
    refracted += uViolet * (0.32 * waveB + 0.24 * uv.x * rimMask);
    refracted += uMagenta * (0.18 * waveC * (0.35 + 0.65 * rimMask));

    // Brillo especular diagonal que se desplaza lentamente sobre el cristal.
    float diag = (uv.x * 0.74 + uv.y * 0.48);
    float sweepCenter = 0.52 + 0.34 * sin(t * 0.38);
    float specular = pow(max(0.0001, 1.0 - abs(diag - sweepCenter) * 2.8), 3.0);

    // Iluminación lateral cian (izq) y violeta (der) + reflejo superior/inferior tenue.
    float topFresnel = pow(max(0.0001, 1.0 - uv.y), 4.2);
    float bottomFresnel = pow(max(0.0001, uv.y), 4.8);
    float leftGlow = pow(max(0.0001, 1.0 - uv.x), 3.4);
    float rightGlow = pow(max(0.0001, uv.x), 3.4);

    refracted += float3(1.0, 1.0, 1.0) * (specular * (0.16 + 0.14 * uPressGlow) + topFresnel * 0.22 + bottomFresnel * 0.10);
    refracted += uCyan * leftGlow * 0.20;
    refracted += mix(uViolet, uMagenta, uv.y) * rightGlow * 0.22;

    // Micro-textura ultra sutil para evitar efecto plano/plástico.
    float grain = (hash21(floor(fragCoord * 0.85)) - 0.5) * 0.022;
    refracted += grain;

    // Realce de saturación (~180% en HERO, suavizado en CARD/CONTROL).
    float3 saturated = clamp(applySaturation(refracted, uSaturation), 0.0, 1.0);
    float alpha = clamp((0.46 + 0.20 * rimMask + specular * 0.12 + uPressGlow * 0.08) * uStrength, 0.24, 0.88);
    return half4(saturated * alpha, alpha);
}
"""

private object LiquidGlassColorMatrices {
    val saturation180: ColorMatrixColorFilter by lazy {
        val matrix = ColorMatrix().apply { setSaturation(1.80f) }
        ColorMatrixColorFilter(matrix)
    }

    val saturation145: ColorMatrixColorFilter by lazy {
        val matrix = ColorMatrix().apply { setSaturation(1.45f) }
        ColorMatrixColorFilter(matrix)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidGlassShader(): RuntimeShader =
    RuntimeShader(LIQUID_GLASS_AGSL)

@RequiresApi(Build.VERSION_CODES.S)
private fun createBackdropRenderEffect(
    blurRadiusPx: Float,
    saturationHigh: Boolean,
): AndroidRenderEffect {
    val safeRadius = blurRadiusPx.coerceAtLeast(1.0f)
    val blur = AndroidRenderEffect.createBlurEffect(
        safeRadius,
        safeRadius,
        AndroidShader.TileMode.CLAMP,
    )
    val filter = if (saturationHigh) {
        LiquidGlassColorMatrices.saturation180
    } else {
        LiquidGlassColorMatrices.saturation145
    }
    return AndroidRenderEffect.createColorFilterEffect(filter, blur)
}

/**
 * Componente nativo reutilizable **KalinLiquidGlass**.
 *
 * Implementa cristal líquido translúcido con:
 * - Capa trasera separada con desenfoque `RenderEffect` (API 31+) y saturación 180%
 * - Refracción AGSL `RuntimeShader` (API 33+) inspirada en feTurbulence + feDisplacementMap (scale 40)
 * - Fallback optimizado en API 24–30 (o cuando el usuario desactiva los efectos / ahorro de batería)
 * - Iluminación y reflejos nítidos en primer plano (borde superior blanco, reflejo inferior,
 *   luces laterales cian/violeta/magenta y brillo diagonal en movimiento lento)
 * - Sombra ambiental suave y respuesta táctil elástica cuando se provee `onClick`
 */
@Composable
fun KalinLiquidGlass(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tier: LiquidGlassTier = LiquidGlassTier.CARD,
    tintColor: Color? = null,
    blurRadius: Dp = when (tier) {
        LiquidGlassTier.HERO -> 14.dp
        LiquidGlassTier.CARD -> 8.dp
        LiquidGlassTier.CONTROL -> 10.dp
    },
    refractionScale: Float = 40f,
    elevation: Dp = when (tier) {
        LiquidGlassTier.HERO -> 16.dp
        LiquidGlassTier.CARD -> 8.dp
        LiquidGlassTier.CONTROL -> 6.dp
    },
    strength: Float = when (tier) {
        LiquidGlassTier.HERO -> 1.0f
        LiquidGlassTier.CARD -> 0.86f
        LiquidGlassTier.CONTROL -> 0.94f
    },
    rimAlpha: Float = 1.0f,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    contentAlignment: Alignment = Alignment.TopStart,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val config = LocalLiquidGlassConfig.current
    val artworkPalette = LocalArtworkPalette.current
    val clock = LocalAmbientClock.current
    val density = LocalDensity.current

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 500f),
        label = "liquid_glass_press_scale",
    )
    val pressGlow by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
        label = "liquid_glass_press_glow",
    )

    val useShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && config.activeEffects
    val useBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.activeEffects

    val shader = remember(useShader) {
        if (useShader) runCatching { createLiquidGlassShader() }.getOrNull() else null
    }
    val nativePaint = remember(useShader) {
        if (useShader) AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) else null
    }
    val blurPx = with(density) { blurRadius.toPx() }
    val renderEffect = remember(useBlur, blurPx, tier) {
        if (useBlur) {
            runCatching {
                createBackdropRenderEffect(
                    blurRadiusPx = blurPx,
                    saturationHigh = tier == LiquidGlassTier.HERO,
                ).asComposeRenderEffect()
            }.getOrNull()
        } else null
    }

    val baseTint = tintColor ?: lerp(MidnightLyricsBase, artworkPalette.deepPrimary, 0.24f)
    val cyanLight = lerp(AquaCyan, artworkPalette.secondary, 0.45f)
    val violetLight = lerp(NovaViolet, artworkPalette.primary, 0.48f)
    val magentaLight = Color(0xFFFF3D8E)
    val effectiveScalePx = with(density) {
        (refractionScale * when (tier) {
            LiquidGlassTier.HERO -> 0.55f
            LiquidGlassTier.CARD -> 0.38f
            LiquidGlassTier.CONTROL -> 0.48f
        }).dp.toPx() * 0.42f
    }
    val saturation = when (tier) {
        LiquidGlassTier.HERO -> 1.80f
        LiquidGlassTier.CONTROL -> 1.65f
        LiquidGlassTier.CARD -> 1.48f
    }
    val animate = config.animateHighlights

    val shadowModifier = if (elevation > 0.dp) {
        Modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = MidnightLyricsBase,
            spotColor = lerp(violetLight, cyanLight, 0.4f).copy(alpha = 0.48f),
        )
    } else {
        Modifier
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            enabled = enabled,
            interactionSource = interaction,
            indication = null,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(shadowModifier)
            .clip(shape)
            .then(clickModifier),
        contentAlignment = contentAlignment,
    ) {
        // 1) Capa trasera desenfocada/refractada (NO afecta la nitidez del texto ni íconos)
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    if (renderEffect != null && tier != LiquidGlassTier.CARD) {
                        this.renderEffect = renderEffect
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val tSec = if (animate) clock.value else 1.8f

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && nativePaint != null) {
                drawLiquidGlassShader(
                    shader = shader,
                    nativePaint = nativePaint,
                    w = w,
                    h = h,
                    tSec = tSec,
                    scalePx = effectiveScalePx,
                    saturation = saturation,
                    strength = strength,
                    pressGlow = pressGlow,
                    baseTint = baseTint,
                    cyanLight = cyanLight,
                    violetLight = violetLight,
                    magentaLight = magentaLight,
                )
            } else {
                drawLiquidGlassFallback(
                    w = w,
                    h = h,
                    tSec = tSec,
                    strength = strength,
                    pressGlow = pressGlow,
                    baseTint = baseTint,
                    cyanLight = cyanLight,
                    violetLight = violetLight,
                    magentaLight = magentaLight,
                )
            }
        }

        // 2) Contenido real (100% nítido, sin blur)
        Box(
            modifier = Modifier.padding(contentPadding),
            contentAlignment = contentAlignment,
            content = content,
        )

        // 3) Reflejos, bisel interior blanco y luces laterales cian / violeta / magenta
        Canvas(modifier = Modifier.matchParentSize()) {
            val tSec = if (animate) clock.value else 1.8f
            drawLiquidGlassLighting(
                shape = shape,
                tSec = tSec,
                rimAlpha = rimAlpha,
                pressGlow = pressGlow,
                cyanLight = cyanLight,
                violetLight = violetLight,
                magentaLight = magentaLight,
            )
        }
    }
}

/**
 * Modificador ligero que aplica el mismo acabado óptico Liquid Glass (fondo refractado
 * con AGSL o fallback nativo + bisel blanco interior + luces cian/violeta/magenta)
 * directamente sobre cualquier contenedor existente sin envolverlo en layouts extra.
 */
fun Modifier.kalinLiquidGlassSurface(
    shape: Shape,
    tier: LiquidGlassTier = LiquidGlassTier.CARD,
    tintColor: Color? = null,
    refractionScale: Float = 40f,
    strength: Float = when (tier) {
        LiquidGlassTier.HERO -> 0.96f
        LiquidGlassTier.CARD -> 0.82f
        LiquidGlassTier.CONTROL -> 0.92f
    },
    rimAlpha: Float = 0.95f,
    elevation: Dp = when (tier) {
        LiquidGlassTier.HERO -> 14.dp
        LiquidGlassTier.CARD -> 0.dp
        LiquidGlassTier.CONTROL -> 4.dp
    },
): Modifier = composed {
    val config = LocalLiquidGlassConfig.current
    val artworkPalette = LocalArtworkPalette.current
    val clock = LocalAmbientClock.current
    val density = LocalDensity.current

    val useShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && config.activeEffects
    val shader = remember(useShader) {
        if (useShader) runCatching { createLiquidGlassShader() }.getOrNull() else null
    }
    val nativePaint = remember(useShader) {
        if (useShader) AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) else null
    }

    val baseTint = tintColor ?: lerp(MidnightLyricsBase, artworkPalette.deepPrimary, 0.24f)
    val cyanLight = lerp(AquaCyan, artworkPalette.secondary, 0.45f)
    val violetLight = lerp(NovaViolet, artworkPalette.primary, 0.48f)
    val magentaLight = Color(0xFFFF3D8E)
    val scalePx = with(density) {
        (refractionScale * when (tier) {
            LiquidGlassTier.HERO -> 0.50f
            LiquidGlassTier.CARD -> 0.34f
            LiquidGlassTier.CONTROL -> 0.44f
        }).dp.toPx() * 0.40f
    }
    val saturation = when (tier) {
        LiquidGlassTier.HERO -> 1.80f
        LiquidGlassTier.CONTROL -> 1.60f
        LiquidGlassTier.CARD -> 1.45f
    }
    val animate = config.animateHighlights

    val shadowMod = if (elevation > 0.dp) {
        Modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = MidnightLyricsBase,
            spotColor = lerp(violetLight, cyanLight, 0.4f).copy(alpha = 0.40f),
        )
    } else Modifier

    this
        .then(shadowMod)
        .clip(shape)
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val clipPath = Path().apply {
                when (outline) {
                    is Outline.Rectangle -> addRect(outline.rect)
                    is Outline.Rounded -> addRoundRect(outline.roundRect)
                    is Outline.Generic -> addPath(outline.path)
                }
            }
            onDrawWithContent {
                val tSec = if (animate) clock.value else 1.8f
                if (size.width > 0f && size.height > 0f) {
                    clipPath(clipPath) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && nativePaint != null) {
                            drawLiquidGlassShader(
                                shader = shader,
                                nativePaint = nativePaint,
                                w = size.width,
                                h = size.height,
                                tSec = tSec,
                                scalePx = scalePx,
                                saturation = saturation,
                                strength = strength,
                                pressGlow = 0f,
                                baseTint = baseTint,
                                cyanLight = cyanLight,
                                violetLight = violetLight,
                                magentaLight = magentaLight,
                            )
                        } else {
                            drawLiquidGlassFallback(
                                w = size.width,
                                h = size.height,
                                tSec = tSec,
                                strength = strength,
                                pressGlow = 0f,
                                baseTint = baseTint,
                                cyanLight = cyanLight,
                                violetLight = violetLight,
                                magentaLight = magentaLight,
                            )
                        }
                    }
                }
                drawContent()
                drawLiquidGlassLighting(
                    shape = shape,
                    tSec = tSec,
                    rimAlpha = rimAlpha,
                    pressGlow = 0f,
                    cyanLight = cyanLight,
                    violetLight = violetLight,
                    magentaLight = magentaLight,
                )
            }
        }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun DrawScope.drawLiquidGlassShader(
    shader: RuntimeShader,
    nativePaint: AndroidPaint,
    w: Float,
    h: Float,
    tSec: Float,
    scalePx: Float,
    saturation: Float,
    strength: Float,
    pressGlow: Float,
    baseTint: Color,
    cyanLight: Color,
    violetLight: Color,
    magentaLight: Color,
) {
    shader.setFloatUniform("uResolution", w, h)
    shader.setFloatUniform("uTime", tSec)
    shader.setFloatUniform("uScalePx", scalePx)
    shader.setFloatUniform("uSaturation", saturation)
    shader.setFloatUniform("uStrength", strength)
    shader.setFloatUniform("uPressGlow", pressGlow)
    shader.setFloatUniform("uBase", baseTint.red, baseTint.green, baseTint.blue)
    shader.setFloatUniform("uCyan", cyanLight.red, cyanLight.green, cyanLight.blue)
    shader.setFloatUniform("uViolet", violetLight.red, violetLight.green, violetLight.blue)
    shader.setFloatUniform("uMagenta", magentaLight.red, magentaLight.green, magentaLight.blue)
    drawIntoCanvas { canvas ->
        nativePaint.shader = shader
        canvas.nativeCanvas.drawRect(0f, 0f, w, h, nativePaint)
    }
}

/**
 * Fallback cristalino sin RenderEffect / AGSL para Android 7–11 (API 24–30),
 * modo ahorro de energía o cuando el usuario desactiva el desenfoque en Ajustes.
 */
private fun DrawScope.drawLiquidGlassFallback(
    w: Float,
    h: Float,
    tSec: Float,
    strength: Float,
    pressGlow: Float,
    baseTint: Color,
    cyanLight: Color,
    violetLight: Color,
    magentaLight: Color,
) {
    val shift = 0.5f + 0.32f * sin(tSec * 0.42f)
    val baseAlpha = (0.58f * strength + 0.08f * pressGlow).coerceIn(0.30f, 0.88f)

    // Base translúcida oscura teñida con el tema y portada
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                baseTint.copy(alpha = baseAlpha),
                lerp(baseTint, violetLight, 0.16f).copy(alpha = (baseAlpha * 0.90f).coerceIn(0.26f, 0.86f)),
                lerp(baseTint, cyanLight, 0.14f).copy(alpha = baseAlpha),
            ),
            start = Offset.Zero,
            end = Offset(w, h),
        ),
    )

    // Reflejo holográfico diagonal translúcido
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to cyanLight.copy(alpha = (0.14f + 0.08f * pressGlow) * strength),
                (shift * 0.65f).coerceIn(0.15f, 0.55f) to Color.White.copy(alpha = (0.12f + 0.08f * pressGlow) * strength),
                (shift * 0.95f).coerceIn(0.45f, 0.85f) to magentaLight.copy(alpha = 0.06f * strength),
                1.0f to violetLight.copy(alpha = 0.16f * strength),
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h),
        ),
    )

    // Luces laterales cian (izquierda) y violeta (derecha)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(cyanLight.copy(alpha = 0.16f * strength), Color.Transparent),
            center = Offset(0f, h * 0.36f),
            radius = min(w, h) * 0.95f,
        ),
        center = Offset(0f, h * 0.36f),
        radius = min(w, h) * 0.95f,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(violetLight.copy(alpha = 0.18f * strength), Color.Transparent),
            center = Offset(w, h * 0.64f),
            radius = min(w, h) * 0.98f,
        ),
        center = Offset(w, h * 0.64f),
        radius = min(w, h) * 0.98f,
    )
}

/**
 * Iluminación óptica superior e interior nítida:
 * - Borde blanco interior superior (inset white highlight)
 * - Reflejo inferior tenue
 * - Iluminación lateral cian ↔ violeta ↔ magenta en rotación muy lenta
 */
private fun DrawScope.drawLiquidGlassLighting(
    shape: Shape,
    tSec: Float,
    rimAlpha: Float,
    pressGlow: Float,
    cyanLight: Color,
    violetLight: Color,
    magentaLight: Color,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val outline = shape.createOutline(size, layoutDirection, this)
    val a = (rimAlpha + pressGlow * 0.28f).coerceIn(0.25f, 1.35f)
    val rad = ((tSec % 9.5f) / 9.5f) * 2f * PI.toFloat()

    // 1) Borde exterior cristalino fino con luces cian / blanco / violeta / magenta en movimiento pausado
    val outerStrokePx = 1.15.dp.toPx()
    val cx = w * 0.5f
    val cy = h * 0.5f
    val rx = (w * 0.55f).coerceAtLeast(36f)
    val ry = (h * 0.55f).coerceAtLeast(36f)
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = (0.48f * a).coerceAtMost(0.85f)),
            cyanLight.copy(alpha = (0.58f * a).coerceAtMost(0.92f)),
            Color.White.copy(alpha = (0.14f * a).coerceAtMost(0.45f)),
            violetLight.copy(alpha = (0.54f * a).coerceAtMost(0.90f)),
            magentaLight.copy(alpha = (0.34f * a).coerceAtMost(0.70f)),
        ),
        start = Offset(cx + rx * cos(rad), cy + ry * sin(rad)),
        end = Offset(cx - rx * cos(rad), cy - ry * sin(rad)),
    )
    drawOutline(outline = outline, brush = rimBrush, style = Stroke(width = outerStrokePx))

    // 2) Bisel interior blanco tipo inset box-shadow (superior brillante + inferior tenue)
    val inset = 1.0.dp.toPx()
    val innerBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = (0.38f * a).coerceAtMost(0.68f)),
            0.26f to AquaCyanSoft.copy(alpha = (0.10f * a).coerceAtMost(0.24f)),
            0.68f to Color.Transparent,
            1.0f to NovaVioletSoft.copy(alpha = (0.18f * a).coerceAtMost(0.36f)),
        ),
    )
    when (outline) {
        is Outline.Rounded -> {
            val rr = outline.roundRect
            val left = rr.left + inset
            val top = rr.top + inset
            val iw = (rr.width - inset * 2f).coerceAtLeast(0f)
            val ih = (rr.height - inset * 2f).coerceAtLeast(0f)
            val cr = CornerRadius(
                (rr.topLeftCornerRadius.x - inset).coerceAtLeast(0f),
                (rr.topLeftCornerRadius.y - inset).coerceAtLeast(0f),
            )
            if (iw > 2f && ih > 2f) {
                drawRoundRect(
                    brush = innerBrush,
                    topLeft = Offset(left, top),
                    size = Size(iw, ih),
                    cornerRadius = cr,
                    style = Stroke(width = 0.9.dp.toPx()),
                )
            }
        }
        is Outline.Rectangle -> {
            val r = outline.rect
            val iw = (r.width - inset * 2f).coerceAtLeast(0f)
            val ih = (r.height - inset * 2f).coerceAtLeast(0f)
            if (iw > 2f && ih > 2f) {
                drawRect(
                    brush = innerBrush,
                    topLeft = Offset(r.left + inset, r.top + inset),
                    size = Size(iw, ih),
                    style = Stroke(width = 0.9.dp.toPx()),
                )
            }
        }
        is Outline.Generic -> {
            drawOutline(outline = outline, brush = innerBrush, style = Stroke(width = 0.9.dp.toPx()))
        }
    }
}
