package com.kalin.music.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kalin.music.data.db.AppVisualStyle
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
import kotlin.random.Random

/**
 * Estilo visual activo en toda la app:
 * - LIQUID_CLASSIC: el fondo prisma líquido actual sin cambios.
 * - MESH_GLASS_GRAIN: gradiente de malla orgánica (Gradient Mesh) + textura de grano fino (Film Grain)
 *   + acabado Glassmorphism esmerilado sobre tarjetas, barras y cápsulas.
 */
val LocalVisualStyle = compositionLocalOf { AppVisualStyle.MESH_GLASS_GRAIN }

/**
 * Shader AGSL (Android 13+) de verdadero Gradient Mesh de 6 nodos gaussianos en movimiento
 * con textura de grano cinematográfico monocromático, usando exclusivamente la paleta oficial
 * AQUA NOVA – MIDNIGHT (#000C3B, #000519, #B000D8, #00C9C9 y sus matices).
 */
private const val MESH_GRAIN_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float uGlow;
uniform float uIsLyrics;
uniform float uDarker;
uniform float3 uBase;
uniform float3 uDeep;
uniform float3 uMid;
uniform float3 uAccentA;
uniform float3 uAccentB;

float hash12(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

half4 main(float2 fragCoord) {
    float2 res = max(uResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;
    float aspect = res.x / res.y;
    float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);
    float t = uTime;

    // 6 nodos de malla que flotan orgánicamente creando bolsas de color suaves
    float2 n0 = float2((-0.34 * aspect) + 0.18 * sin(t * 0.72), -0.34 + 0.11 * cos(t * 0.65));
    float2 n1 = float2(( 0.34 * aspect) + 0.16 * cos(t * 0.64), -0.22 + 0.13 * sin(t * 0.80));
    float2 n2 = float2((-0.14 * aspect) + 0.22 * cos(t * 0.54 + 1.1), 0.04 + 0.14 * sin(t * 0.70 + 0.6));
    float2 n3 = float2(( 0.30 * aspect) + 0.17 * sin(t * 0.78 + 2.0), 0.26 + 0.12 * cos(t * 0.60 + 1.4));
    float2 n4 = float2((-0.32 * aspect) + 0.18 * sin(t * 0.62 + 3.2), 0.34 + 0.10 * cos(t * 0.74 + 2.2));
    float2 n5 = float2(( 0.04 * aspect) + 0.20 * cos(t * 0.48 + 4.1), -0.02 + 0.16 * sin(t * 0.58 + 2.9));

    // Pesos gaussianos (sin bordes duros, transición sedosa entre nodos)
    float w0 = exp(-dot(p - n0, p - n0) * 3.1);
    float w1 = exp(-dot(p - n1, p - n1) * 3.4);
    float w2 = exp(-dot(p - n2, p - n2) * 3.0);
    float w3 = exp(-dot(p - n3, p - n3) * 3.3);
    float w4 = exp(-dot(p - n4, p - n4) * 3.2);
    float w5 = exp(-dot(p - n5, p - n5) * 2.5);

    // Paleta del tema activo mezclada dinámicamente con la portada actual
    float3 midnight     = uBase;
    float3 lyricsBase   = uDeep;
    float3 indigo       = uMid;
    float3 novaViolet   = uAccentA;
    float3 violetSoft   = mix(uAccentA, float3(1.0, 1.0, 1.0), 0.36);
    float3 aquaCyan     = uAccentB;
    float3 aquaDeep     = mix(lyricsBase, uAccentB, 0.42);
    float3 aquaSoft     = mix(uAccentB, float3(1.0, 1.0, 1.0), 0.38);

    float energy = (0.58 + 0.42 * uGlow) * mix(1.0, 0.76, uDarker);

    float3 c0 = mix(midnight, novaViolet, 0.72 * energy);
    float3 c1 = mix(midnight, aquaCyan, 0.76 * energy);
    float3 c2 = mix(indigo, violetSoft, 0.42 * energy);
    float3 c3 = mix(indigo, aquaSoft, 0.48 * energy);
    float3 c4 = mix(aquaDeep, novaViolet, 0.50 * energy);
    float3 c5 = mix(midnight, lyricsBase, 0.65);

    float wSum = w0 + w1 + w2 + w3 + w4 + w5 + 0.16;
    float3 mesh = (c0 * w0 + c1 * w1 + c2 * w2 + c3 * w3 + c4 * w4 + c5 * w5 + lyricsBase * 0.16) / wSum;

    // Resplandor vítreo diagonal muy suave para dar sensación de lente esmerilada
    float caustic = pow(max(0.0, 1.0 - abs((uv.x * 0.7 + uv.y * 0.45) - (0.54 + 0.18 * sin(t * 0.5))) * 2.2), 2.5);
    mesh += mix(aquaSoft, violetSoft, uv.y) * caustic * 0.08 * energy;

    // Viñeta aterciopelada para máximo contraste del texto blanco
    float vig = smoothstep(1.12, 0.18, length(float2((uv.x - 0.5) * 1.05, uv.y - 0.5)));
    float3 col = mix(lyricsBase, mesh, 0.46 + 0.54 * vig);

    // En modo Letras (AQUA NOVA – LYRIC FLOW CINEMATIC): azul medianoche profundo y legible
    if (uIsLyrics > 0.5) {
        float3 lBase = mix(lyricsBase, midnight, 0.30);
        float3 lAccent = mix(lBase, aquaCyan * 0.55, w1 * 0.42 + w3 * 0.32);
        lAccent = mix(lAccent, novaViolet * 0.42, w0 * 0.24 + w4 * 0.18);
        col = mix(lyricsBase, lAccent, 0.48 + 0.52 * vig);
    }

    // Textura fina de grano cinematográfico monocromático (elimina banding y da tacto matte-glass)
    float grainSeed = hash12(floor(fragCoord * 0.92) + float2(17.13, 43.71));
    float grain = (grainSeed - 0.5);
    float grainAmount = (uIsLyrics > 0.5) ? 0.042 : 0.068;
    col += grain * grainAmount;

    return half4(clamp(col, 0.0, 1.0), 1.0);
}
"""

private object GrainTextureCache {
    private var cachedBitmap: Bitmap? = null

    fun bitmap(): Bitmap {
        cachedBitmap?.let { if (!it.isRecycled) return it }
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rng = Random(503_2026)
        val pixels = IntArray(size * size)
        for (i in pixels.indices) {
            val lum = rng.nextInt(256)
            // Grano sutil semi-transparente con mezcla monocromática limpia
            val alpha = 15 + rng.nextInt(22)
            pixels[i] = AndroidColor.argb(alpha, lum, lum, lum)
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        cachedBitmap = bmp
        return bmp
    }
}

@Composable
fun MeshGrainBackground(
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
            runCatching { createMeshGrainShader() }.getOrNull()
        } else null
    }
    val nativePaint = remember { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) }
    val grainPaint = remember {
        AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG).apply {
            val bmp = GrainTextureCache.bitmap()
            this.shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            alpha = 180
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Ciclo orgánico pausado de 14 segundos
        val angle = ((clock.value % 14f) / 14f) * 2f * PI.toFloat()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
            drawMeshGrainShader(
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
            drawMeshGrainFallback(
                w = w,
                h = h,
                angle = angle,
                glowStrength = glowStrength,
                isLyricsMode = isLyricsMode,
                isDarker = isDarker,
                themeSpec = themeSpec,
                accentA = palette.primary,
                accentB = palette.secondary,
                softA = palette.softPrimary,
                softB = palette.softSecondary,
                deepA = palette.deepPrimary,
                deepB = palette.deepSecondary,
                grainPaint = grainPaint,
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createMeshGrainShader(): RuntimeShader =
    RuntimeShader(MESH_GRAIN_AGSL)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun DrawScope.drawMeshGrainShader(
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
    shader.setFloatUniform("uMid", themeSpec.midColor.red, themeSpec.midColor.green, themeSpec.midColor.blue)
    shader.setFloatUniform("uAccentA", accentA.red, accentA.green, accentA.blue)
    shader.setFloatUniform("uAccentB", accentB.red, accentB.green, accentB.blue)
    drawIntoCanvas { canvas ->
        nativePaint.shader = shader
        canvas.nativeCanvas.drawRect(0f, 0f, w, h, nativePaint)
    }
}

private fun DrawScope.drawMeshGrainFallback(
    w: Float,
    h: Float,
    angle: Float,
    glowStrength: Float,
    isLyricsMode: Boolean,
    isDarker: Boolean,
    themeSpec: ThemePaletteSpec,
    accentA: Color,
    accentB: Color,
    softA: Color,
    softB: Color,
    deepA: Color,
    deepB: Color,
    grainPaint: AndroidPaint,
) {
    val baseTop = if (isLyricsMode) themeSpec.deepBaseColor else if (isDarker) themeSpec.deepBaseColor else themeSpec.baseColor
    val baseBottom = if (isLyricsMode) themeSpec.deepBaseColor else themeSpec.midColor
    drawRect(
        brush = Brush.verticalGradient(
            listOf(baseTop, if (isLyricsMode) themeSpec.deepBaseColor else themeSpec.midColor, baseBottom)
        )
    )

    val mult = (0.55f + 0.45f * glowStrength) * (if (isLyricsMode) 0.56f else 1f) * (if (isDarker) 0.78f else 1f)
    val nodes = listOf(
        Triple(Offset(w * (0.16f + 0.14f * sin(angle * 0.8f)), h * (0.18f + 0.10f * cos(angle * 0.7f))), w * 0.92f, accentA to 0.44f * mult),
        Triple(Offset(w * (0.86f + 0.12f * cos(angle * 0.7f)), h * (0.28f + 0.12f * sin(angle * 0.9f))), w * 0.88f, accentB to 0.44f * mult),
        Triple(Offset(w * (0.38f + 0.16f * cos(angle * 0.6f + 1.2f)), h * (0.52f + 0.11f * sin(angle * 0.8f))), w * 0.86f, softA to 0.24f * mult),
        Triple(Offset(w * (0.80f + 0.13f * sin(angle * 0.8f + 2.0f)), h * (0.76f + 0.10f * cos(angle * 0.6f))), w * 0.90f, softB to 0.30f * mult),
        Triple(Offset(w * (0.18f + 0.14f * sin(angle * 0.7f + 3.1f)), h * (0.84f + 0.08f * cos(angle * 0.8f))), w * 0.84f, deepA to 0.46f * mult),
        Triple(Offset(w * (0.58f + 0.14f * cos(angle * 0.5f + 2.6f)), h * (0.42f + 0.12f * sin(angle * 0.6f))), w * 0.76f, deepB to 0.36f * mult),
    )
    nodes.forEach { (center, radius, colorAlpha) ->
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to colorAlpha.first.copy(alpha = colorAlpha.second.coerceIn(0f, 0.75f)),
                    0.48f to colorAlpha.first.copy(alpha = (colorAlpha.second * 0.38f).coerceIn(0f, 0.4f)),
                    1.0f to Color.Transparent,
                ),
                center = center,
                radius = radius,
            ),
            center = center,
            radius = radius,
        )
    }

    // Capa de grano monocromático repetido (super ligero, sin asignaciones por fotograma)
    grainPaint.alpha = if (isLyricsMode) 82 else 118
    drawIntoCanvas { canvas ->
        canvas.nativeCanvas.drawRect(0f, 0f, w, h, grainPaint)
    }
}

/**
 * Acabado Glassmorphism esmerilado con grano fino y bisel de luz diagonal para tarjetas,
 * barras y contenedores cuando el estilo visual es MESH_GLASS_GRAIN.
 * En LIQUID_CLASSIC no altera nada para conservar al 100% el diseño anterior.
 */
fun Modifier.glassMeshFinish(
    shape: Shape,
    cornerRadiusDp: Dp = 24.dp,
    highlightAlpha: Float = 0.14f,
    rimAlpha: Float = 0.30f,
    showGrain: Boolean = true,
): Modifier = composed {
    val style = LocalVisualStyle.current
    if (style != AppVisualStyle.MESH_GLASS_GRAIN) {
        this
    } else {
        val grainPaint = remember(showGrain) {
            if (!showGrain) null else AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG).apply {
                shader = BitmapShader(GrainTextureCache.bitmap(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                alpha = 46
            }
        }
        this.drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val clipPath = Path().apply {
                when (outline) {
                    is Outline.Rectangle -> addRect(outline.rect)
                    is Outline.Rounded -> addRoundRect(outline.roundRect)
                    is Outline.Generic -> addPath(outline.path)
                }
            }
            val glassWash = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = highlightAlpha),
                    AquaCyanSoft.copy(alpha = highlightAlpha * 0.30f),
                    Color.Transparent,
                    NovaVioletSoft.copy(alpha = highlightAlpha * 0.24f),
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            val rimBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = rimAlpha),
                    AquaCyanSoft.copy(alpha = rimAlpha * 0.72f),
                    Color.White.copy(alpha = rimAlpha * 0.18f),
                    NovaVioletSoft.copy(alpha = rimAlpha * 0.62f),
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            val strokePx = 1.dp.toPx()

            onDrawWithContent {
                clipPath(clipPath) {
                    drawRect(brush = glassWash)
                    if (grainPaint != null) {
                        drawIntoCanvas { canvas ->
                            canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, grainPaint)
                        }
                    }
                }
                drawContent()
                when (outline) {
                    is Outline.Rounded -> drawRoundRect(
                        brush = rimBrush,
                        topLeft = Offset(outline.roundRect.left, outline.roundRect.top),
                        size = androidx.compose.ui.geometry.Size(outline.roundRect.width, outline.roundRect.height),
                        cornerRadius = CornerRadius(
                            outline.roundRect.topLeftCornerRadius.x,
                            outline.roundRect.topLeftCornerRadius.y,
                        ),
                        style = Stroke(width = strokePx),
                    )
                    else -> drawPath(
                        path = clipPath,
                        brush = rimBrush,
                        style = Stroke(width = strokePx),
                    )
                }
            }
        }
    }
}
