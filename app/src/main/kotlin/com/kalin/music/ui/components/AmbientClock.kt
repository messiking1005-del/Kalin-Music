package com.kalin.music.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.NovaViolet
import com.kalin.music.ui.theme.NovaVioletSoft
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reloj global sincronizado directamente con los fotogramas de pantalla (withFrameNanos).
 * A diferencia de rememberInfiniteTransition(), NO se congela cuando el teléfono o emulador
 * tiene "ANIMATOR_DURATION_SCALE = 0" o ahorro de batería activo.
 */
val LocalAmbientClock = compositionLocalOf<State<Float>> { mutableFloatStateOf(0f) }

/**
 * Crea un único reloj continuo en segundos para toda la app.
 * Se reinicia suavemente cada 3600s para mantener máxima precisión numérica.
 */
@Composable
fun rememberAmbientClockState(isActive: Boolean = true): State<Float> {
    val state = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isActive) {
        if (!isActive) return@LaunchedEffect
        var startNanos = -1L
        val baseOffsetSec = state.floatValue.toDouble()
        while (true) {
            withFrameNanos { frameTimeNanos ->
                if (startNanos < 0L) startNanos = frameTimeNanos
                val elapsedSec = (baseOffsetSec + ((frameTimeNanos - startNanos) / 1_000_000_000.0)) % 3600.0
                state.floatValue = elapsedSec.toFloat()
            }
        }
    }
    return state
}

/**
 * Calcula un ángulo continuo (0°..360°) a partir del reloj en segundos.
 */
fun clockAngleDeg(clockSec: Float, durationSec: Float, reverse: Boolean = false): Float {
    val safeDur = durationSec.coerceAtLeast(0.5f)
    val deg = ((clockSec % safeDur) / safeDur) * 360f
    return if (reverse) -deg else deg
}

/**
 * Calcula una onda senoidal suave (min..max) a partir del reloj en segundos.
 */
fun clockPulse(clockSec: Float, minValue: Float, maxValue: Float, durationSec: Float, phaseOffsetRad: Float = 0f): Float {
    val safeDur = durationSec.coerceAtLeast(0.4f)
    val s = 0.5f + 0.5f * sin((clockSec / safeDur) * 2f * PI.toFloat() + phaseOffsetRad)
    return minValue + (maxValue - minValue) * s
}

/**
 * Borde luminoso Liquid Glass que recorre suavemente el contorno de cualquier
 * ventana flotante, barra, tarjeta, menú o diálogo leyendo el reloj directamente
 * en la fase de dibujo (sin recomposiciones costosas).
 */
@Composable
fun Modifier.animatedLiquidGlassBorder(
    shape: Shape,
    widthDp: Dp = 1.25.dp,
    durationSec: Float = 5.4f,
    alphaScale: Float = 1.0f,
): Modifier {
    val clock = LocalAmbientClock.current
    return this.drawWithContent {
        drawContent()
        val t = clock.value
        val rad = ((t % durationSec) / durationSec) * 2f * PI.toFloat()
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val rx = (w * 0.55f).coerceAtLeast(40f)
        val ry = (h * 0.55f).coerceAtLeast(40f)
        val start = Offset(cx + rx * cos(rad), cy + ry * sin(rad))
        val end = Offset(cx - rx * cos(rad), cy - ry * sin(rad))
        val a = alphaScale.coerceIn(0.25f, 1.3f)

        val brush = Brush.linearGradient(
            colors = listOf(
                AquaCyanSoft.copy(alpha = (0.85f * a).coerceAtMost(1f)),
                Color.White.copy(alpha = (0.55f * a).coerceAtMost(0.9f)),
                NovaVioletSoft.copy(alpha = (0.86f * a).coerceAtMost(1f)),
                NovaViolet.copy(alpha = (0.70f * a).coerceAtMost(0.95f)),
                AquaCyan.copy(alpha = (0.82f * a).coerceAtMost(1f)),
            ),
            start = start,
            end = end,
        )
        val outline = shape.createOutline(size, layoutDirection, this)
        drawOutline(
            outline = outline,
            brush = brush,
            style = Stroke(width = widthDp.toPx()),
        )
    }
}
