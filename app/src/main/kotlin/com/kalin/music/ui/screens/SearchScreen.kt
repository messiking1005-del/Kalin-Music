package com.kalin.music.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kalin.music.data.db.PlaylistWithSongs
import com.kalin.music.data.db.SearchHistoryEntity
import com.kalin.music.data.db.SongEntity
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.components.ArtworkImage
import com.kalin.music.ui.components.EmptyStateCard
import com.kalin.music.ui.components.SectionHeader
import com.kalin.music.ui.components.SongRow

@Composable
fun SearchScreen(
    query: String,
    allSongs: List<SongEntity>,
    playlists: List<PlaylistWithSongs>,
    history: List<SearchHistoryEntity>,
    playback: PlaybackUiState,
    showAudioBadges: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onDeleteHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onToggleLike: (SongEntity) -> Unit,
    onPlayNext: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    contentBottomPadding: Dp,
) {
    val q = query.trim()
    val matchingSongs = remember(allSongs, q) {
        if (q.isEmpty()) emptyList()
        else allSongs.filter {
            it.title.contains(q, true) ||
                it.artist.contains(q, true) ||
                it.album.contains(q, true) ||
                it.genre.contains(q, true)
        }
    }
    val matchingPlaylists = remember(playlists, q) {
        if (q.isEmpty()) emptyList()
        else playlists.filter {
            it.playlist.name.contains(q, true) || it.playlist.description.contains(q, true)
        }
    }

    val moods = listOf(
        Triple("Ambient", "Deep electric pads", listOf(Color(0xFF04249B), Color(0xFF030615))),
        Triple("Lo-Fi", "Midnight cobalt tape", listOf(Color(0xFF0D62E4), Color(0xFF061124))),
        Triple("Electronic", "Crisp neon cyan", listOf(Color(0xFF159DEE), Color(0xFF071A38))),
        Triple("Chillwave", "Arctic ice echoes", listOf(Color(0xFF1759A2), Color(0xFF050D22))),
        Triple("Acoustic", "Chrome morning tones", listOf(Color(0xFF3CC1E7), Color(0xFF091C5B))),
        Triple("Local", "Imported device audio", listOf(Color(0xFF3854B8), Color(0xFF040B1F))),
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A225A).copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    )
                )
            ),
        contentPadding = PaddingValues(bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                com.kalin.music.ui.components.GlowingOutlinedText(
                    text = "Search",
                    style = MaterialTheme.typography.headlineLarge,
                    fillColor = com.kalin.music.ui.theme.ChromeSilver,
                    glowColor = com.kalin.music.ui.theme.ElectricCyan,
                    strokeWidthDp = 1.6.dp,
                    glowRadius = 14f,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Songs, artists, albums, or moods...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitQuery(query) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input_field"),
                )
            }
        }

        if (q.isEmpty()) {
            if (history.isNotEmpty()) {
                item {
                    SectionHeader(title = "Recent Searches", actionLabel = "Clear", onAction = onClearHistory)
                }
                items(history, key = { it.query }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSubmitQuery(entry.query) }
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = entry.query,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onDeleteHistoryItem(entry.query) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove ${entry.query}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            item { SectionHeader(title = "Browse Moods & Genres") }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    moods.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { (title, sub, colors) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Brush.linearGradient(colors))
                                        .clickable { onSubmitQuery(title) }
                                        .padding(14.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.align(Alignment.BottomStart),
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.78f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (matchingSongs.isEmpty() && matchingPlaylists.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        EmptyStateCard(
                            title = "No results for \"$q\"",
                            subtitle = "Try searching another title, artist, album, or import audio files from your device in Library.",
                            icon = Icons.Rounded.Search,
                        )
                    }
                }
            } else {
                if (matchingPlaylists.isNotEmpty()) {
                    item { SectionHeader(title = "Playlists") }
                    items(matchingPlaylists, key = { "pl_${it.playlist.id}" }) { pw ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(pw.playlist.id) }
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtworkImage(
                                artworkUri = pw.playlist.artworkUri,
                                contentDescription = pw.playlist.name,
                                accentHex = pw.playlist.accentHex,
                                cornerRadius = 12.dp,
                                modifier = Modifier.size(52.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(pw.playlist.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${pw.songs.size} track(s)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (matchingSongs.isNotEmpty()) {
                    item { SectionHeader(title = "Tracks (${matchingSongs.size})") }
                    items(matchingSongs, key = { it.id }) { song ->
                        Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                            SongRow(
                                song = song,
                                isCurrent = playback.currentSong?.id == song.id,
                                isPlaying = playback.isPlaying,
                                showAudioBadge = showAudioBadges,
                                onClick = {
                                    onSubmitQuery(q)
                                    onPlaySong(song, matchingSongs)
                                },
                                onToggleLike = { onToggleLike(song) },
                                onPlayNext = { onPlayNext(song) },
                                onAddToPlaylist = { onAddToPlaylist(song) },
                            )
                        }
                    }
                }
            }
        }
    }
}
