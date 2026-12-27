package com.kalin.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.kalin.music.R
import com.kalin.music.data.db.PlaylistWithSongs
import com.kalin.music.data.db.SongEntity
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.components.ArtworkImage
import com.kalin.music.ui.components.AudioFormatBadge
import com.kalin.music.ui.components.SectionHeader
import com.kalin.music.ui.components.SongRow

@Composable
fun HomeScreen(
    allSongs: List<SongEntity>,
    recentSongs: List<SongEntity>,
    playlists: List<PlaylistWithSongs>,
    selectedMood: String,
    playback: PlaybackUiState,
    showAudioBadges: Boolean,
    onSelectMood: (String) -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onPlayAll: (List<SongEntity>, Boolean) -> Unit,
    onToggleLike: (SongEntity) -> Unit,
    onPlayNext: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenLibrary: () -> Unit,
    contentBottomPadding: androidx.compose.ui.unit.Dp,
) {
    val moods = listOf("All", "Liked", "Ambient", "Lo-Fi", "Electronic", "Local")
    val filteredSongs = remember(allSongs, selectedMood) {
        when (selectedMood) {
            "All" -> allSongs
            "Liked" -> allSongs.filter { it.liked }
            "Local" -> allSongs.filter { !it.isBuiltInSample }
            else -> allSongs.filter { it.genre.equals(selectedMood, ignoreCase = true) }
        }
    }
    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_studio) else null
    val logoPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_kalin_logo) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A225A).copy(alpha = 0.72f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    )
                )
            ),
        contentPadding = PaddingValues(bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Header + Top Quick Action with Kalin Music 503 emblem
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 12.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AsyncImage(
                        model = R.drawable.img_kalin_logo,
                        contentDescription = "Kalin Music 503 Logo",
                        placeholder = logoPreview,
                        error = logoPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                1.5.dp,
                                Brush.linearGradient(
                                    listOf(com.kalin.music.ui.theme.NeonAqua, com.kalin.music.ui.theme.CobaltNeon)
                                ),
                                RoundedCornerShape(14.dp),
                            ),
                    )
                    Column {
                        com.kalin.music.ui.components.GlowingOutlinedText(
                            text = "KALIN MUSIC 503",
                            style = MaterialTheme.typography.labelMedium,
                            fillColor = com.kalin.music.ui.theme.NeonAqua,
                            glowColor = com.kalin.music.ui.theme.ElectricCyan,
                            strokeWidthDp = 1.dp,
                            glowRadius = 10f,
                        )
                        com.kalin.music.ui.components.GlowingOutlinedText(
                            text = "Listen Deep",
                            style = MaterialTheme.typography.headlineLarge,
                            fillColor = com.kalin.music.ui.theme.ChromeSilver,
                            glowColor = com.kalin.music.ui.theme.ElectricCyan,
                            strokeWidthDp = 1.8.dp,
                            glowRadius = 16f,
                        )
                    }
                }
                IconButton(
                    onClick = onOpenEqualizer,
                    modifier = Modifier.testTag("home_eq_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.2.dp, com.kalin.music.ui.theme.NeonAqua.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = "Open equalizer",
                            tint = com.kalin.music.ui.theme.NeonAqua,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Studio Hero Card with neon cyan-cobalt rim glow
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(194.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(
                            listOf(
                                com.kalin.music.ui.theme.NeonAqua.copy(alpha = 0.85f),
                                com.kalin.music.ui.theme.CobaltNeon.copy(alpha = 0.5f),
                                com.kalin.music.ui.theme.NeonAqua.copy(alpha = 0.65f),
                            )
                        ),
                        RoundedCornerShape(26.dp),
                    )
                    .clickable {
                        if (allSongs.isNotEmpty()) onPlayAll(allSongs, false)
                    },
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_studio,
                    contentDescription = "Kalin Music 503 neon studio",
                    placeholder = heroPreview,
                    error = heroPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xF0030615),
                                    Color(0xB8091C5B),
                                    Color(0x3304249B),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioFormatBadge(label = "HI-RES", accentColor = com.kalin.music.ui.theme.NeonAqua)
                        AudioFormatBadge(label = "${allSongs.size} TRACKS", accentColor = com.kalin.music.ui.theme.CobaltNeon)
                    }
                    Column {
                        com.kalin.music.ui.components.GlowingOutlinedText(
                            text = "Midnight Session",
                            style = MaterialTheme.typography.headlineMedium,
                            fillColor = Color.White,
                            glowColor = com.kalin.music.ui.theme.ElectricCyan,
                            strokeWidthDp = 1.6.dp,
                            glowRadius = 14f,
                        )
                        Text(
                            text = "Synced lyrics, 5-band DSP equalizer & zero ads.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = com.kalin.music.ui.theme.ChromeSilver.copy(alpha = 0.88f),
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPlayAll(allSongs, false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = com.kalin.music.ui.theme.CobaltNeon,
                                    contentColor = Color.White,
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .border(1.dp, com.kalin.music.ui.theme.NeonAqua.copy(alpha = 0.7f), CircleShape)
                                    .testTag("home_play_all_button"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play All")
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0x440D62E4),
                                modifier = Modifier
                                    .border(1.dp, com.kalin.music.ui.theme.NeonAqua.copy(alpha = 0.45f), CircleShape)
                                    .clip(CircleShape)
                                    .clickable { onPlayAll(allSongs, true) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = com.kalin.music.ui.theme.NeonAqua, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Shuffle", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mood Filter Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(moods) { mood ->
                    val selected = mood == selectedMood
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMood(mood) },
                        label = { Text(mood) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier.testTag("mood_chip_${mood.lowercase()}"),
                    )
                }
            }
        }

        // Speed Dial 2-column quick picks
        if (allSongs.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Speed Dial", actionLabel = "Library", onAction = onOpenLibrary)
                    val gridSongs = allSongs.take(4)
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        gridSongs.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { song ->
                                    val isCurrent = playback.currentSong?.id == song.id
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(
                                                1.dp,
                                                if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                                else MaterialTheme.colorScheme.outline,
                                                RoundedCornerShape(16.dp),
                                            )
                                            .clickable { onPlaySong(song, allSongs) },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(6.dp),
                                        ) {
                                            ArtworkImage(
                                                artworkUri = song.artworkUri,
                                                contentDescription = song.title,
                                                accentHex = song.accentHex,
                                                cornerRadius = 11.dp,
                                                modifier = Modifier.size(48.dp),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = song.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(end = 6.dp),
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Featured Playlists Row
        if (playlists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Your Mixes")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(playlists, key = { it.playlist.id }) { pw ->
                            Column(
                                modifier = Modifier
                                    .width(152.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onOpenPlaylist(pw.playlist.id) },
                            ) {
                                ArtworkImage(
                                    artworkUri = pw.playlist.artworkUri,
                                    contentDescription = pw.playlist.name,
                                    accentHex = pw.playlist.accentHex,
                                    cornerRadius = 18.dp,
                                    modifier = Modifier
                                        .size(152.dp)
                                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp)),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = pw.playlist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${pw.songs.size} tracks",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Filtered Tracks List
        item {
            SectionHeader(title = if (selectedMood == "All") "All Tracks" else "$selectedMood Tracks")
        }

        if (filteredSongs.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = if (selectedMood == "Local") {
                            "No imported device files yet. Open Library and tap Scan Device to add local music."
                        } else "No tracks match \"$selectedMood\" right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }
        } else {
            items(filteredSongs, key = { it.id }) { song ->
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    SongRow(
                        song = song,
                        isCurrent = playback.currentSong?.id == song.id,
                        isPlaying = playback.isPlaying,
                        showAudioBadge = showAudioBadges,
                        onClick = { onPlaySong(song, filteredSongs) },
                        onToggleLike = { onToggleLike(song) },
                        onPlayNext = { onPlayNext(song) },
                        onAddToPlaylist = { onAddToPlaylist(song) },
                    )
                }
            }
        }

        // Recently played section if present
        if (recentSongs.isNotEmpty() && selectedMood == "All") {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.height(4.dp))
                    SectionHeader(title = "Recently Played")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(recentSongs, key = { "recent_${it.id}" }) { song ->
                            Column(
                                modifier = Modifier
                                    .width(124.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onPlaySong(song, recentSongs) },
                            ) {
                                ArtworkImage(
                                    artworkUri = song.artworkUri,
                                    contentDescription = song.title,
                                    accentHex = song.accentHex,
                                    cornerRadius = 16.dp,
                                    modifier = Modifier.size(124.dp),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
