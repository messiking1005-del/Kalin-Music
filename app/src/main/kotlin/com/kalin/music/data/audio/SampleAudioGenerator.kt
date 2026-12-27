package com.kalin.music.data.audio

import android.content.Context
import android.net.Uri
import com.kalin.music.data.db.LyricsEntity
import com.kalin.music.data.db.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Generates real playable stereo 16-bit 44.1kHz WAV ambient/electronic audio files locally
 * so the player, seek bar, equalizer, bass boost, reverb, and speed controls all produce
 * real musical audio out of the box alongside imported device audio files.
 */
object SampleAudioGenerator {

    private data class TrackSpec(
        val id: String,
        val fileName: String,
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val durationSec: Int,
        val rootMidi: Int,
        val tempoBpm: Double,
        val chords: List<List<Int>>,
        val melody: List<Int>,
        val accentHex: Long,
        val artworkDrawable: String,
        val liked: Boolean,
        val lrc: String,
    )

    private const val SAMPLE_RATE = 22050
    private const val CHANNELS = 2

    private val specs = listOf(
        TrackSpec(
            id = "sample_obsidian_drift",
            fileName = "obsidian_drift.wav",
            title = "Obsidian Drift",
            artist = "Kalin Synth Lab",
            album = "Midnight Frequencies",
            genre = "Ambient",
            durationSec = 36,
            rootMidi = 50, // D3
            tempoBpm = 80.0,
            chords = listOf(
                listOf(0, 3, 7, 10),
                listOf(8, 12, 15, 19),
                listOf(5, 8, 12, 15),
                listOf(7, 10, 14, 17),
            ),
            melody = listOf(12, 15, 14, 10, 12, 19, 17, 15),
            accentHex = 0xFF159DEEL,
            artworkDrawable = "img_cover_midnight",
            liked = true,
            lrc = """
                [00:00.00]Soft static breathing in the neon blue room
                [00:05.50]Obsidian ripples moving slow through the gloom
                [00:11.00]Hold on the warm chord, let the low end glow
                [00:16.50]Every frequency drifts where the quiet waves flow
                [00:22.00]Glass notes falling gently out of the air
                [00:27.50]Midnight turns weightless with nothing to spare
                [00:32.00]Fade into silence, let the needle spin on
            """.trimIndent(),
        ),
        TrackSpec(
            id = "sample_velvet_rain",
            fileName = "velvet_rain.wav",
            title = "Velvet Rain (Lo-Fi)",
            artist = "Nocturne Tape",
            album = "After Hours Arcade",
            genre = "Lo-Fi",
            durationSec = 34,
            rootMidi = 48, // C3
            tempoBpm = 84.0,
            chords = listOf(
                listOf(0, 4, 7, 11),
                listOf(9, 12, 16, 19),
                listOf(5, 9, 12, 16),
                listOf(7, 11, 14, 17),
            ),
            melody = listOf(16, 14, 12, 11, 14, 12, 9, 12),
            accentHex = 0xFF0D62E4L,
            artworkDrawable = "img_cover_velvet",
            liked = true,
            lrc = """
                [00:00.00]Amber streetlamps painting puddles down the lane
                [00:05.00]Warm tape hiss blending softly with the rain
                [00:10.50]Blue neon lights reflect past the corner cafe
                [00:16.00]Let the city keep humming while the chords replay
                [00:21.50]Midnight reflections shimmer electric and gold
                [00:27.00]Slow down the heartbeat as the quiet unfolds
            """.trimIndent(),
        ),
        TrackSpec(
            id = "sample_prism_horizon",
            fileName = "prism_horizon.wav",
            title = "Prism Horizon",
            artist = "Glass Refraction",
            album = "Refracted Tones",
            genre = "Electronic",
            durationSec = 32,
            rootMidi = 55, // G3
            tempoBpm = 96.0,
            chords = listOf(
                listOf(0, 4, 7, 14),
                listOf(7, 11, 14, 19),
                listOf(9, 12, 16, 19),
                listOf(5, 9, 12, 16),
            ),
            melody = listOf(12, 16, 19, 23, 19, 16, 14, 12),
            accentHex = 0xFF3CC1E7L,
            artworkDrawable = "img_cover_prism",
            liked = false,
            lrc = """
                [00:00.00]One white beam resting on the matte dark slate
                [00:05.00]Cyan and silver begin to separate
                [00:10.00]Clear glass turns floating harmonics to light
                [00:15.50]Bright pulses echo softly into the night
                [00:21.00]Shimmering edges on a calm horizon line
                [00:26.50]Every single chord aligned in real time
            """.trimIndent(),
        ),
        TrackSpec(
            id = "sample_lavender_echoes",
            fileName = "lavender_echoes.wav",
            title = "Arctic Echoes",
            artist = "Kalin Synth Lab",
            album = "Midnight Frequencies",
            genre = "Chillwave",
            durationSec = 36,
            rootMidi = 53, // F3
            tempoBpm = 76.0,
            chords = listOf(
                listOf(0, 4, 7, 11),
                listOf(2, 5, 9, 12),
                listOf(9, 12, 16, 19),
                listOf(7, 10, 14, 17),
            ),
            melody = listOf(11, 12, 16, 14, 12, 11, 9, 7),
            accentHex = 0xFF1759A2L,
            artworkDrawable = "img_cover_midnight",
            liked = false,
            lrc = """
                [00:00.00]Echoes returning from a distant hall
                [00:06.00]Soft cyan glow drifting across the wall
                [00:12.00]Analog warmth held steady in the mix
                [00:18.00]Subtle vinyl air and gentle clockwork ticks
                [00:24.00]Turn up the reverb, feel the space expand
                [00:30.00]Music made to wander at your own command
            """.trimIndent(),
        ),
        TrackSpec(
            id = "sample_neon_transit",
            fileName = "neon_transit.wav",
            title = "Neon Transit 503",
            artist = "Nocturne Tape",
            album = "After Hours Arcade",
            genre = "Electronic",
            durationSec = 30,
            rootMidi = 45, // A2
            tempoBpm = 108.0,
            chords = listOf(
                listOf(0, 3, 7, 10),
                listOf(5, 8, 12, 15),
                listOf(3, 7, 10, 14),
                listOf(7, 10, 14, 17),
            ),
            melody = listOf(12, 15, 19, 15, 17, 14, 12, 10),
            accentHex = 0xFF3854B8L,
            artworkDrawable = "img_cover_velvet",
            liked = true,
            lrc = """
                [00:00.00]Late train sliding underneath the avenue
                [00:04.50]Bassline bouncing off the window view
                [00:09.50]Electric cyan flickering between the rails
                [00:14.50]Warm synth pads riding out the steel-track trails
                [00:19.50]Next stop quiet, headphones locked in tight
                [00:24.50]Rolling smoothly through the neon night
            """.trimIndent(),
        ),
        TrackSpec(
            id = "sample_slate_morning",
            fileName = "slate_morning.wav",
            title = "Slate Morning",
            artist = "Glass Refraction",
            album = "Refracted Tones",
            genre = "Acoustic",
            durationSec = 32,
            rootMidi = 52, // E3
            tempoBpm = 72.0,
            chords = listOf(
                listOf(0, 4, 7, 11),
                listOf(4, 7, 11, 14),
                listOf(5, 9, 12, 16),
                listOf(0, 4, 7, 11),
            ),
            melody = listOf(16, 14, 11, 12, 16, 19, 16, 14),
            accentHex = 0xFF159DEEL,
            artworkDrawable = "img_cover_prism",
            liked = false,
            lrc = """
                [00:00.00]First pale sunlight brushes on the floor
                [00:05.50]Soft arpeggios drifting through the open door
                [00:11.00]Stillness settles over every silver tone
                [00:16.50]Peaceful morning listening all on your own
                [00:22.00]Breathe in the quiet as the colors rise
                [00:27.00]Clear blue notes beneath the waking skies
            """.trimIndent(),
        ),
    )

    suspend fun ensureSamples(context: Context): Pair<List<SongEntity>, List<LyricsEntity>> =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "samples").apply { mkdirs() }
            val pkg = context.packageName
            val songs = mutableListOf<SongEntity>()
            val lyrics = mutableListOf<LyricsEntity>()

            for ((index, spec) in specs.withIndex()) {
                val outFile = File(dir, spec.fileName)
                if (!outFile.exists() || outFile.length() < 1024L) {
                    writeSynthWav(outFile, spec)
                }
                val artworkResUri = "android.resource://$pkg/drawable/${spec.artworkDrawable}"
                songs.add(
                    SongEntity(
                        id = spec.id,
                        title = spec.title,
                        artist = spec.artist,
                        album = spec.album,
                        durationMs = spec.durationSec * 1000L,
                        uri = Uri.fromFile(outFile).toString(),
                        artworkUri = artworkResUri,
                        genre = spec.genre,
                        formatLabel = "WAV",
                        sampleRateHz = SAMPLE_RATE,
                        bitrateKbps = (SAMPLE_RATE * CHANNELS * 16) / 1000,
                        year = 2026,
                        liked = spec.liked,
                        isBuiltInSample = true,
                        playCount = (specs.size - index),
                        lastPlayedAt = if (index < 3) System.currentTimeMillis() - index * 3_600_000L else 0L,
                        addedAt = System.currentTimeMillis() - index * 86_400_000L,
                        accentHex = spec.accentHex,
                    )
                )
                lyrics.add(
                    LyricsEntity(
                        songId = spec.id,
                        syncedLrc = spec.lrc,
                        source = "Muestra integrada",
                    )
                )
            }
            songs to lyrics
        }

    fun getSamplesDiskBytes(context: Context): Long {
        val dir = File(context.filesDir, "samples")
        if (!dir.exists()) return 0L
        return dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private fun writeSynthWav(file: File, spec: TrackSpec) {
        val totalFrames = SAMPLE_RATE * spec.durationSec
        val dataBytes = totalFrames * CHANNELS * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataBytes)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(CHANNELS.toShort())
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * CHANNELS * 2)
            putShort((CHANNELS * 2).toShort())
            putShort(16) // bits per sample
            put("data".toByteArray())
            putInt(dataBytes)
        }.array()

        val beatDuration = 60.0 / spec.tempoBpm
        val chordDuration = beatDuration * 4.0
        val noteDuration = beatDuration * 0.5
        val chunkFrames = 2048
        val chunkBuf = ByteArray(chunkFrames * CHANNELS * 2)
        val bb = ByteBuffer.wrap(chunkBuf).order(ByteOrder.LITTLE_ENDIAN)

        BufferedOutputStream(FileOutputStream(file), 65536).use { out ->
            out.write(header)
            var frame = 0
            val fadeOutStart = totalFrames - SAMPLE_RATE * 2
            val fadeInEnd = SAMPLE_RATE / 2

            while (frame < totalFrames) {
                val count = minOf(chunkFrames, totalFrames - frame)
                bb.clear()
                for (i in 0 until count) {
                    val idx = frame + i
                    val t = idx.toDouble() / SAMPLE_RATE

                    val chordIdx = ((t / chordDuration).toInt()) % spec.chords.size
                    val chordLocalT = t % chordDuration
                    val chord = spec.chords[chordIdx]

                    // Warm pad envelope
                    val padEnv = (sin(PI * (chordLocalT / chordDuration))).coerceIn(0.0, 1.0).pow(0.45)
                    var leftPad = 0.0
                    var rightPad = 0.0
                    for (nIdx in chord.indices) {
                        val freq = midiToFreq(spec.rootMidi + chord[nIdx])
                        val phase = 2.0 * PI * freq * t
                        val detunePhase = 2.0 * PI * (freq * 1.003) * t
                        val wave = sin(phase) + 0.35 * sin(phase * 2.0) * 0.4
                        val detuned = sin(detunePhase) + 0.3 * sin(detunePhase * 2.0) * 0.4
                        val pan = if (nIdx % 2 == 0) 0.65 else 0.35
                        leftPad += wave * pan + detuned * (1.0 - pan) * 0.3
                        rightPad += detuned * (1.0 - pan) + wave * pan * 0.3
                    }
                    leftPad *= 0.095 * padEnv
                    rightPad *= 0.095 * padEnv

                    // Sub bass pulse
                    val bassFreq = midiToFreq(spec.rootMidi + chord[0] - 12)
                    val beatT = t % beatDuration
                    val bassEnv = exp(-beatT * 2.4)
                    val bass = sin(2.0 * PI * bassFreq * t) * 0.22 * (0.45 + 0.55 * bassEnv)

                    // Soft bell/pluck arpeggio melody
                    val noteStep = (t / noteDuration).toInt()
                    val noteLocalT = t % noteDuration
                    val melMidi = spec.rootMidi + spec.melody[noteStep % spec.melody.size]
                    val melFreq = midiToFreq(melMidi)
                    val melEnv = (1.0 - exp(-noteLocalT * 90.0)) * exp(-noteLocalT * 5.2)
                    val melWave = (sin(2.0 * PI * melFreq * t) + 0.25 * sin(4.0 * PI * melFreq * t)) * 0.13 * melEnv

                    // Gentle percussion pulse on beats for higher tempo tracks
                    var kick = 0.0
                    if (spec.tempoBpm >= 82.0 && beatT < 0.16) {
                        val kFreq = 52.0 + 75.0 * exp(-beatT * 36.0)
                        kick = sin(2.0 * PI * kFreq * beatT) * exp(-beatT * 22.0) * 0.24
                    }

                    // Subtle stereo width & gentle master envelope
                    val masterFadeIn = if (idx < fadeInEnd) idx.toDouble() / fadeInEnd else 1.0
                    val masterFadeOut = if (idx > fadeOutStart) {
                        ((totalFrames - idx).toDouble() / (totalFrames - fadeOutStart)).coerceIn(0.0, 1.0)
                    } else 1.0
                    val master = masterFadeIn * masterFadeOut

                    val lSample = ((leftPad + bass + kick + melWave * 1.1) * master).coerceIn(-0.95, 0.95)
                    val rSample = ((rightPad + bass + kick + melWave * 0.85) * master).coerceIn(-0.95, 0.95)
                    bb.putShort((lSample * 32767.0).toInt().toShort())
                    bb.putShort((rSample * 32767.0).toInt().toShort())
                }
                out.write(chunkBuf, 0, count * CHANNELS * 2)
                frame += count
            }
        }
    }
}
