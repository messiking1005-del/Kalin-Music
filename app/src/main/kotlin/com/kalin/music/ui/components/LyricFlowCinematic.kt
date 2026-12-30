package com.kalin.music.ui.components

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalin.music.data.db.LyricsEntity
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.lyrics.LrclibClient
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.NovaViolet
import com.kalin.music.ui.theme.NovaVioletSoft
import com.kalin.music.ui.theme.SteelSilver
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private data class CinematicDustMote(
    val xNorm: Float,
    val yNorm: Float,
    val vxNorm: Float,
    val vyNorm: Float,
    val radiusDp: Float,
    val tintType: Int, // 0 = white, 1 = soft cyan, 2 = whisper violet
    val birthSec: Float,
    val lifeSec: Float,
    val swayPhase: Float,
)

private fun easeOutCubic(t: Float): Float {
    val inv = 1f - t.coerceIn(0f, 1f)
    return 1f - inv * inv * inv
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Pantalla de letras AQUA NOVA – LYRIC FLOW CINEMATIC.
 * - Letras perfectamente centradas horizontal y verticalmente (el verso activo siempre al centro).
 * - Línea activa en blanco brillante con sutil resplandor cian y entrada suave de Fade In + escala.
 * - Líneas cantadas con Fade Out progresivo, desenfoque real GPU (API 31+), desplazamiento hacia arriba
 *   y partículas de luz muy tenues que se disuelven al ritmo real de la canción.
 * - Respeta reproducción, pausa, cambio de canción y desplazamiento manual.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LyricFlowCinematicPanel(
    song: SongEntity,
    lyrics: LyricsEntity?,
    positionMs: Long,
    isPlaying: Boolean,
    fontSizeSp: Float,
    isFetching: Boolean,
    onSeek: (Long) -> Unit,
    onFetchOnline: () -> Unit,
    onAdjustOffset: (Int) -> Unit,
    onShareLyrics: ((List<String>) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val lines = remember(lyrics?.syncedLrc) { LrclibClient.parseLrc(lyrics?.syncedLrc.orEmpty()) }
    var selectionMode by remember(song.id) { mutableStateOf(false) }
    val selectedIndices = remember(song.id) { mutableStateListOf<Int>() }
    val activeIdx = remember(lines, positionMs) {
        if (lines.isEmpty()) 0
        else lines.indexOfLast { it.timestampMs <= positionMs }.coerceAtLeast(0)
    }

    val listState = rememberLazyListState()
    val clock = LocalAmbientClock.current
    val density = LocalDensity.current.density

    // Caché ligera de RenderEffects (Blur) para Android 12+ (cero asignaciones por fotograma)
    val blurPool = remember(density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Array<RenderEffect?>(11) { step ->
                if (step == 0) null
                else {
                    val radiusPx = (step * 1.15f) * density
                    BlurEffect(radiusPx, radiusPx, TileMode.Decal)
                }
            }
        } else {
            emptyArray()
        }
    }

    val motes = remember(song.id) { mutableStateListOf<CinematicDustMote>() }
    var lastIdx by remember(song.id) { mutableIntStateOf(-1) }
    var enterProgress by remember(song.id) { mutableFloatStateOf(1f) }
    var spotlightPulseSec by remember(song.id) { mutableFloatStateOf(-10f) }
    var userDraggingUntilMs by remember(song.id) { mutableLongStateOf(0L) }

    // Detectar desplazamiento manual para no pelear con el dedo del usuario
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling) {
                    // Respetar el scroll manual unos segundos tras soltar
                    userDraggingUntilMs = System.currentTimeMillis() + 3400L
                }
            }
    }

    // Reinicio limpio al cambiar de canción o de letras
    LaunchedEffect(song.id, lines.size) {
        if (lines.isNotEmpty() && activeIdx in lines.indices) {
            lastIdx = activeIdx
            enterProgress = 1f
            runCatching { listState.scrollToItem(activeIdx) }
        }
    }

    // Transición sincronizada al tiempo real de cada verso
    LaunchedEffect(activeIdx, isPlaying) {
        if (lines.isEmpty() || activeIdx !in lines.indices) return@LaunchedEffect

        val isVerseChange = lastIdx != activeIdx
        val movedForward = lastIdx >= 0 && activeIdx > lastIdx

        // Centrar la línea activa salvo que el usuario acabe de desplazarse manualmente
        val nowMs = System.currentTimeMillis()
        if (isVerseChange && (nowMs >= userDraggingUntilMs || abs(activeIdx - lastIdx) == 1 && isPlaying)) {
            launch {
                val visible = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == activeIdx }
                val targetScrollOffset = if (visible != null) {
                    ((visible.size / 2f) - 34f * density).roundToInt()
                } else 0
                runCatching {
                    listState.animateScrollToItem(
                        index = activeIdx,
                        scrollOffset = targetScrollOffset,
                    )
                }
            }
        }

        if (isVerseChange) {
            val nowSec = clock.value
            // Emitir partículas de luz muy tenues únicamente cuando avanza reproduciendo
            if (movedForward && isPlaying) {
                motes.removeAll { m ->
                    val age = if (nowSec >= m.birthSec) nowSec - m.birthSec else (nowSec + 3600f - m.birthSec)
                    age > m.lifeSec
                }
                spotlightPulseSec = nowSec
                val rnd = Random(activeIdx * 7919 + song.id.hashCode())
                val count = 18
                repeat(count) { i ->
                    if (motes.size >= 64) motes.removeAt(0)
                    val xSpread = 0.14f + (i.toFloat() / count) * 0.72f
                    val tintRoll = rnd.nextFloat()
                    val tintType = when {
                        tintRoll < 0.48f -> 1 // Aqua Cyan suave
                        tintRoll < 0.84f -> 0 // Blanco perla
                        else -> 2             // Violeta muy discreto
                    }
                    motes.add(
                        CinematicDustMote(
                            xNorm = (xSpread + (rnd.nextFloat() - 0.5f) * 0.12f).coerceIn(0.08f, 0.92f),
                            yNorm = 0.41f + (rnd.nextFloat() - 0.5f) * 0.06f,
                            vxNorm = (rnd.nextFloat() - 0.5f) * 0.055f,
                            vyNorm = -(0.075f + rnd.nextFloat() * 0.095f),
                            radiusDp = 1.2f + rnd.nextFloat() * 2.1f,
                            tintType = tintType,
                            birthSec = nowSec + rnd.nextFloat() * 0.25f,
                            lifeSec = 1.55f + rnd.nextFloat() * 1.15f,
                            swayPhase = rnd.nextFloat() * 2f * PI.toFloat(),
                        )
                    )
                }
            }

            lastIdx = activeIdx
            // Animación cinematográfica de entrada (Fade In + escala suave) vía withFrameNanos
            enterProgress = 0f
            val durationNs = 560_000_000L
            var startNanos = -1L
            while (true) {
                val done = withFrameNanos { frameNanos ->
                    if (startNanos < 0L) startNanos = frameNanos
                    val raw = ((frameNanos - startNanos).toFloat() / durationNs.toFloat()).coerceIn(0f, 1f)
                    enterProgress = raw
                    raw >= 1f
                }
                if (done) break
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Barra discreta superior con fuente y ajuste de sincronización
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = lyrics?.source ?: "Sin letras todavía",
                style = MaterialTheme.typography.labelMedium,
                color = SteelSilver.copy(alpha = 0.78f),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = false,
                    onClick = { onAdjustOffset(-250) },
                    label = { Text("-0.25s", style = MaterialTheme.typography.labelSmall, color = SteelSilver) },
                    colors = FilterChipDefaults.filterChipColors(containerColor = Color(0x55000826)),
                )
                Text(
                    text = String.format(Locale.US, "%+.2fs", song.lyricsOffsetMs / 1000f),
                    style = MaterialTheme.typography.labelSmall,
                    color = AquaCyanSoft,
                )
                FilterChip(
                    selected = false,
                    onClick = { onAdjustOffset(250) },
                    label = { Text("+0.25s", style = MaterialTheme.typography.labelSmall, color = SteelSilver) },
                    colors = FilterChipDefaults.filterChipColors(containerColor = Color(0x55000826)),
                )
                AnimatedGlowIconButton(onClick = onFetchOnline, enabled = !isFetching, active = isFetching) {
                    if (isFetching) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = AquaCyan)
                    } else {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Buscar letras en LRCLib",
                            tint = AquaCyanSoft,
                        )
                    }
                }
                if (onShareLyrics != null && lines.isNotEmpty()) {
                    AnimatedGlowIconButton(
                        onClick = {
                            if (selectionMode) {
                                val chosen = selectedIndices.sorted().mapNotNull { lines.getOrNull(it)?.text }
                                if (chosen.isNotEmpty()) {
                                    onShareLyrics(chosen)
                                }
                                selectionMode = false
                                selectedIndices.clear()
                            } else {
                                selectionMode = true
                                if (selectedIndices.isEmpty() && activeIdx in lines.indices) {
                                    selectedIndices.add(activeIdx)
                                }
                            }
                        },
                        active = selectionMode,
                        modifier = Modifier.testTag("lyrics_share_card_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = if (selectionMode) "Compartir tarjeta de letras" else "Seleccionar frases para tarjeta",
                            tint = if (selectionMode) Color.White else AquaCyanSoft,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
        if (selectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x5500C9C9))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Toca hasta 4 frases (${selectedIndices.size}/4) y pulsa Compartir",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = {
                        selectionMode = false
                        selectedIndices.clear()
                    },
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Cancelar", color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (lines.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No hay letras sincronizadas guardadas para esta canción.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = SteelSilver,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onFetchOnline) {
                        Text("Buscar en LRCLib", color = AquaCyan)
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val edgePad = (maxHeight * 0.44f - 34.dp).coerceAtLeast(64.dp)

                // Halo cinematográfico central muy suave (enmarca la línea activa sin exceso de neón)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val t = clock.value
                    val w = size.width
                    val h = size.height
                    val center = Offset(w * 0.5f, h * 0.5f)
                    val breathe = if (isPlaying) clockPulse(t, 0.90f, 1.08f, 3.6f) else 0.94f
                    val pulseAge = if (t >= spotlightPulseSec) t - spotlightPulseSec else (t + 3600f - spotlightPulseSec)
                    val burst = if (spotlightPulseSec >= 0f && pulseAge in 0f..0.95f) {
                        sin((pulseAge / 0.95f) * PI.toFloat()).coerceIn(0f, 1f) * 0.08f
                    } else 0f

                    // Resplandor cian suave centrado tras la línea que se canta
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AquaCyan.copy(alpha = (0.14f + burst) * (if (isPlaying) 1f else 0.65f)),
                                NovaViolet.copy(alpha = (0.045f + burst * 0.4f) * (if (isPlaying) 1f else 0.6f)),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = w * 0.62f * breathe,
                        ),
                        topLeft = Offset(center.x - w * 0.56f * breathe, center.y - 76.dp.toPx() * breathe),
                        size = androidx.compose.ui.geometry.Size(w * 1.12f * breathe, 152.dp.toPx() * breathe),
                    )
                }

                // Lista centrada con máscara vertical cinematográfica de fundido progresivo
                LazyColumn(
                    state = listState,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(top = edgePad, bottom = edgePad, start = 10.dp, end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterVertically),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.16f to Color.White.copy(alpha = 0.22f),
                                        0.34f to Color.White.copy(alpha = 0.92f),
                                        0.50f to Color.White,
                                        0.72f to Color.White.copy(alpha = 0.92f),
                                        0.89f to Color.White.copy(alpha = 0.28f),
                                        1.0f to Color.Transparent,
                                    )
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                ) {
                    itemsIndexed(
                        items = lines,
                        key = { idx, line -> "${idx}_${line.timestampMs}" },
                    ) { idx, line ->
                        val isActive = idx == activeIdx
                        val isSung = idx < activeIdx
                        val distFromActive = abs(idx - activeIdx)
                        val interaction = remember { MutableInteractionSource() }

                        val activeSize = (fontSizeSp + 5f).coerceIn(24f, 36f)
                        val idleSize = (fontSizeSp + 1f).coerceIn(20f, 30f)

                        val lyricModifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val layoutInfo = listState.layoutInfo
                                val viewportH = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset)
                                    .toFloat().coerceAtLeast(1f)
                                val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == idx }
                                val centerNorm = if (itemInfo != null) {
                                    (itemInfo.offset + itemInfo.size * 0.5f) / viewportH
                                } else {
                                    if (isSung) 0.08f else 0.88f
                                }
                                val t = clock.value
                                transformOrigin = TransformOrigin.Center

                                if (isActive) {
                                    val enter = easeOutCubic(enterProgress)
                                    val breathe = if (isPlaying) clockPulse(t, 0.995f, 1.022f, 2.8f) else 1f
                                    val popScale = 0.92f + 0.085f * enter
                                    scaleX = popScale * breathe
                                    scaleY = popScale * breathe
                                    translationY = (1f - enter) * 14f * density
                                    alpha = (0.36f + 0.64f * enter).coerceIn(0f, 1f)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPool.isNotEmpty()) {
                                        val enterBlurStep = ((1f - enter) * 3f).roundToInt().coerceIn(0, 3)
                                        renderEffect = blurPool[enterBlurStep]
                                    }
                                } else if (isSung) {
                                    // Desvanecimiento cinematográfico hacia arriba + Blur suave GPU
                                    val vanish = smoothstep(0.49f, 0.14f, centerNorm)
                                    val extraDistFade = (1f - (distFromActive - 1).coerceAtLeast(0) * 0.24f).coerceIn(0f, 1f)
                                    val fade = (0.52f * (1f - vanish * 1.15f) * extraDistFade).coerceIn(0f, 0.52f)
                                    val s = 0.98f - 0.07f * vanish
                                    scaleX = s
                                    scaleY = s
                                    translationY = -26f * density * vanish
                                    alpha = fade
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPool.isNotEmpty()) {
                                        val blurStep = (1f + vanish * 9f).roundToInt().coerceIn(0, blurPool.lastIndex)
                                        renderEffect = blurPool[blurStep]
                                    }
                                } else {
                                    // Próximas líneas esperando su turno debajo del centro
                                    val belowDist = smoothstep(0.50f, 0.95f, centerNorm)
                                    val targetAlpha = when (distFromActive) {
                                        1 -> 0.58f
                                        2 -> 0.38f
                                        else -> 0.22f
                                    }
                                    val s = 0.96f - 0.05f * belowDist
                                    scaleX = s
                                    scaleY = s
                                    translationY = 6f * density * belowDist
                                    alpha = (targetAlpha * (1f - 0.25f * belowDist)).coerceIn(0.14f, 0.62f)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPool.isNotEmpty()) {
                                        val gentleStep = if (distFromActive >= 3) 1 else 0
                                        renderEffect = blurPool[gentleStep]
                                    }
                                }
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (selectionMode && idx in selectedIndices) {
                                    Modifier
                                        .background(AquaCyan.copy(alpha = 0.25f))
                                        .border(1.2.dp, AquaCyanSoft, RoundedCornerShape(14.dp))
                                } else Modifier
                            )
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = {
                                    if (selectionMode) {
                                        if (idx in selectedIndices) {
                                            selectedIndices.remove(idx)
                                        } else if (selectedIndices.size < 4) {
                                            selectedIndices.add(idx)
                                        }
                                    } else {
                                        userDraggingUntilMs = 0L
                                        onSeek(line.timestampMs)
                                    }
                                },
                                onLongClick = {
                                    if (onShareLyrics != null) {
                                        selectionMode = true
                                        if (idx !in selectedIndices && selectedIndices.size < 4) {
                                            selectedIndices.add(idx)
                                        }
                                    }
                                },
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp)

                        Text(
                            text = line.text,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = (if (isActive) activeSize else idleSize).sp,
                                lineHeight = (if (isActive) activeSize * 1.26f else idleSize * 1.24f).sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                letterSpacing = if (isActive) 0.25.sp else 0.1.sp,
                                shadow = if (isActive) {
                                    Shadow(
                                        color = ElectricCyan.copy(alpha = 0.72f),
                                        offset = Offset.Zero,
                                        blurRadius = 22f,
                                    )
                                } else {
                                    Shadow(
                                        color = AquaCyan.copy(alpha = if (isSung) 0.20f else 0.06f),
                                        offset = Offset.Zero,
                                        blurRadius = 8f,
                                    )
                                },
                            ),
                            color = when {
                                isActive -> Color.White
                                isSung -> Color(0xFFD6F3F6)
                                else -> Color(0xFFDCEBF4)
                            },
                            modifier = lyricModifier,
                        )
                    }
                }

                // Partículas de luz muy tenues que ascienden y se disuelven al desaparecer cada verso
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val t = clock.value
                    val w = size.width
                    val h = size.height

                    for (m in motes) {
                        val age = if (t >= m.birthSec) t - m.birthSec else (t + 3600f - m.birthSec)
                        if (age in 0f..m.lifeSec) {
                            val np = age / m.lifeSec
                            val fade = sin(np * PI.toFloat()).coerceIn(0f, 1f) * (1f - np * 0.40f) * 0.62f
                            val sway = sin(np * 3.8f + m.swayPhase) * 0.016f
                            val cx = (m.xNorm + m.vxNorm * age + sway) * w
                            val cy = (m.yNorm + m.vyNorm * age) * h
                            val r = m.radiusDp.dp.toPx() * (1.1f - 0.45f * np)
                            val halo = when (m.tintType) {
                                1 -> AquaCyan
                                2 -> NovaVioletSoft
                                else -> Color.White
                            }
                            val core = when (m.tintType) {
                                1 -> AquaCyanSoft
                                2 -> Color(0xFFE7CCF7)
                                else -> Color.White
                            }
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        core.copy(alpha = 0.72f * fade),
                                        halo.copy(alpha = 0.34f * fade),
                                        Color.Transparent,
                                    ),
                                    center = Offset(cx, cy),
                                    radius = r * 3.6f,
                                ),
                                radius = r * 3.6f,
                                center = Offset(cx, cy),
                            )
                            drawCircle(
                                color = core.copy(alpha = 0.85f * fade),
                                radius = r * 0.75f,
                                center = Offset(cx, cy),
                            )
                        }
                    }

                    // Micro-partículas flotantes muy sutiles en la parte superior solo durante reproducción
                    val ambientAlphaFactor = if (isPlaying) 0.28f else 0.12f
                    for (k in 0 until 5) {
                        val phase = (t * 0.18f + k * 0.21f) % 1f
                        val mx = w * (0.16f + ((k * 0.17f + sin(t * 0.45f + k) * 0.03f) % 0.68f))
                        val my = h * (0.38f - phase * 0.34f)
                        val ma = sin(phase * PI.toFloat()).coerceIn(0f, 1f) * ambientAlphaFactor
                        val c = if (k == 3) NovaVioletSoft else AquaCyanSoft
                        drawCircle(
                            color = c.copy(alpha = ma),
                            radius = (1.1f + (k % 2) * 0.5f).dp.toPx(),
                            center = Offset(mx, my),
                        )
                    }
                }
            }
        }
    }
}
