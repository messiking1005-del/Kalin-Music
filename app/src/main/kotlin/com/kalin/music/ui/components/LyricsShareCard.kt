package com.kalin.music.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.kalin.music.data.db.SongEntity
import com.kalin.music.ui.theme.ArtworkPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

/**
 * Genera una tarjeta vertical 1080×1350 estilo Glassmorphism + Grain con las frases
 * elegidas de la letra y la comparte usando FileProvider (cero permisos de almacenamiento).
 */
suspend fun shareLyricCard(
    context: Context,
    song: SongEntity,
    lyricLines: List<String>,
    palette: ArtworkPalette,
): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        val cleanLines = lyricLines.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
        if (cleanLines.isEmpty()) error("Selecciona al menos una frase de la letra.")

        val coverBitmap = loadArtworkBitmap(context, song.artworkUri)
        val card = renderLyricCardBitmap(song, cleanLines, palette, coverBitmap)

        val dir = File(context.cacheDir, "shared_cards").apply { if (!exists()) mkdirs() }
        val file = File(dir, "kalin_lyric_card.png")
        FileOutputStream(file).use { out ->
            card.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        card.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "\"${song.title}\" — ${song.artist} · Kalin Music 503")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Compartir tarjeta de letra").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

private suspend fun loadArtworkBitmap(context: Context, artworkUri: String?): Bitmap? {
    val uri = artworkUri?.trim().orEmpty()
    if (uri.isEmpty()) return null
    return runCatching {
        val loader = SingletonImageLoader.get(context)
        val req = ImageRequest.Builder(context)
            .data(uri)
            .size(320)
            .allowHardware(false)
            .build()
        (loader.execute(req) as? SuccessResult)?.image?.toBitmap()
    }.getOrNull()
}

private fun renderLyricCardBitmap(
    song: SongEntity,
    lines: List<String>,
    palette: ArtworkPalette,
    coverBitmap: Bitmap?,
): Bitmap {
    val w = 1080
    val h = 1350
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val deepA = palette.deepPrimary.toArgb()
    val deepB = palette.deepSecondary.toArgb()
    val accentA = palette.primary.toArgb()
    val accentB = palette.secondary.toArgb()
    val softB = palette.softSecondary.toArgb()

    // 1. Fondo Gradient Mesh suave
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(deepA, AndroidColor.rgb(0, 8, 34), deepB),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    orbPaint.shader = RadialGradient(
        w * 0.18f, h * 0.22f, w * 0.72f,
        intArrayOf(withAlpha(accentA, 150), AndroidColor.TRANSPARENT),
        null, Shader.TileMode.CLAMP,
    )
    canvas.drawCircle(w * 0.18f, h * 0.22f, w * 0.72f, orbPaint)

    orbPaint.shader = RadialGradient(
        w * 0.86f, h * 0.78f, w * 0.78f,
        intArrayOf(withAlpha(accentB, 145), AndroidColor.TRANSPARENT),
        null, Shader.TileMode.CLAMP,
    )
    canvas.drawCircle(w * 0.86f, h * 0.78f, w * 0.78f, orbPaint)

    // 2. Textura sutil de grano cinematográfico
    val rng = Random(song.id.hashCode() + 503)
    val grainPaint = Paint()
    repeat(3200) {
        val x = rng.nextInt(w).toFloat()
        val y = rng.nextInt(h).toFloat()
        val bright = rng.nextBoolean()
        grainPaint.color = if (bright) AndroidColor.argb(20, 255, 255, 255) else AndroidColor.argb(22, 0, 0, 0)
        canvas.drawRect(x, y, x + 2.5f, y + 2.5f, grainPaint)
    }

    // 3. Tarjeta central Glassmorphism
    val cardRect = RectF(78f, 156f, w - 78f, h - 156f)
    val cardRadius = 56f
    val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
            intArrayOf(AndroidColor.argb(72, 255, 255, 255), AndroidColor.argb(38, 0, 12, 59)),
            null, Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRoundRect(cardRect, cardRadius, cardRadius, glassFill)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
        shader = LinearGradient(
            cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
            intArrayOf(withAlpha(softB, 210), AndroidColor.argb(90, 255, 255, 255), withAlpha(accentA, 190)),
            null, Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRoundRect(cardRect, cardRadius, cardRadius, borderPaint)

    // 4. Mini portada + título y artista
    val artRect = RectF(142f, 224f, 290f, 372f)
    val artClip = android.graphics.Path().apply { addRoundRect(artRect, 28f, 28f, android.graphics.Path.Direction.CW) }
    canvas.save()
    canvas.clipPath(artClip)
    if (coverBitmap != null && !coverBitmap.isRecycled) {
        canvas.drawBitmap(coverBitmap, null, artRect, Paint(Paint.FILTER_BITMAP_FLAG))
    } else {
        val fallbackArt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(artRect.left, artRect.top, artRect.right, artRect.bottom, accentA, accentB, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(artRect, fallbackArt)
    }
    canvas.restore()

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 42f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(215, 212, 226, 238)
        textSize = 32f
        typeface = Typeface.DEFAULT
    }
    val safeTitle = if (song.title.length > 26) song.title.take(25) + "…" else song.title
    val safeArtist = if (song.artist.length > 30) song.artist.take(29) + "…" else song.artist
    canvas.drawText(safeTitle, 326f, 286f, titlePaint)
    canvas.drawText(safeArtist, 326f, 336f, artistPaint)

    // 5. Frases de la letra seleccionadas (centradas verticalmente dentro de la tarjeta)
    val quoteText = lines.joinToString("\n\n")
    val lyricSize = when {
        quoteText.length > 150 -> 44f
        quoteText.length > 90 -> 52f
        else -> 60f
    }
    val lyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = lyricSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(20f, 0f, 4f, withAlpha(accentB, 140))
    }
    val textWidth = (cardRect.width() - 128f).toInt()
    val staticLayout = StaticLayout.Builder
        .obtain(quoteText, 0, quoteText.length, lyricPaint, textWidth)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(10f, 1.08f)
        .build()

    val lyricTop = (430f + ((1050f - 430f) - staticLayout.height) / 2f).coerceAtLeast(430f)
    canvas.save()
    canvas.translate(cardRect.left + 64f, lyricTop)
    staticLayout.draw(canvas)
    canvas.restore()

    // 6. Pie de marca limpio
    val footerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(70, 255, 255, 255)
        strokeWidth = 2f
    }
    canvas.drawLine(142f, 1084f, w - 142f, 1084f, footerLinePaint)

    val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = softB
        textSize = 30f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.08f
    }
    canvas.drawText("KALIN MUSIC 503", 142f, 1138f, brandPaint)

    val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(180, 212, 226, 238)
        textSize = 26f
        textAlign = Paint.Align.RIGHT
    }
    canvas.drawText("Letra destacada", w - 142f, 1138f, tagPaint)

    return bmp
}

private fun withAlpha(color: Int, alpha: Int): Int =
    AndroidColor.argb(alpha.coerceIn(0, 255), AndroidColor.red(color), AndroidColor.green(color), AndroidColor.blue(color))
