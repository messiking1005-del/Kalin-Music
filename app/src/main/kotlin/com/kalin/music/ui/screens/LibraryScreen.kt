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
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.kalin.music.ui.components.AnimatedGlassCircleButton
import com.kalin.music.ui.components.AnimatedGlowIconButton
import com.kalin.music.ui.components.ArtworkImage
import com.kalin.music.ui.components.EmptyStateCard
import com.kalin.music.ui.components.GlowingOutlinedText
import com.kalin.music.ui.components.KalinLiquidGlass
import com.kalin.music.ui.components.LiquidGlassTier
import com.kalin.music.ui.components.PlaylistEditorDialog
import com.kalin.music.ui.components.SongRow
import com.kalin.music.ui.components.animatedLiquidGlassBorder
import com.kalin.music.ui.components.kalinLiquidGlassSurface
import com.kalin.music.ui.theme.AquaAbyss
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlass
import com.kalin.music.ui.theme.NeonAqua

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
    onImportPlaylistClick: () -> Unit,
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
            .background(Color.Transparent),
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
                    GlowingOutlinedText(
                        text = "Biblioteca",
                        style = MaterialTheme.typography.headlineLarge,
                        fillColor = Color.White,
                        glowColor = ElectricCyan,
                        strokeWidthDp = 1.9.dp,
                        glowRadius = 10f,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnimatedGlassCircleButton(
                            icon = Icons.Rounded.CloudDownload,
                            contentDescription = "Importar playlist",
                            onClick = onImportPlaylistClick,
                            sizeDp = 42.dp,
                            iconSizeDp = 21.dp,
                            modifier = Modifier.testTag("library_import_playlist_button"),
                        )
                        AnimatedGlassCircleButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Crear playlist",
                            onClick = onCreatePlaylistClick,
                            sizeDp = 42.dp,
                            iconSizeDp = 22.dp,
                            modifier = Modifier.testTag("library_create_playlist_button"),
                        )
                        Box {
                            AnimatedGlassCircleButton(
                                icon = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Ordenar pistas",
                                onClick = { sortMenuExpanded = true },
                                sizeDp = 42.dp,
                                iconSizeDp = 21.dp,
                            )
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                                modifier = Modifier
                                    .kalinLiquidGlassSurface(
                                        shape = RoundedCornerShape(16.dp),
                                        tier = LiquidGlassTier.HERO,
                                        tintColor = Color(0xC8000A30),
                                        elevation = 16.dp,
                                    ),
                            ) {
                                SortOption.entries.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.label, color = Color.White) },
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

                // Escáner de música del dispositivo
                val scannerShape = RoundedCornerShape(20.dp)
                KalinLiquidGlass(
                    shape = scannerShape,
                    tier = LiquidGlassTier.CARD,
                    elevation = 8.dp,
                    enabled = !isScanning,
                    onClick = { permissionLauncher.launch(audioPermission) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = Color.White,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Importar música del dispositivo", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                text = "Escanea archivos MP3, FLAC, M4A, OPUS y WAV locales",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD4E2EE),
                            )
                        }
                        Text(
                            text = if (isScanning) "Buscando..." else "Escanear",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonAqua,
                        )
                    }
                }
            }
        }

        // Filtros
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LibraryFilter.entries) { item ->
                    val selected = filter == item
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(item) },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0x30FFFFFF),
                            labelColor = Color.White,
                            selectedContainerColor = Color.White,
                            selectedLabelColor = AquaAbyss,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = FrostedBorder.copy(alpha = 0.45f),
                            selectedBorderColor = Color.White,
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
                                title = "Aún no tienes favoritas",
                                subtitle = "Toca el corazón en cualquier canción para guardarla aquí.",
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
                item {
                    val importShape = RoundedCornerShape(18.dp)
                    KalinLiquidGlass(
                        shape = importShape,
                        tier = LiquidGlassTier.CARD,
                        elevation = 8.dp,
                        onClick = onImportPlaylistClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .testTag("library_import_playlist_card"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = NeonAqua,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Importar playlist",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = "YouTube, Spotify y Apple Music",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD4E2EE),
                                )
                            }
                            Text(
                                text = "Importar",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonAqua,
                            )
                        }
                    }
                }
                if (playlists.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(20.dp)) {
                            EmptyStateCard(
                                title = "Crea tu primera playlist",
                                subtitle = "Organiza tus pistas por ambiente y ordénalas cuando quieras.",
                                actionLabel = "Nueva playlist",
                                onAction = onCreatePlaylistClick,
                            )
                        }
                    }
                } else {
                    items(playlists, key = { it.playlist.id }) { pw ->
                        KalinLiquidGlass(
                            shape = RoundedCornerShape(20.dp),
                            tier = LiquidGlassTier.CARD,
                            elevation = 6.dp,
                            onClick = { onOpenPlaylist(pw.playlist.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ArtworkImage(
                                    artworkUri = pw.playlist.artworkUri,
                                    contentDescription = pw.playlist.name,
                                    accentHex = pw.playlist.accentHex,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .border(1.dp, FrostedBorder.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pw.playlist.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(
                                        text = pw.playlist.description.ifBlank { "${pw.songs.size} pista(s)" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFD4E2EE),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "${pw.songs.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonAqua,
                                )
                            }
                        }
                    }
                }
            }

            LibraryFilter.ALBUMS -> {
                items(albums.entries.toList(), key = { it.key }) { (albumName, tracks) ->
                    val lead = tracks.first()
                    KalinLiquidGlass(
                        shape = RoundedCornerShape(20.dp),
                        tier = LiquidGlassTier.CARD,
                        elevation = 6.dp,
                        onClick = { selectedCollection = albumName to tracks },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                Text(albumName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    text = "${lead.artist} • ${tracks.size} pista(s)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD4E2EE),
                                )
                            }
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
                            Text(artistName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                text = "${tracks.size} pista(s)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD4E2EE),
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
            .background(Color.Transparent),
        contentPadding = PaddingValues(bottom = contentBottomPadding),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedGlassCircleButton(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = "Volver",
                    onClick = onBack,
                    sizeDp = 42.dp,
                    iconSizeDp = 24.dp,
                )
                GlowingOutlinedText(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fillColor = Color.White,
                    glowColor = ElectricCyan,
                    strokeWidthDp = 1.6.dp,
                    glowRadius = 8f,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onPlayAll(songs, false) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AquaAbyss),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reproducir todo")
                }
                OutlinedButton(onClick = { onPlayAll(songs, true) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("Aleatorio", color = Color.White)
                }
            }
        }
        items(songs, key = { it.id }) { song ->
            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)) {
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
    downloadedSongIds: Set<String>,
    isDownloading: Boolean,
    downloadProgress: Float,
    downloadStatusText: String?,
    onBack: () -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onPlayAll: (List<SongEntity>, Boolean) -> Unit,
    onDownloadPlaylist: () -> Unit,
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
            dialogTitle = "Editar playlist",
            initialName = playlist.name,
            initialDescription = playlist.description,
            confirmLabel = "Actualizar",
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
            .background(Color.Transparent),
        contentPadding = PaddingValues(bottom = contentBottomPadding),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedGlassCircleButton(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = "Volver a la biblioteca",
                    onClick = onBack,
                    sizeDp = 42.dp,
                    iconSizeDp = 24.dp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimatedGlassCircleButton(
                        icon = Icons.Rounded.Edit,
                        contentDescription = "Editar playlist",
                        onClick = { showEdit = true },
                        sizeDp = 42.dp,
                        iconSizeDp = 20.dp,
                    )
                    AnimatedGlassCircleButton(
                        icon = Icons.Rounded.Delete,
                        contentDescription = "Eliminar playlist",
                        onClick = onDeletePlaylist,
                        tint = Color(0xFFFDA4AF),
                        sizeDp = 42.dp,
                        iconSizeDp = 20.dp,
                    )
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
                    modifier = Modifier
                        .size(168.dp)
                        .border(1.2.dp, FrostedBorder.copy(alpha = 0.6f), RoundedCornerShape(24.dp)),
                )
                Spacer(Modifier.height(14.dp))
                GlowingOutlinedText(
                    text = playlist.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fillColor = Color.White,
                    glowColor = ElectricCyan,
                    strokeWidthDp = 1.7.dp,
                    glowRadius = 9f,
                )
                if (playlist.description.isNotBlank()) {
                    Text(
                        text = playlist.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD4E2EE),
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
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AquaAbyss),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reproducir")
                    }
                    OutlinedButton(
                        onClick = { onPlayAll(songs, true) },
                        enabled = songs.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("Aleatorio", color = Color.White)
                    }
                }
                Spacer(Modifier.height(10.dp))
                val offlineCount = remember(songs, downloadedSongIds) {
                    songs.count { s ->
                        s.id in downloadedSongIds ||
                            s.isBuiltInSample ||
                            s.uri.startsWith("file://") ||
                            s.uri.startsWith("content://")
                    }
                }
                val allSaved = songs.isNotEmpty() && offlineCount >= songs.size
                val dlShape = RoundedCornerShape(18.dp)
                KalinLiquidGlass(
                    shape = dlShape,
                    tier = LiquidGlassTier.CARD,
                    tintColor = if (allSaved) Color(0x3800C9C9) else null,
                    elevation = 6.dp,
                    enabled = songs.isNotEmpty() && !isDownloading,
                    onClick = onDownloadPlaylist,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_download_all_button"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (allSaved) Icons.Rounded.CheckCircle else Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                tint = if (allSaved) AquaCyanSoft else NeonAqua,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isDownloading -> "Descargando playlist..."
                                        allSaved -> "Playlist guardada ($offlineCount/${songs.size})"
                                        else -> "Descargar toda la playlist"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                )
                                Text(
                                    text = when {
                                        isDownloading -> downloadStatusText ?: "Guardando canciones..."
                                        offlineCount > 0 -> "$offlineCount de ${songs.size} listas • YouTube guarda fichas y letras"
                                        else -> "Audios directos sin conexión • YouTube guarda fichas y letras"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD4E2EE),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!isDownloading && !allSaved && songs.isNotEmpty()) {
                                Text(
                                    text = "Todo",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AquaCyanSoft,
                                )
                            }
                        }
                        if (isDownloading) {
                            LinearProgressIndicator(
                                progress = { downloadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp),
                                color = AquaCyan,
                                trackColor = Color(0x33FFFFFF),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        if (songs.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(20.dp)) {
                    EmptyStateCard(
                        title = "Playlist vacía",
                        subtitle = "Toca el menú en cualquier canción para agregar pistas a \"${playlist.name}\".",
                    )
                }
            }
        } else {
            itemsIndexed(songs, key = { _, s -> s.id }) { idx, song ->
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)) {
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
                                    AnimatedGlowIconButton(onClick = { onMoveSong(idx, idx - 1) }) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (idx < songs.lastIndex) {
                                    AnimatedGlowIconButton(onClick = { onMoveSong(idx, idx + 1) }) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                AnimatedGlowIconButton(onClick = { onRemoveSong(song.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Quitar de playlist", tint = Color(0xFFD4E2EE), modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
