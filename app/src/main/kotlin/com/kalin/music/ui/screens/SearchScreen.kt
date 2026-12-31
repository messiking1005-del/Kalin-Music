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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import com.kalin.music.ui.components.AnimatedGlowIconButton
import com.kalin.music.ui.components.ArtworkImage
import com.kalin.music.ui.components.EmptyStateCard
import com.kalin.music.ui.components.GlowingOutlinedText
import com.kalin.music.ui.components.KalinLiquidGlass
import com.kalin.music.ui.components.LiquidGlassTier
import com.kalin.music.ui.components.SectionHeader
import com.kalin.music.ui.components.SongRow
import com.kalin.music.ui.components.animatedLiquidGlassBorder
import com.kalin.music.ui.theme.AquaAbyss
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlass

@Composable
fun SearchScreen(
    query: String,
    onlineMode: Boolean,
    allSongs: List<SongEntity>,
    onlineTrending: List<SongEntity>,
    onlineResults: List<SongEntity>,
    isSearchingOnline: Boolean,
    onlineSearchError: String?,
    playlists: List<PlaylistWithSongs>,
    history: List<SearchHistoryEntity>,
    playback: PlaybackUiState,
    showAudioBadges: Boolean,
    onSetOnlineMode: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onSearchOnline: (String) -> Unit,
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
        Triple("Electrónica", "Electronic", listOf(Color(0x5200C9C9), Color(0x66000C3B))),
        Triple("Hip-Hop / Rap", "Hip-Hop/Rap", listOf(Color(0x52B000D8), Color(0x66000C3B))),
        Triple("Ambient", "Ambient", listOf(Color(0x4A008E9B), Color(0x66000723))),
        Triple("Lo-Fi", "Lo-Fi", listOf(Color(0x4500C9C9), Color(0x5C3E0054))),
        Triple("Pop", "Pop", listOf(Color(0x4DB000D8), Color(0x52004F5C))),
        Triple("Rock", "Rock", listOf(Color(0x5C6E0090), Color(0x70000C3B))),
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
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
                GlowingOutlinedText(
                    text = "Buscar",
                    style = MaterialTheme.typography.headlineLarge,
                    fillColor = Color.White,
                    glowColor = ElectricCyan,
                    strokeWidthDp = 1.9.dp,
                    glowRadius = 10f,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (onlineMode) "YouTube Music gratis (sin iniciar sesión)" else "Canciones, álbumes y playlists locales",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD4E2EE),
                )
                Spacer(Modifier.height(12.dp))
                KalinLiquidGlass(
                    shape = RoundedCornerShape(24.dp),
                    tier = LiquidGlassTier.HERO,
                    elevation = 14.dp,
                    rimAlpha = 1.02f,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                placeholder = {
                                    Text(
                                        text = if (onlineMode) "Busca canciones o artistas en YouTube..." else "Canciones, artistas, álbumes...",
                                        color = Color(0xCCD5F3F7),
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White) },
                                trailingIcon = {
                                    if (query.isNotEmpty()) {
                                        AnimatedGlowIconButton(onClick = { onQueryChange("") }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda", tint = Color.White)
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onSubmitQuery(query) }),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color(0x40000C3B),
                                    unfocusedContainerColor = Color(0x28000A30),
                                    focusedBorderColor = Color(0xFF00C9C9),
                                    unfocusedBorderColor = FrostedBorder.copy(alpha = 0.6f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("search_input_field"),
                            )
                            if (onlineMode) {
                                Button(
                                    onClick = { onSearchOnline(query) },
                                    enabled = query.isNotBlank() && !isSearchingOnline,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = AquaAbyss,
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                    modifier = Modifier.testTag("search_online_go_button"),
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Buscar en línea")
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = onlineMode,
                                onClick = { onSetOnlineMode(true) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                label = { Text("En línea (Gratis)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color(0x30FFFFFF),
                                    labelColor = Color.White,
                                    iconColor = Color.White,
                                    selectedContainerColor = Color.White,
                                    selectedLabelColor = AquaAbyss,
                                    selectedLeadingIconColor = AquaAbyss,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = onlineMode,
                                    borderColor = FrostedBorder.copy(alpha = 0.45f),
                                    selectedBorderColor = Color.White,
                                ),
                                modifier = Modifier.testTag("search_mode_online"),
                            )
                            FilterChip(
                                selected = !onlineMode,
                                onClick = { onSetOnlineMode(false) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                label = { Text("Mi biblioteca") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color(0x30FFFFFF),
                                    labelColor = Color.White,
                                    iconColor = Color.White,
                                    selectedContainerColor = Color.White,
                                    selectedLabelColor = AquaAbyss,
                                    selectedLeadingIconColor = AquaAbyss,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = !onlineMode,
                                    borderColor = FrostedBorder.copy(alpha = 0.45f),
                                    selectedBorderColor = Color.White,
                                ),
                                modifier = Modifier.testTag("search_mode_library"),
                            )
                        }
                    }
                }
            }
        }

        if (q.isEmpty()) {
            if (history.isNotEmpty()) {
                item {
                    SectionHeader(title = "Búsquedas recientes", actionLabel = "Borrar", onAction = onClearHistory)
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
                            tint = Color(0xFFD4E2EE),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = entry.query,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        AnimatedGlowIconButton(onClick = { onDeleteHistoryItem(entry.query) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Quitar ${entry.query}",
                                tint = Color(0xFFD4E2EE),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            item { SectionHeader(title = "Explorar géneros") }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    moods.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { (label, searchTerm, colors) ->
                                val genreShape = RoundedCornerShape(20.dp)
                                KalinLiquidGlass(
                                    shape = genreShape,
                                    tier = LiquidGlassTier.CARD,
                                    tintColor = colors.first().copy(alpha = 0.42f),
                                    elevation = 6.dp,
                                    onClick = { onSubmitQuery(searchTerm) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(88.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.linearGradient(colors.map { it.copy(alpha = 0.42f) }))
                                            .padding(14.dp),
                                    ) {
                                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                            GlowingOutlinedText(
                                                text = label,
                                                style = MaterialTheme.typography.titleLarge,
                                                fillColor = Color.White,
                                                glowColor = ElectricCyan,
                                                strokeWidthDp = 1.4.dp,
                                                glowRadius = 6f,
                                            )
                                            Text(
                                                text = "Explorar pistas",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color(0xFFE0FAFC),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (onlineMode && onlineTrending.isNotEmpty()) {
                item { SectionHeader(title = "En tendencia ahora") }
                items(onlineTrending.take(8), key = { "search_trend_${it.id}" }) { song ->
                    Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                        SongRow(
                            song = song,
                            isCurrent = playback.currentSong?.id == song.id,
                            isPlaying = playback.isPlaying,
                            showAudioBadge = showAudioBadges,
                            onClick = { onPlaySong(song, onlineTrending) },
                            onToggleLike = { onToggleLike(song) },
                            onPlayNext = { onPlayNext(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                        )
                    }
                }
            }
        } else if (onlineMode) {
            when {
                isSearchingOnline -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(color = Color.White)
                                Text(
                                    text = "Buscando \"$q\" en YouTube Music...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD4E2EE),
                                )
                            }
                        }
                    }
                }

                onlineSearchError != null -> {
                    item {
                        KalinLiquidGlass(
                            shape = RoundedCornerShape(20.dp),
                            tier = LiquidGlassTier.CARD,
                            elevation = 8.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("No se pudo buscar en línea", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    text = onlineSearchError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD4E2EE),
                                )
                                Button(
                                    onClick = { onSearchOnline(q) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AquaAbyss),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reintentar")
                                }
                            }
                        }
                    }
                }

                onlineResults.isEmpty() -> {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                            EmptyStateCard(
                                title = "Buscar \"$q\" en YouTube Music",
                                subtitle = "Toca Buscar o presiona Enter para encontrar canciones y reproducirlas gratis sin cuenta.",
                                icon = Icons.Rounded.Public,
                                actionLabel = "Buscar en YouTube Music",
                                onAction = { onSearchOnline(q) },
                            )
                        }
                    }
                }

                else -> {
                    item { SectionHeader(title = "Resultados en línea (${onlineResults.size})") }
                    items(onlineResults, key = { "online_${it.id}" }) { song ->
                        Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                            SongRow(
                                song = song,
                                isCurrent = playback.currentSong?.id == song.id,
                                isPlaying = playback.isPlaying,
                                showAudioBadge = showAudioBadges,
                                onClick = { onPlaySong(song, onlineResults) },
                                onToggleLike = { onToggleLike(song) },
                                onPlayNext = { onPlayNext(song) },
                                onAddToPlaylist = { onAddToPlaylist(song) },
                            )
                        }
                    }
                }
            }
        } else {
            if (matchingSongs.isEmpty() && matchingPlaylists.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        EmptyStateCard(
                            title = "Sin resultados locales para \"$q\"",
                            subtitle = "Cambia a En línea (Gratis) para buscar en YouTube Music o escanea música de tu teléfono en Biblioteca.",
                            icon = Icons.Rounded.Search,
                            actionLabel = "Buscar en línea",
                            onAction = {
                                onSetOnlineMode(true)
                                onSearchOnline(q)
                            },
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
                                Text(pw.playlist.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    "${pw.songs.size} pista(s)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD4E2EE),
                                )
                            }
                        }
                    }
                }
                if (matchingSongs.isNotEmpty()) {
                    item { SectionHeader(title = "Pistas en biblioteca (${matchingSongs.size})") }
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
