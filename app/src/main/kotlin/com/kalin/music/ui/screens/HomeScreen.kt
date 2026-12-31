package com.kalin.music.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.kalin.music.R
import com.kalin.music.data.db.AppVisualStyle
import com.kalin.music.data.db.PlaylistWithSongs
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.online.YouTubeChannelInfo
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.components.AnimatedGlassCircleButton
import com.kalin.music.ui.components.ArtworkImage
import com.kalin.music.ui.components.AudioFormatBadge
import com.kalin.music.ui.components.CreatorChannelSection
import com.kalin.music.ui.components.GlowingOutlinedText
import com.kalin.music.ui.components.KalinLiquidGlass
import com.kalin.music.ui.components.LiquidGlassTier
import com.kalin.music.ui.components.SectionHeader
import com.kalin.music.ui.components.SongRow
import com.kalin.music.ui.components.animatedLiquidGlassBorder
import com.kalin.music.ui.components.glassMeshFinish
import com.kalin.music.ui.theme.AquaAbyss
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlass
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NeonPurple

@Composable
fun HomeScreen(
    allSongs: List<SongEntity>,
    recentSongs: List<SongEntity>,
    onlineTrending: List<SongEntity>,
    isLoadingTrending: Boolean,
    onlineError: String?,
    creatorChannel: YouTubeChannelInfo,
    isLoadingCreatorChannel: Boolean,
    creatorChannelError: String?,
    playlists: List<PlaylistWithSongs>,
    selectedMood: String,
    playback: PlaybackUiState,
    showAudioBadges: Boolean,
    visualStyle: AppVisualStyle,
    onToggleVisualStyle: () -> Unit,
    onSelectMood: (String) -> Unit,
    onRetryTrending: () -> Unit,
    onRetryCreatorChannel: () -> Unit,
    onOpenChannelUrl: (String) -> Unit,
    onOpenSearchOnline: () -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onPlayAll: (List<SongEntity>, Boolean) -> Unit,
    onToggleLike: (SongEntity) -> Unit,
    onPlayNext: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenLibrary: () -> Unit,
    contentBottomPadding: Dp,
) {
    val moods = listOf("Todo", "Favoritas", "Ambient", "Lo-Fi", "Electrónica", "Locales")
    val filteredSongs = remember(allSongs, selectedMood) {
        when (selectedMood) {
            "Todo", "All" -> allSongs
            "Favoritas" -> allSongs.filter { it.liked }
            "Locales" -> allSongs.filter { !it.isBuiltInSample }
            "Electrónica" -> allSongs.filter { it.genre.contains("elec", ignoreCase = true) }
            else -> allSongs.filter { it.genre.equals(selectedMood, ignoreCase = true) }
        }
    }
    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_studio) else null
    val logoPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_kalin_logo) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Encabezado con emblema Kalin Music 503 y botón circular de ecualizador
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = R.drawable.img_kalin_logo,
                        contentDescription = "Logo Kalin Music 503",
                        placeholder = logoPreview,
                        error = logoPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .border(1.4.dp, FrostedBorder, RoundedCornerShape(15.dp)),
                    )
                    Column {
                        Text(
                            text = "KALIN MUSIC 503",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = NeonAqua,
                        )
                        GlowingOutlinedText(
                            text = "Escucha al máximo",
                            style = MaterialTheme.typography.headlineLarge,
                            fillColor = Color.White,
                            glowColor = ElectricCyan,
                            strokeWidthDp = 1.9.dp,
                            glowRadius = 10f,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val isMesh = visualStyle == AppVisualStyle.MESH_GLASS_GRAIN
                    AnimatedGlassCircleButton(
                        icon = if (isMesh) Icons.Rounded.Restore else Icons.Rounded.AutoAwesome,
                        contentDescription = if (isMesh) "Volver al estilo clásico" else "Activar estilo Mesh Grain",
                        onClick = onToggleVisualStyle,
                        active = isMesh,
                        tint = if (isMesh) NeonAqua else Color.White,
                        modifier = Modifier.testTag("home_visual_style_toggle"),
                    )
                    AnimatedGlassCircleButton(
                        icon = Icons.Rounded.Equalizer,
                        contentDescription = "Abrir ecualizador",
                        onClick = onOpenEqualizer,
                        modifier = Modifier.testTag("home_eq_button"),
                    )
                }
            }
        }

        // Tarjeta destacada tipo vidrio turquesa
        item {
            val heroInteraction = remember { MutableInteractionSource() }
            val heroPressed by heroInteraction.collectIsPressedAsState()
            val heroScale by animateFloatAsState(
                targetValue = if (heroPressed) 0.97f else 1f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = 480f),
                label = "hero_scale",
            )
            val heroShape = RoundedCornerShape(26.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(194.dp)
                    .scale(heroScale)
                    .clip(heroShape)
                    .animatedLiquidGlassBorder(
                        shape = heroShape,
                        widthDp = 1.6.dp,
                        durationSec = 4.8f,
                        alphaScale = 1.05f,
                    )
                    .clickable(interactionSource = heroInteraction, indication = null) {
                        if (allSongs.isNotEmpty()) onPlayAll(allSongs, false)
                    },
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_studio,
                    contentDescription = "Estudio Kalin Music 503",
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
                                    Color(0xE0000519),
                                    Color(0xA6000C3B),
                                    Color(0x52B000D8),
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
                        AudioFormatBadge(label = "SIN LOGIN")
                        AudioFormatBadge(label = "STREAM + LOCAL")
                    }
                    Column {
                        GlowingOutlinedText(
                            text = "Sesión Nocturna",
                            style = MaterialTheme.typography.headlineMedium,
                            fillColor = Color.White,
                            glowColor = ElectricCyan,
                            strokeWidthDp = 1.9.dp,
                            glowRadius = 10f,
                        )
                        Text(
                            text = "Música en línea gratis, letras sincronizadas y ecualizador de 5 bandas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE5FCFF),
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPlayAll(allSongs, false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = AquaAbyss,
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .border(1.2.dp, NeonPurple.copy(alpha = 0.65f), CircleShape)
                                    .testTag("home_play_all_button"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reproducir todo")
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0x42FFFFFF),
                                modifier = Modifier
                                    .border(1.dp, FrostedBorder, CircleShape)
                                    .clip(CircleShape)
                                    .clickable { onPlayAll(allSongs, true) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Aleatorio", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Perfil oficial del canal de YouTube del creador + canciones subidas
        item {
            CreatorChannelSection(
                channel = creatorChannel,
                isLoading = isLoadingCreatorChannel,
                error = creatorChannelError,
                playback = playback,
                showAudioBadges = showAudioBadges,
                onPlaySong = onPlaySong,
                onPlayAll = onPlayAll,
                onOpenChannel = onOpenChannelUrl,
                onSubscribe = onOpenChannelUrl,
                onRetry = onRetryCreatorChannel,
            )
        }

        // Tendencias en línea (YouTube Music — gratis y sin iniciar sesión)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Tendencias en línea",
                    actionLabel = "Buscar",
                    onAction = onOpenSearchOnline,
                )
                when {
                    isLoadingTrending && onlineTrending.isEmpty() -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = Color.White,
                            )
                            Text(
                                text = "Cargando éxitos desde YouTube Music...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD4E2EE),
                            )
                        }
                    }

                    onlineError != null && onlineTrending.isEmpty() -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = FrostedGlass,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .border(1.dp, FrostedBorder.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Catálogo en línea no disponible: $onlineError",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFE5FCFF),
                                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                                )
                                OutlinedButton(onClick = onRetryTrending) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reintentar", color = Color.White)
                                }
                            }
                        }
                    }

                    onlineTrending.isNotEmpty() -> {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(onlineTrending, key = { "trend_${it.id}" }) { song ->
                                val isCurrent = playback.currentSong?.id == song.id
                                Column(
                                    modifier = Modifier
                                        .width(148.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onPlaySong(song, onlineTrending) }
                                        .testTag("trending_card_${song.id}"),
                                ) {
                                    Box(modifier = Modifier.size(148.dp)) {
                                        ArtworkImage(
                                            artworkUri = song.artworkUri,
                                            contentDescription = song.title,
                                            accentHex = song.accentHex,
                                            cornerRadius = 18.dp,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .border(
                                                    width = if (isCurrent) 2.2.dp else 1.dp,
                                                    color = if (isCurrent) Color.White else FrostedBorder.copy(alpha = 0.45f),
                                                    shape = RoundedCornerShape(18.dp),
                                                ),
                                        )
                                        if (showAudioBadges) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(8.dp)
                                            ) {
                                                AudioFormatBadge(label = "STREAM")
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = song.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = song.artist,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFD4E2EE),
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

        // Chips de ambiente y filtro
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(moods) { mood ->
                    val selected = mood == selectedMood || (mood == "Todo" && selectedMood == "All")
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMood(mood) },
                        label = { Text(mood) },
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
                        modifier = Modifier.testTag("mood_chip_${mood.lowercase()}"),
                    )
                }
            }
        }

        // Accesos rápidos (2 columnas)
        if (allSongs.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Acceso rápido", actionLabel = "Biblioteca", onAction = onOpenLibrary)
                    val gridSongs = allSongs.take(4)
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        gridSongs.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { song ->
                                    val isCurrent = playback.currentSong?.id == song.id
                                    KalinLiquidGlass(
                                        shape = RoundedCornerShape(18.dp),
                                        tier = LiquidGlassTier.CARD,
                                        tintColor = if (isCurrent) Color(0x4500C9C9) else null,
                                        elevation = if (isCurrent) 10.dp else 6.dp,
                                        rimAlpha = if (isCurrent) 1.1f else 0.88f,
                                        onClick = { onPlaySong(song, allSongs) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth().padding(6.dp),
                                        ) {
                                            ArtworkImage(
                                                artworkUri = song.artworkUri,
                                                contentDescription = song.title,
                                                accentHex = song.accentHex,
                                                cornerRadius = 12.dp,
                                                modifier = Modifier.size(48.dp),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = song.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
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

        // Tus mezclas / playlists
        if (playlists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Tus mezclas")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(playlists, key = { it.playlist.id }) { pw ->
                            KalinLiquidGlass(
                                shape = RoundedCornerShape(22.dp),
                                tier = LiquidGlassTier.CARD,
                                elevation = 8.dp,
                                rimAlpha = 0.96f,
                                onClick = { onOpenPlaylist(pw.playlist.id) },
                                modifier = Modifier.width(164.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                ) {
                                    ArtworkImage(
                                        artworkUri = pw.playlist.artworkUri,
                                        contentDescription = pw.playlist.name,
                                        accentHex = pw.playlist.accentHex,
                                        cornerRadius = 15.dp,
                                        modifier = Modifier
                                            .size(144.dp)
                                            .border(1.dp, FrostedBorder.copy(alpha = 0.45f), RoundedCornerShape(15.dp)),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = pw.playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${pw.songs.size} pistas",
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

        // Lista filtrada de pistas
        item {
            SectionHeader(title = if (selectedMood == "Todo" || selectedMood == "All") "Todas las pistas" else "Pistas: $selectedMood")
        }

        if (filteredSongs.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = if (selectedMood == "Locales") {
                            "Todavía no hay archivos importados. Ve a Biblioteca y toca Escanear dispositivo."
                        } else "No hay pistas que coincidan con \"$selectedMood\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD4E2EE),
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

        // Escuchado recientemente
        if (recentSongs.isNotEmpty() && (selectedMood == "Todo" || selectedMood == "All")) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.height(4.dp))
                    SectionHeader(title = "Escuchado recientemente")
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
                                    modifier = Modifier
                                        .size(124.dp)
                                        .border(1.dp, FrostedBorder.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD4E2EE),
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
