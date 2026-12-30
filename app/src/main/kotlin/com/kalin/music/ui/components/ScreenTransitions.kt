package com.kalin.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.kalin.music.data.db.ScreenTransitionStyle
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.NovaViolet
import com.kalin.music.ui.theme.NovaVioletSoft
import kotlin.math.PI
import kotlin.math.sin

private fun easeInOutCubic(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).let { it * it * it } / 2f
}

private fun easeOutExpo(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return if (x >= 1f) 1f else 1f - Math.pow(2.0, -9.0 * x).toFloat()
}

private fun easeOutCubic(t: Float): Float {
    val x = 1f - t.coerceIn(0f, 1f)
    return 1f - x * x * x
}

/**
 * Resuelve el estilo efectivo de transición cuando el usuario elige "Mixto" (AUTO):
 * - Pestañas principales (Inicio/Buscar/Biblioteca/Ajustes): Carrusel 3D
 * - Pantallas de detalle (Ecualizador, Playlist): Zipper (cremallera luminosa)
 * - Reproductor a pantalla completa: Zoom out
 */
fun resolveEffectiveTransition(
    selectedStyle: ScreenTransitionStyle,
    fromKey: String,
    toKey: String,
): ScreenTransitionStyle {
    if (selectedStyle != ScreenTransitionStyle.AUTO) return selectedStyle
    if (fromKey == "player" || toKey == "player") return ScreenTransitionStyle.ZOOM_OUT
    val fromTab = fromKey.startsWith("tab_")
    val toTab = toKey.startsWith("tab_")
    return if (fromTab && toTab) ScreenTransitionStyle.CAROUSEL else ScreenTransitionStyle.ZIPPER
}

/**
 * Contenedor de transiciones entre pantallas impulsado directamente por withFrameNanos,
 * por lo que SIEMPRE se anima con fluidez incluso si ANIMATOR_DURATION_SCALE = 0.
 * Soporta Carrusel 3D, Zipper (cremallera de 10 bandas con destello neón) y Zoom out.
 */
@Composable
fun <T> ScreenTransitionContainer(
    targetState: T,
    selectedStyle: ScreenTransitionStyle,
    keyOf: (T) -> String = { it.toString() },
    directionProvider: (from: T, to: T) -> Int = { _, _ -> 1 },
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    var activeState by remember { mutableStateOf(targetState) }
    var previousState by remember { mutableStateOf<T?>(null) }
    var progress by remember { mutableFloatStateOf(1f) }
    var transitionDirection by remember { mutableStateOf(1) }
    var activeEffect by remember { mutableStateOf(ScreenTransitionStyle.CAROUSEL) }
    val density = LocalDensity.current.density
    val outgoingLayer = rememberGraphicsLayer()

    LaunchedEffect(targetState, selectedStyle) {
        if (keyOf(targetState) != keyOf(activeState)) {
            val from = activeState
            val to = targetState
            previousState = from
            activeState = to
            transitionDirection = directionProvider(from, to)
            activeEffect = resolveEffectiveTransition(selectedStyle, keyOf(from), keyOf(to))
            progress = 0f

            val durationMs = when (activeEffect) {
                ScreenTransitionStyle.ZIPPER -> 640L
                ScreenTransitionStyle.CAROUSEL -> 580L
                ScreenTransitionStyle.ZOOM_OUT -> 540L
                ScreenTransitionStyle.AUTO -> 580L
            }
            val durationNs = durationMs * 1_000_000L
            var startNanos = -1L
            while (true) {
                val done = withFrameNanos { frameNanos ->
                    if (startNanos < 0L) startNanos = frameNanos
                    val raw = ((frameNanos - startNanos).toFloat() / durationNs.toFloat()).coerceIn(0f, 1f)
                    progress = raw
                    raw >= 1f
                }
                if (done) break
            }
            previousState = null
        } else {
            activeState = targetState
        }
    }

    val prev = previousState
    val isTransitioning = prev != null && progress < 1f

    Box(modifier = modifier.fillMaxSize()) {
        if (!isTransitioning || prev == null) {
            Box(modifier = Modifier.fillMaxSize()) {
                content(activeState)
            }
        } else {
            val p = progress
            val dir = transitionDirection.toFloat()

            when (activeEffect) {
                ScreenTransitionStyle.CAROUSEL, ScreenTransitionStyle.AUTO -> {
                    val eased = easeInOutCubic(p)
                    val glowAlpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                    val cardCorner = (28f * glowAlpha).dp

                    // Pantalla saliente girando hacia el fondo en perspectiva 3D
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val w = size.width
                                translationX = -dir * w * 0.90f * eased
                                rotationY = -dir * 46f * eased
                                scaleX = 1f - 0.24f * eased
                                scaleY = 1f - 0.24f * eased
                                alpha = (1f - eased * 0.55f).coerceIn(0f, 1f)
                                cameraDistance = 10.5f * density
                                clip = glowAlpha > 0.05f
                                shape = RoundedCornerShape(cardCorner)
                            }
                            .drawWithContent {
                                drawContent()
                                if (glowAlpha > 0.05f) {
                                    val outline = RoundedCornerShape(cardCorner).createOutline(size, layoutDirection, this)
                                    drawOutline(
                                        outline = outline,
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                AquaCyan.copy(alpha = 0.75f * glowAlpha),
                                                NovaVioletSoft.copy(alpha = 0.65f * glowAlpha),
                                                AquaCyanSoft.copy(alpha = 0.55f * glowAlpha),
                                            ),
                                        ),
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                            },
                    ) {
                        content(prev)
                    }

                    // Pantalla entrante entrando como el siguiente panel del carrusel
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val w = size.width
                                val inv = 1f - eased
                                translationX = dir * w * 0.90f * inv
                                rotationY = dir * 46f * inv
                                scaleX = 0.76f + 0.24f * eased
                                scaleY = 0.76f + 0.24f * eased
                                alpha = (0.45f + 0.55f * eased).coerceIn(0f, 1f)
                                cameraDistance = 10.5f * density
                                clip = glowAlpha > 0.05f
                                shape = RoundedCornerShape(cardCorner)
                            }
                            .drawWithContent {
                                drawContent()
                                if (glowAlpha > 0.05f) {
                                    val outline = RoundedCornerShape(cardCorner).createOutline(size, layoutDirection, this)
                                    drawOutline(
                                        outline = outline,
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                NovaViolet.copy(alpha = 0.72f * glowAlpha),
                                                AquaCyan.copy(alpha = 0.85f * glowAlpha),
                                                Color.White.copy(alpha = 0.45f * glowAlpha),
                                            ),
                                        ),
                                        style = Stroke(width = 2.2.dp.toPx()),
                                    )
                                }
                            },
                    ) {
                        content(activeState)
                    }
                }

                ScreenTransitionStyle.ZIPPER -> {
                    val incomingEased = easeOutCubic(p)

                    // 1) Grabamos la pantalla saliente en una capa GPU sin dibujarla entera
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                outgoingLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                            },
                    ) {
                        content(prev)
                    }

                    // 2) Pantalla entrante revelándose desde atrás mientras se abre la cremallera
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = 0.91f + 0.09f * incomingEased
                                scaleX = s
                                scaleY = s
                                alpha = (0.35f + 0.65f * incomingEased).coerceIn(0f, 1f)
                            },
                    ) {
                        content(activeState)
                    }

                    // 3) Bandas intercaladas estilo Zipper con dientes luminosos Aqua/Violeta
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stripCount = 10
                        val bandH = size.height / stripCount
                        val maxStagger = 0.36f
                        val travelFactor = 1.12f

                        for (i in 0 until stripCount) {
                            val staggerIdx = if (dir >= 0f) i else (stripCount - 1 - i)
                            val startDelay = (staggerIdx.toFloat() / (stripCount - 1)) * maxStagger
                            val localRaw = ((p - startDelay) / (1f - maxStagger)).coerceIn(0f, 1f)
                            val localEased = easeInOutCubic(localRaw)
                            val bandTop = i * bandH
                            val bandBottom = if (i == stripCount - 1) size.height else (i + 1) * bandH
                            val sideSign = if (i % 2 == 0) -1f else 1f
                            val tx = sideSign * size.width * travelFactor * localEased

                            if (localEased < 0.995f) {
                                translate(left = tx) {
                                    clipRect(left = 0f, top = bandTop, right = size.width, bottom = bandBottom) {
                                        drawLayer(outgoingLayer)
                                    }
                                    // Borde neón tipo diente metálico luminoso en la costura de cada banda
                                    val seamAlpha = (sin(localRaw * PI.toFloat()).coerceIn(0f, 1f) * 0.95f).coerceAtLeast(
                                        if (localRaw > 0.02f) 0.45f * (1f - localRaw) else 0f
                                    )
                                    if (seamAlpha > 0.03f) {
                                        val seamColor = if (i % 2 == 0) AquaCyan else NovaVioletSoft
                                        drawRect(
                                            color = seamColor.copy(alpha = seamAlpha * 0.72f),
                                            topLeft = Offset(0f, bandTop),
                                            size = Size(size.width, 2.2.dp.toPx()),
                                        )
                                        drawRect(
                                            color = Color.White.copy(alpha = seamAlpha * 0.65f),
                                            topLeft = Offset(
                                                if (sideSign < 0f) size.width - 4.dp.toPx() else 0f,
                                                bandTop,
                                            ),
                                            size = Size(4.dp.toPx(), bandH),
                                        )
                                    }
                                }
                            }
                        }

                        // Destello de "cabezal" de cremallera bajando por el centro
                        val headY = (if (dir >= 0f) p else 1f - p) * size.height
                        val headGlowAlpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                        if (headGlowAlpha > 0.05f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.9f * headGlowAlpha),
                                        AquaCyan.copy(alpha = 0.72f * headGlowAlpha),
                                        NovaViolet.copy(alpha = 0.40f * headGlowAlpha),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width / 2f, headY),
                                    radius = 96.dp.toPx(),
                                ),
                                radius = 96.dp.toPx(),
                                center = Offset(size.width / 2f, headY),
                            )
                        }
                    }
                }

                ScreenTransitionStyle.ZOOM_OUT -> {
                    val eased = easeOutExpo(p)
                    val glowAlpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                    val corner = (32f * glowAlpha).dp

                    if (dir >= 0f) {
                        // Avanzar: la pantalla saliente hace zoom out hacia el fondo, la entrante aterriza desde cerca
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val s = 1f - 0.44f * eased
                                    scaleX = s
                                    scaleY = s
                                    alpha = (1f - eased * 1.15f).coerceIn(0f, 1f)
                                    rotationZ = -2.2f * eased
                                    clip = glowAlpha > 0.04f
                                    shape = RoundedCornerShape(corner)
                                }
                                .drawWithContent {
                                    drawContent()
                                    if (glowAlpha > 0.05f) {
                                        val outline = RoundedCornerShape(corner).createOutline(size, layoutDirection, this)
                                        drawOutline(
                                            outline = outline,
                                            brush = Brush.linearGradient(
                                                listOf(AquaCyan.copy(alpha = glowAlpha), NovaVioletSoft.copy(alpha = glowAlpha))
                                            ),
                                            style = Stroke(width = 2.4.dp.toPx()),
                                        )
                                    }
                                },
                        ) {
                            content(prev)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val s = 1.32f - 0.32f * eased
                                    scaleX = s
                                    scaleY = s
                                    alpha = (eased * 1.25f).coerceIn(0f, 1f)
                                    clip = glowAlpha > 0.04f
                                    shape = RoundedCornerShape((24f * (1f - eased)).dp)
                                },
                        ) {
                            content(activeState)
                        }
                    } else {
                        // Regresar: la pantalla saliente se expande y disuelve, la entrante vuelve desde el fondo
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val s = 0.56f + 0.44f * eased
                                    scaleX = s
                                    scaleY = s
                                    alpha = (0.2f + 0.8f * eased).coerceIn(0f, 1f)
                                    clip = glowAlpha > 0.04f
                                    shape = RoundedCornerShape((32f * (1f - eased)).dp)
                                }
                                .drawWithContent {
                                    drawContent()
                                    if (glowAlpha > 0.05f) {
                                        val outline = RoundedCornerShape((32f * (1f - eased)).dp).createOutline(size, layoutDirection, this)
                                        drawOutline(
                                            outline = outline,
                                            brush = Brush.linearGradient(
                                                listOf(NovaVioletSoft.copy(alpha = glowAlpha), AquaCyan.copy(alpha = glowAlpha))
                                            ),
                                            style = Stroke(width = 2.2.dp.toPx()),
                                        )
                                    }
                                },
                        ) {
                            content(activeState)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val s = 1f + 0.30f * eased
                                    scaleX = s
                                    scaleY = s
                                    alpha = (1f - eased * 1.25f).coerceIn(0f, 1f)
                                    rotationZ = 2.0f * eased
                                },
                        ) {
                            content(prev)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Transición dedicada (withFrameNanos) para abrir/cerrar el reproductor a pantalla completa
 * respetando el estilo seleccionado: Zoom out (en Mixto), Carrusel o Zipper.
 */
@Composable
fun FullScreenPlayerTransition(
    visible: Boolean,
    selectedStyle: ScreenTransitionStyle,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var mounted by remember { mutableStateOf(visible) }
    var progress by remember { mutableFloatStateOf(if (visible) 1f else 0f) }
    val density = LocalDensity.current.density
    val playerLayer = rememberGraphicsLayer()
    val effectiveStyle = if (selectedStyle == ScreenTransitionStyle.AUTO) {
        ScreenTransitionStyle.ZOOM_OUT
    } else selectedStyle

    LaunchedEffect(visible) {
        if (visible) mounted = true
        val start = progress
        val target = if (visible) 1f else 0f
        if (kotlin.math.abs(target - start) < 0.005f) {
            progress = target
            if (!visible) mounted = false
            return@LaunchedEffect
        }
        val durationNs = (if (effectiveStyle == ScreenTransitionStyle.ZIPPER) 580L else 500L) * 1_000_000L
        var startNanos = -1L
        while (true) {
            val done = withFrameNanos { frameNanos ->
                if (startNanos < 0L) startNanos = frameNanos
                val raw = ((frameNanos - startNanos).toFloat() / durationNs.toFloat()).coerceIn(0f, 1f)
                progress = start + (target - start) * raw
                raw >= 1f
            }
            if (done) break
        }
        if (!visible) mounted = false
    }

    if (!mounted) return

    val isAnimating = progress > 0.001f && progress < 0.999f
    val glowAlpha = sin(progress * PI.toFloat()).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        when (effectiveStyle) {
            ScreenTransitionStyle.ZIPPER -> {
                if (!isAnimating) {
                    Box(modifier = Modifier.fillMaxSize()) { content() }
                } else {
                    val closed = 1f - progress
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                playerLayer.record { this@drawWithContent.drawContent() }
                            },
                    ) {
                        content()
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stripCount = 10
                        val bandH = size.height / stripCount
                        val maxStagger = 0.34f
                        for (i in 0 until stripCount) {
                            val startDelay = (i.toFloat() / (stripCount - 1)) * maxStagger
                            val localRaw = ((closed - startDelay) / (1f - maxStagger)).coerceIn(0f, 1f)
                            val localEased = easeInOutCubic(localRaw)
                            val sideSign = if (i % 2 == 0) -1f else 1f
                            val tx = sideSign * size.width * 1.12f * localEased
                            val top = i * bandH
                            val bottom = if (i == stripCount - 1) size.height else (i + 1) * bandH
                            if (localEased < 0.995f) {
                                translate(left = tx) {
                                    clipRect(left = 0f, top = top, right = size.width, bottom = bottom) {
                                        drawLayer(playerLayer)
                                    }
                                    val seamAlpha = sin(localRaw * PI.toFloat()).coerceIn(0f, 1f)
                                    if (seamAlpha > 0.03f) {
                                        drawRect(
                                            color = (if (i % 2 == 0) AquaCyan else NovaVioletSoft).copy(alpha = seamAlpha * 0.8f),
                                            topLeft = Offset(0f, top),
                                            size = Size(size.width, 2.2.dp.toPx()),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ScreenTransitionStyle.CAROUSEL -> {
                val eased = easeInOutCubic(progress)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val inv = 1f - eased
                            translationX = size.width * 0.85f * inv
                            rotationY = 48f * inv
                            scaleX = 0.72f + 0.28f * eased
                            scaleY = 0.72f + 0.28f * eased
                            alpha = (0.25f + 0.75f * eased).coerceIn(0f, 1f)
                            cameraDistance = 10.5f * density
                            clip = glowAlpha > 0.04f
                            shape = RoundedCornerShape((30f * glowAlpha).dp)
                        },
                ) {
                    content()
                }
            }

            ScreenTransitionStyle.ZOOM_OUT, ScreenTransitionStyle.AUTO -> {
                val eased = easeOutExpo(progress)
                val cornerDp = (32f * (1f - eased)).dp
                val artPalette = com.kalin.music.ui.theme.LocalArtworkPalette.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.96f)
                            scaleX = 0.86f + 0.14f * eased
                            scaleY = 0.18f + 0.82f * eased
                            translationY = size.height * 0.08f * (1f - eased)
                            alpha = (0.18f + 0.82f * easeOutCubic(progress)).coerceIn(0f, 1f)
                            clip = glowAlpha > 0.03f
                            shape = RoundedCornerShape(cornerDp)
                        }
                        .drawWithContent {
                            drawContent()
                            if (glowAlpha > 0.05f) {
                                val outline = RoundedCornerShape(cornerDp)
                                    .createOutline(size, layoutDirection, this)
                                drawOutline(
                                    outline = outline,
                                    brush = Brush.linearGradient(
                                        listOf(
                                            artPalette.softSecondary.copy(alpha = 0.9f * glowAlpha),
                                            artPalette.softPrimary.copy(alpha = 0.85f * glowAlpha),
                                        )
                                    ),
                                    style = Stroke(width = 2.2.dp.toPx()),
                                )
                            }
                        },
                ) {
                    content()
                }
            }
        }
    }
}
