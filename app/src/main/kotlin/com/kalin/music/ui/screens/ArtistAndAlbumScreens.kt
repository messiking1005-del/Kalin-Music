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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.online.AlbumDetail
import com.kalin.music.data.online.ArtistDiscography
import com.kalin.music.data.online.CatalogAlbumSummary
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.components.AnimatedGlassCircleButton
import com.kalin.music.ui.components.ArtworkImage
import com.kalin.music.ui.components.EmptyStateCard
import com.kalin.music.ui.components.KalinLiquidGlass
import com.kalin.music.ui.components.LiquidGlassTier
import com.kalin.music.ui.components.SectionHeader
import com.kalin.music.ui.components.SongRow
import com.kalin.music.ui.components.formatDuration
import com.kalin.music.ui.theme.AquaAbyss
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NeonPurple
import com.kalin.music.ui.theme.NovaViolet

@Composable
fun ArtistDiscographyScreen(
    artistName: String,
    discography: ArtistDiscography?,
    isLoading: Boolean,
    error: String?,
    playback: PlaybackUiState,
    showAudioBadges: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onPlayAll: (List<SongEntity>, Boolean) -> Unit,
    onOpenAlbum: (CatalogAlbumSummary) -> Unit,
    onToggleLike: (SongEntity) -> Unit,
    onPlayNext: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    contentBottomPadding: Dp,
) {
    val displayTitle = discography?.artistName?.takeIf { it.isNotBlank() } ?: artistName
    val topSongs = discography?.topSongs.orEmpty()
    val albums = discography?.albums.orEmpty()
    val singles = discography?.singles.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedGlassCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Regresar",
                    onClick = onBack,
                    sizeDp = 48.dp,
                    modifier = Modifier.testTag("artist_back_button"),
                )
                Text(
                    text = "Discografía",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Encabezado del artista en cristal líquido
        item {
            KalinLiquidGlass(
                shape = RoundedCornerShape(28.dp),
                tier = LiquidGlassTier.HERO,
                elevation = 18.dp,
                rimAlpha = 1.05f,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(118.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(AquaCyan.copy(alpha = 0.35f), NovaViolet.copy(alpha = 0.45f)))
                            )
                            .border(2.dp, ElectricCyan.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        val avatar = discography?.avatarUrl
                        if (!avatar.isNullOrBlank()) {
                            AsyncImage(
                                model = avatar,
                                contentDescription = displayTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = displayTitle,
                                tint = Color.White,
                                modifier = Modifier.size(48.dp),
                            )
                        }
                    }

                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    val subtitle = buildList {
                        discography?.subscriberText?.takeIf { it.isNotBlank() }?.let { add(it) }
                        if (albums.isNotEmpty()) add("${albums.size} álbum(es)")
                        if (singles.isNotEmpty()) add("${singles.size} sencillo(s)")
                        if (topSongs.isNotEmpty() && albums.isEmpty() && singles.isEmpty()) add("${topSongs.size} pista(s)")
                    }.joinToString(" • ").ifBlank {
                        if (isLoading) "Cargando discografía..." else "Artista"
                    }

                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AquaCyanSoft,
                    )

                    if (topSongs.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { onPlayAll(topSongs, false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = AquaAbyss,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("artist_play_all_button"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reproducir")
                            }
                            OutlinedButton(
                                onClick = { onPlayAll(topSongs, true) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0x307C3AED),
                                    contentColor = Color.White,
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, NeonPurple.copy(alpha = 0.8f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("artist_shuffle_button"),
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Aleatorio")
                            }
                        }
                    }
                }
            }
        }

        if (isLoading && discography == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(color = ElectricCyan)
                    Text("Cargando álbumes, sencillos y canciones...", color = Color(0xFFD4E2EE))
                }
            }
        } else if (error != null && topSongs.isEmpty() && albums.isEmpty() && singles.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Mic,
                        title = "No se pudo cargar la discografía",
                        subtitle = error,
                    )
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = AquaCyan, contentColor = AquaAbyss),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reintentar")
                    }
                }
            }
        } else {
            if (albums.isNotEmpty()) {
                item {
                    SectionHeader(title = "Álbumes")
                }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(albums, key = { "alb_${it.browseId}" }) { album ->
                            ReleaseCard(
                                summary = album,
                                onClick = { onOpenAlbum(album) },
                            )
                        }
                    }
                }
            }

            if (singles.isNotEmpty()) {
                item {
                    SectionHeader(title = "Sencillos y EP")
                }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(singles, key = { "sng_${it.browseId}" }) { single ->
                            ReleaseCard(
                                summary = single,
                                onClick = { onOpenAlbum(single) },
                            )
                        }
                    }
                }
            }

            if (topSongs.isNotEmpty()) {
                item {
                    SectionHeader(title = "Canciones populares")
                }
                itemsIndexed(topSongs, key = { idx, s -> "artist_song_${s.id}_$idx" }) { _, song ->
                    SongRow(
                        song = song,
                        isCurrent = playback.currentSong?.id == song.id,
                        isPlaying = playback.isPlaying && playback.currentSong?.id == song.id,
                        showAudioBadge = showAudioBadges,
                        onClick = { onPlaySong(song, topSongs) },
                        onToggleLike = { onToggleLike(song) },
                        onPlayNext = { onPlayNext(song) },
                        onAddToPlaylist = { onAddToPlaylist(song) },
                    )
                }
            } else if (!isLoading) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        EmptyStateCard(
                            icon = Icons.Rounded.Album,
                            title = "Sin canciones encontradas",
                            subtitle = "Prueba reintentar cuando tengas conexión estable.",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseCard(
    summary: CatalogAlbumSummary,
    onClick: () -> Unit,
) {
    KalinLiquidGlass(
        shape = RoundedCornerShape(18.dp),
        tier = LiquidGlassTier.CARD,
        elevation = 8.dp,
        onClick = onClick,
        modifier = Modifier
            .width(156.dp)
            .testTag("release_card_${summary.browseId}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ArtworkImage(
                artworkUri = summary.artworkUri,
                contentDescription = summary.title,
                accentHex = 0xFF15D8D6L,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .border(1.dp, FrostedBorder.copy(alpha = 0.38f), RoundedCornerShape(12.dp)),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = summary.yearOrType,
                    style = MaterialTheme.typography.bodySmall,
                    color = AquaCyanSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun AlbumDetailScreen(
    fallbackTitle: String,
    fallbackArtist: String,
    albumDetail: AlbumDetail?,
    isLoading: Boolean,
    error: String?,
    playback: PlaybackUiState,
    showAudioBadges: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onPlayAll: (List<SongEntity>, Boolean) -> Unit,
    onToggleLike: (SongEntity) -> Unit,
    onPlayNext: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    contentBottomPadding: Dp,
) {
    val isSingle = albumDetail?.isSingle == true
    val title = albumDetail?.title?.takeIf { it.isNotBlank() } ?: fallbackTitle
    val artist = albumDetail?.artist?.takeIf { it.isNotBlank() } ?: fallbackArtist
    val tracks = albumDetail?.tracks.orEmpty()
    val badgeText = when {
        isSingle -> "Sencillo • 1 pista"
        tracks.isNotEmpty() -> {
            val year = albumDetail?.yearText?.takeIf { it.isNotBlank() && !it.contains("pista", ignoreCase = true) }
            if (year != null) "$year • ${tracks.size} pistas" else "Álbum • ${tracks.size} pistas"
        }
        else -> albumDetail?.yearText ?: "Álbum"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedGlassCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Regresar",
                    onClick = onBack,
                    sizeDp = 48.dp,
                    modifier = Modifier.testTag("album_back_button"),
                )
                Text(
                    text = if (isSingle) "Sencillo" else "Álbum",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        item {
            KalinLiquidGlass(
                shape = RoundedCornerShape(28.dp),
                tier = LiquidGlassTier.HERO,
                elevation = 18.dp,
                rimAlpha = 1.06f,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ArtworkImage(
                        artworkUri = albumDetail?.artworkUri,
                        contentDescription = title,
                        accentHex = 0xFF15D8D6L,
                        cornerRadius = 20.dp,
                        modifier = Modifier
                            .size(196.dp)
                            .border(1.4.dp, FrostedBorder.copy(alpha = 0.65f), RoundedCornerShape(20.dp)),
                    )

                    Surface(
                        shape = CircleShape,
                        color = if (isSingle) NovaViolet.copy(alpha = 0.35f) else AquaCyan.copy(alpha = 0.25f),
                        modifier = Modifier.border(
                            1.dp,
                            if (isSingle) NeonPurple.copy(alpha = 0.7f) else ElectricCyan.copy(alpha = 0.7f),
                            CircleShape,
                        ),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = artist,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = NeonAqua,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenArtist(artist) }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )

                    if (tracks.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { onPlayAll(tracks, false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = AquaAbyss,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("album_play_all_button"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSingle) "Reproducir sencillo" else "Reproducir")
                            }
                            if (!isSingle && tracks.size > 1) {
                                OutlinedButton(
                                    onClick = { onPlayAll(tracks, true) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0x307C3AED),
                                        contentColor = Color.White,
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonPurple.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("album_shuffle_button"),
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Aleatorio")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isLoading && albumDetail == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(color = ElectricCyan)
                    Text("Buscando pistas del lanzamiento...", color = Color(0xFFD4E2EE))
                }
            }
        } else if (error != null && tracks.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Album,
                        title = "No se pudo abrir el álbum",
                        subtitle = error,
                    )
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = AquaCyan, contentColor = AquaAbyss),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reintentar")
                    }
                }
            }
        } else {
            item {
                SectionHeader(title = if (isSingle) "Canción" else "Lista de canciones")
            }
            itemsIndexed(tracks, key = { idx, s -> "alb_track_${s.id}_$idx" }) { idx, song ->
                val isCurrent = playback.currentSong?.id == song.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.width(34.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isCurrent && playback.isPlaying) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Reproduciendo",
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isCurrent) NeonAqua else Color(0xFFAEC5D8),
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        SongRow(
                            song = song,
                            isCurrent = isCurrent,
                            isPlaying = playback.isPlaying && isCurrent,
                            showAudioBadge = showAudioBadges,
                            onClick = { onPlaySong(song, tracks) },
                            onToggleLike = { onToggleLike(song) },
                            onPlayNext = { onPlayNext(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                        )
                    }
                }
            }
            if (isSingle && tracks.isNotEmpty()) {
                item {
                    val dur = tracks.first().durationMs
                    Text(
                        text = if (dur > 0L) "Lanzamiento individual • ${formatDuration(dur)}" else "Lanzamiento individual",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9CB6CC),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
