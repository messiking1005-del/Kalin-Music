package com.kalin.music.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kalin.music.data.db.LibraryFilter
import com.kalin.music.data.db.PlaylistEntity
import com.kalin.music.data.db.PlaylistWithSongs
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.db.SortOption
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.components.ArtworkImage
import com.kalin.music.ui.components.EmptyStateCard
import com.kalin.music.ui.components.PlaylistEditorDialog
import com.kalin.music.ui.components.SongRow

@Composable
fun LibraryScreen(
    allSongs: List<SongEntity>,
    likedSongs: List<SongEntity>,
    playlists: List<PlaylistWithSongs>,
    filter: LibraryFilter,
    sortOption: SortOption,
    isScanning: Boolean,
    playback: PlaybackUiState,
    showAudioBadges: Boolean,
    onSelectFilter: (LibraryFilter) -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onScanDeviceMusic: () -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onPlayAll: (List<SongEntity>, Boolean) -> Unit,
    onToggleLike: (SongEntity) -> Unit,
    onPlayNext: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    contentBottomPadding: Dp,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var selectedCollection by remember { mutableStateOf<Pair<String, List<SongEntity>>?>(null) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onScanDeviceMusic()
    }

    if (selectedCollection != null) {
        val (title, songs) = selectedCollection!!
        BackHandler { selectedCollection = null }
        CollectionSongsView(
            title = title,
            songs = songs,
            playback = playback,
            showAudioBadges = showAudioBadges,
            onBack = { selectedCollection = null },
            onPlaySong = onPlaySong,
            onPlayAll = onPlayAll,
            onToggleLike = onToggleLike,
            onPlayNext = onPlayNext,
            onAddToPlaylist = onAddToPlaylist,
            contentBottomPadding = contentBottomPadding,
        )
        return
    }

    val sortedSongs = remember(allSongs, sortOption) {
        when (sortOption) {
            SortOption.TITLE -> allSongs.sortedBy { it.title.lowercase() }
            SortOption.ARTIST -> allSongs.sortedBy { it.artist.lowercase() }
            SortOption.RECENT -> allSongs.sortedByDescending { it.addedAt }
            SortOption.PLAYS -> allSongs.sortedByDescending { it.playCount }
            SortOption.DURATION -> allSongs.sortedByDescending { it.durationMs }
        }
    }

    val albums = remember(allSongs) { allSongs.groupBy { it.album } }
    val artists = remember(allSongs) { allSongs.groupBy { it.artist } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A225A).copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    )
                )
            ),
        contentPadding = PaddingValues(bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 12.dp, top = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    com.kalin.music.ui.components.GlowingOutlinedText(
                        text = "Library",
                        style = MaterialTheme.typography.headlineLarge,
                        fillColor = com.kalin.music.ui.theme.ChromeSilver,
                        glowColor = com.kalin.music.ui.theme.ElectricCyan,
                        strokeWidthDp = 1.6.dp,
                        glowRadius = 14f,
                    )
                    Row {
                        IconButton(
                            onClick = onCreatePlaylistClick,
                            modifier = Modifier.testTag("library_create_playlist_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Create playlist")
                        }
                        Box {
                            IconButton(onClick = { sortMenuExpanded = true }) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort tracks")
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                            ) {
                                SortOption.entries.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.label) },
                                        onClick = {
                                            sortMenuExpanded = false
                                            onSelectSort(opt)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Device Audio Scanner Row
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = !isScanning) { permissionLauncher.launch(audioPermission) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Import Device Music", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Scan local MP3, FLAC, M4A, OPUS, and WAV files",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (isScanning) "Scanning" else "Scan",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Filter Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LibraryFilter.entries) { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { onSelectFilter(item) },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier.testTag("library_filter_${item.name.lowercase()}"),
                    )
                }
            }
        }

        when (filter) {
            LibraryFilter.SONGS -> {
                items(sortedSongs, key = { it.id }) { song ->
                    Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                        SongRow(
                            song = song,
                            isCurrent = playback.currentSong?.id == song.id,
                            isPlaying = playback.isPlaying,
                            showAudioBadge = showAudioBadges,
                            onClick = { onPlaySong(song, sortedSongs) },
                            onToggleLike = { onToggleLike(song) },
                            onPlayNext = { onPlayNext(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                        )
                    }
                }
            }

            LibraryFilter.LIKED -> {
                if (likedSongs.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(20.dp)) {
                            EmptyStateCard(
                                title = "No liked tracks yet",
                                subtitle = "Tap the heart icon on any track to keep your favorites right here.",
                                icon = Icons.Rounded.Favorite,
                            )
                        }
                    }
                } else {
                    items(likedSongs, key = { it.id }) { song ->
                        Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                            SongRow(
                                song = song,
                                isCurrent = playback.currentSong?.id == song.id,
                                isPlaying = playback.isPlaying,
                                showAudioBadge = showAudioBadges,
                                onClick = { onPlaySong(song, likedSongs) },
                                onToggleLike = { onToggleLike(song) },
                                onPlayNext = { onPlayNext(song) },
                                onAddToPlaylist = { onAddToPlaylist(song) },
                            )
                        }
                    }
                }
            }

            LibraryFilter.PLAYLISTS -> {
                if (playlists.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(20.dp)) {
                            EmptyStateCard(
                                title = "Create your first playlist",
                                subtitle = "Organize tracks into custom moods and reorder them anytime.",
                                actionLabel = "New Playlist",
                                onAction = onCreatePlaylistClick,
                            )
                        }
                    }
                } else {
                    items(playlists, key = { it.playlist.id }) { pw ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(pw.playlist.id) }
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtworkImage(
                                artworkUri = pw.playlist.artworkUri,
                                contentDescription = pw.playlist.name,
                                accentHex = pw.playlist.accentHex,
                                cornerRadius = 14.dp,
                                modifier = Modifier.size(60.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pw.playlist.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = pw.playlist.description.ifBlank { "${pw.songs.size} track(s)" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "${pw.songs.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            LibraryFilter.ALBUMS -> {
                items(albums.entries.toList(), key = { it.key }) { (albumName, tracks) ->
                    val lead = tracks.first()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedCollection = albumName to tracks }
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtworkImage(
                            artworkUri = lead.artworkUri,
                            contentDescription = albumName,
                            accentHex = lead.accentHex,
                            cornerRadius = 14.dp,
                            modifier = Modifier.size(60.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(albumName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${lead.artist} • ${tracks.size} track(s)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            LibraryFilter.ARTISTS -> {
                items(artists.entries.toList(), key = { it.key }) { (artistName, tracks) ->
                    val lead = tracks.first()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedCollection = artistName to tracks }
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtworkImage(
                            artworkUri = lead.artworkUri,
                            contentDescription = artistName,
                            accentHex = lead.accentHex,
                            cornerRadius = 30.dp,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(artistName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${tracks.size} track(s)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionSongsView(
    title: String,
    songs: List<SongEntity>,
    playback: PlaybackUiState,
    showAudioBadges: Boolean,
    onBack: () -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onPlayAll: (List<SongEntity>, Boolean) -> Unit,
    onToggleLike: (SongEntity) -> Unit,
    onPlayNext: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    contentBottomPadding: Dp,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = contentBottomPadding),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(title, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(onClick = { onPlayAll(songs, false) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Play All")
                }
                OutlinedButton(onClick = { onPlayAll(songs, true) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Shuffle")
                }
            }
        }
        items(songs, key = { it.id }) { song ->
            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                SongRow(
                    song = song,
                    isCurrent = playback.currentSong?.id == song.id,
                    isPlaying = playback.isPlaying,
                    showAudioBadge = showAudioBadges,
                    onClick = { onPlaySong(song, songs) },
                    onToggleLike = { onToggleLike(song) },
                    onPlayNext = { onPlayNext(song) },
                    onAddToPlaylist = { onAddToPlaylist(song) },
                )
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistEntity,
    songs: List<SongEntity>,
    playback: PlaybackUiState,
    showAudioBadges: Boolean,
    onBack: () -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onPlayAll: (List<SongEntity>, Boolean) -> Unit,
    onToggleLike: (SongEntity) -> Unit,
    onPlayNext: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    onEditPlaylist: (String, String) -> Unit,
    onDeletePlaylist: () -> Unit,
    onMoveSong: (Int, Int) -> Unit,
    onRemoveSong: (String) -> Unit,
    contentBottomPadding: Dp,
) {
    BackHandler(onBack = onBack)
    var showEdit by remember { mutableStateOf(false) }

    if (showEdit) {
        PlaylistEditorDialog(
            dialogTitle = "Edit playlist",
            initialName = playlist.name,
            initialDescription = playlist.description,
            confirmLabel = "Update",
            onDismiss = { showEdit = false },
            onConfirm = { name, desc ->
                onEditPlaylist(name, desc)
                showEdit = false
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = contentBottomPadding),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to library")
                }
                Row {
                    IconButton(onClick = { showEdit = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit playlist")
                    }
                    IconButton(onClick = onDeletePlaylist) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ArtworkImage(
                    artworkUri = playlist.artworkUri,
                    contentDescription = playlist.name,
                    accentHex = playlist.accentHex,
                    cornerRadius = 24.dp,
                    modifier = Modifier.size(168.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text(playlist.name, style = MaterialTheme.typography.headlineMedium)
                if (playlist.description.isNotBlank()) {
                    Text(
                        text = playlist.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onPlayAll(songs, false) },
                        enabled = songs.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play")
                    }
                    OutlinedButton(
                        onClick = { onPlayAll(songs, true) },
                        enabled = songs.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        if (songs.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(20.dp)) {
                    EmptyStateCard(
                        title = "Empty playlist",
                        subtitle = "Tap the menu on any song to add tracks to \"${playlist.name}\".",
                    )
                }
            }
        } else {
            itemsIndexed(songs, key = { _, s -> s.id }) { idx, song ->
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    SongRow(
                        song = song,
                        isCurrent = playback.currentSong?.id == song.id,
                        isPlaying = playback.isPlaying,
                        showAudioBadge = showAudioBadges,
                        onClick = { onPlaySong(song, songs) },
                        onToggleLike = { onToggleLike(song) },
                        onPlayNext = { onPlayNext(song) },
                        onAddToPlaylist = { onAddToPlaylist(song) },
                        trailingContent = {
                            Row {
                                if (idx > 0) {
                                    IconButton(onClick = { onMoveSong(idx, idx - 1) }) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (idx < songs.lastIndex) {
                                    IconButton(onClick = { onMoveSong(idx, idx + 1) }) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = { onRemoveSong(song.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove from playlist", modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
