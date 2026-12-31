package com.kalin.music.ui.theme

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.kalin.music.data.db.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class ArtworkPalette(
    val primary: Color = NovaViolet,
    val secondary: Color = AquaCyan,
    val softPrimary: Color = NovaVioletSoft,
    val softSecondary: Color = AquaCyanSoft,
    val deepPrimary: Color = NovaVioletDeep,
    val deepSecondary: Color = AquaCyanDeep,
    val isFromArtwork: Boolean = false,
) {
    companion object {
        val Default = ArtworkPalette()
    }
}

val LocalArtworkPalette = compositionLocalOf { ArtworkPalette.Default }

private val artworkPaletteCache = object : LinkedHashMap<String, ArtworkPalette>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ArtworkPalette>?): Boolean =
        size > 48
}

/**
 * Extrae una paleta dominante/secundaria armoniosa desde la portada actual usando Coil 3 + Palette.
 * Garantiza contraste seguro mezclando sutilmente con la paleta oficial AQUA NOVA – MIDNIGHT.
 */
@Composable
fun rememberArtworkPalette(
    artworkUri: String?,
    enabled: Boolean,
    fallbackAccentHex: Long? = null,
    themeMode: ThemeMode = ThemeMode.OBSIDIAN,
): ArtworkPalette {
    val context = LocalContext.current
    val baseSpec = remember(themeMode) { themePaletteFor(themeMode) }
    val themeDefault = remember(baseSpec) {
        ArtworkPalette(
            primary = baseSpec.accentA,
            secondary = baseSpec.accentB,
            softPrimary = baseSpec.softA,
            softSecondary = baseSpec.softB,
            deepPrimary = baseSpec.deepA,
            deepSecondary = baseSpec.deepB,
            isFromArtwork = false,
        )
    }
    var rawPalette by remember { mutableStateOf(themeDefault) }

    LaunchedEffect(artworkUri, enabled, fallbackAccentHex, themeMode) {
        if (!enabled) {
            rawPalette = themeDefault
            return@LaunchedEffect
        }
        val uri = artworkUri?.trim().orEmpty()
        if (uri.isEmpty()) {
            rawPalette = fallbackPalette(fallbackAccentHex, themeDefault)
            return@LaunchedEffect
        }
        val cacheKey = "${themeMode.name}|$uri"
        artworkPaletteCache[cacheKey]?.let { cached ->
            rawPalette = cached
            return@LaunchedEffect
        }
        val extracted = extractPaletteFromUri(context.applicationContext, uri, baseSpec)
            ?: fallbackPalette(fallbackAccentHex, themeDefault)
        artworkPaletteCache[cacheKey] = extracted
        rawPalette = extracted
    }

    val spec = tween<Color>(durationMillis = 750)
    val primary by animateColorAsState(rawPalette.primary, spec, label = "art_primary")
    val secondary by animateColorAsState(rawPalette.secondary, spec, label = "art_secondary")
    val softPrimary by animateColorAsState(rawPalette.softPrimary, spec, label = "art_soft_primary")
    val softSecondary by animateColorAsState(rawPalette.softSecondary, spec, label = "art_soft_secondary")
    val deepPrimary by animateColorAsState(rawPalette.deepPrimary, spec, label = "art_deep_primary")
    val deepSecondary by animateColorAsState(rawPalette.deepSecondary, spec, label = "art_deep_secondary")

    return ArtworkPalette(
        primary = primary,
        secondary = secondary,
        softPrimary = softPrimary,
        softSecondary = softSecondary,
        deepPrimary = deepPrimary,
        deepSecondary = deepSecondary,
        isFromArtwork = rawPalette.isFromArtwork,
    )
}

private fun fallbackPalette(accentHex: Long?, themeDefault: ArtworkPalette): ArtworkPalette {
    if (accentHex == null) return themeDefault
    val accent = Color(accentHex)
    val blended = keepRichDarkAccent(accent, themeDefault.primary, 0.45f)
    return ArtworkPalette(
        primary = blended,
        secondary = lerp(themeDefault.secondary, accent, 0.22f),
        softPrimary = lerp(blended, Color.White, 0.36f),
        softSecondary = lerp(themeDefault.softSecondary, accent, 0.18f),
        deepPrimary = lerp(themeDefault.deepPrimary, blended, 0.34f),
        deepSecondary = themeDefault.deepSecondary,
        isFromArtwork = false,
    )
}

private suspend fun extractPaletteFromUri(
    context: Context,
    uri: String,
    baseSpec: ThemePaletteSpec,
): ArtworkPalette? =
    withContext(Dispatchers.IO) {
        runCatching {
            val loader = SingletonImageLoader.get(context)
            val request = ImageRequest.Builder(context)
                .data(uri)
                .size(128)
                .allowHardware(false)
                .build()
            val result = loader.execute(request) as? SuccessResult ?: return@runCatching null
            val bitmap: Bitmap = result.image.toBitmap()
            if (bitmap.width < 2 || bitmap.height < 2) return@runCatching null
            val palette = Palette.from(bitmap)
                .maximumColorCount(16)
                .resizeBitmapArea(96 * 96)
                .generate()

            val primaryRgb = palette.vibrantSwatch?.rgb
                ?: palette.dominantSwatch?.rgb
                ?: palette.lightVibrantSwatch?.rgb
                ?: return@runCatching null

            val secondaryRgb = listOfNotNull(
                palette.mutedSwatch?.rgb,
                palette.lightVibrantSwatch?.rgb,
                palette.darkVibrantSwatch?.rgb,
                palette.dominantSwatch?.rgb,
            ).firstOrNull { rgb -> colorDistance(rgb, primaryRgb) > 48 }
                ?: primaryRgb

            val rawPrimary = Color(primaryRgb)
            val rawSecondary = Color(secondaryRgb)

            // Mezcla equilibrada con la identidad del tema seleccionado
            val tunedPrimary = keepRichDarkAccent(rawPrimary, baseSpec.accentA, 0.56f)
            val tunedSecondary = keepRichDarkAccent(
                if (secondaryRgb == primaryRgb) lerp(rawPrimary, baseSpec.accentB, 0.48f) else rawSecondary,
                baseSpec.accentB,
                0.56f,
            )

            ArtworkPalette(
                primary = tunedPrimary,
                secondary = tunedSecondary,
                softPrimary = lerp(tunedPrimary, Color.White, 0.38f),
                softSecondary = lerp(tunedSecondary, Color.White, 0.38f),
                deepPrimary = lerp(baseSpec.deepBaseColor, tunedPrimary, 0.36f),
                deepSecondary = lerp(baseSpec.deepBaseColor, tunedSecondary, 0.34f),
                isFromArtwork = true,
            )
        }.getOrNull()
    }

private fun keepRichDarkAccent(extracted: Color, fallback: Color, weight: Float): Color {
    val lum = extracted.luminance()
    val balanced = when {
        lum < 0.08f -> lerp(extracted, fallback, 0.55f)
        lum > 0.82f -> lerp(extracted, MidnightBlue, 0.38f)
        else -> lerp(fallback, extracted, weight)
    }
    return balanced.copy(alpha = 1f)
}

private fun colorDistance(rgbA: Int, rgbB: Int): Int {
    val dr = ((rgbA shr 16) and 0xFF) - ((rgbB shr 16) and 0xFF)
    val dg = ((rgbA shr 8) and 0xFF) - ((rgbB shr 8) and 0xFF)
    val db = (rgbA and 0xFF) - (rgbB and 0xFF)
    return kotlin.math.abs(dr) + kotlin.math.abs(dg) + kotlin.math.abs(db)
}
