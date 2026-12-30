package com.kalin.music

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalin.music.data.db.LibraryFilter
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.online.YouTubeMusicClient
import com.kalin.music.ui.KalinViewModel
import com.kalin.music.ui.components.AddToPlaylistDialog
import com.kalin.music.ui.components.AnimatedAquaBackground
import com.kalin.music.ui.components.FloatingMiniPlayer
import com.kalin.music.ui.components.FloatingPillNavBar
import com.kalin.music.ui.components.FullScreenPlayerTransition
import com.kalin.music.ui.components.ImportPlaylistDialog
import com.kalin.music.ui.components.LocalAmbientClock
import com.kalin.music.ui.components.LocalGlowIntensity
import com.kalin.music.ui.components.LocalTextOutlineEnabled
import com.kalin.music.ui.components.LocalVisualStyle
import com.kalin.music.ui.components.PlaylistEditorDialog
import com.kalin.music.ui.components.ScreenTransitionContainer
import com.kalin.music.ui.components.SleepTimerDialog
import kotlin.math.roundToInt
import com.kalin.music.ui.components.TopTab
import com.kalin.music.ui.components.animatedLiquidGlassBorder
import com.kalin.music.ui.components.rememberAmbientClockState
import com.kalin.music.ui.screens.EqualizerScreen
import com.kalin.music.ui.screens.HomeScreen
import com.kalin.music.ui.screens.LibraryScreen
import com.kalin.music.ui.screens.NowPlayingScreen
import com.kalin.music.ui.screens.PlaylistDetailScreen
import com.kalin.music.ui.screens.SearchScreen
import com.kalin.music.ui.screens.SettingsScreen
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedGlassMenu
import com.kalin.music.ui.theme.KalinMusicTheme
import com.kalin.music.ui.theme.LocalArtworkPalette
import com.kalin.music.ui.theme.rememberArtworkPalette

class MainActivity : ComponentActivity() {
    private val viewModel: KalinViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KalinRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun KalinRoot(viewModel: KalinViewModel) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity

    val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
    val likedSongs by viewModel.likedSongs.collectAsStateWithLifecycle()
    val recentSongs by viewModel.recentSongs.collectAsStateWithLifecycle()
    val playlists by viewModel.playlistsWithSongs.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val eqPresets by viewModel.eqPresets.collectAsStateWithLifecycle()
    val lyricsCount by viewModel.lyricsCount.collectAsStateWithLifecycle()
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val fxState by viewModel.fxState.collectAsStateWithLifecycle()
    val currentLyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()
    val selectedMood by viewModel.selectedHomeMood.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchOnlineMode by viewModel.searchOnlineMode.collectAsStateWithLifecycle()
    val onlineTrending by viewModel.onlineTrending.collectAsStateWithLifecycle()
    val onlineSearchResults by viewModel.onlineSearchResults.collectAsStateWithLifecycle()
    val isLoadingTrending by viewModel.isLoadingTrending.collectAsStateWithLifecycle()
    val isSearchingOnline by viewModel.isSearchingOnline.collectAsStateWithLifecycle()
    val onlineError by viewModel.onlineError.collectAsStateWithLifecycle()
    val onlineSearchError by viewModel.onlineSearchError.collectAsStateWithLifecycle()
    val creatorChannel by viewModel.creatorChannel.collectAsStateWithLifecycle()
    val isLoadingCreatorChannel by viewModel.isLoadingCreatorChannel.collectAsStateWithLifecycle()
    val creatorChannelError by viewModel.creatorChannelError.collectAsStateWithLifecycle()
    val libraryFilter by viewModel.libraryFilter.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanningLocal.collectAsStateWithLifecycle()
    val isFetchingLyrics by viewModel.isFetchingLyrics.collectAsStateWithLifecycle()
    val samplesSizeBytes by viewModel.samplesSizeBytes.collectAsStateWithLifecycle()
    val isImportingPlaylist by viewModel.isImportingPlaylist.collectAsStateWithLifecycle()
    val importPlaylistStatus by viewModel.importPlaylistStatus.collectAsStateWithLifecycle()
    val importPlaylistError by viewModel.importPlaylistError.collectAsStateWithLifecycle()
    val dislikedSongIds by viewModel.dislikedSongIds.collectAsStateWithLifecycle()
    val downloadedSongIds by viewModel.downloadedSongIds.collectAsStateWithLifecycle()
    val isVideoMode by viewModel.isVideoMode.collectAsStateWithLifecycle()
    val isSearchingVideo by viewModel.isSearchingVideo.collectAsStateWithLifecycle()
    val downloadingPlaylistId by viewModel.downloadingPlaylistId.collectAsStateWithLifecycle()
    val playlistDownloadProgress by viewModel.playlistDownloadProgress.collectAsStateWithLifecycle()
    val playlistDownloadStatus by viewModel.playlistDownloadStatus.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(TopTab.HOME) }
    var showPlayerSheet by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var activePlaylistId by remember { mutableStateOf<String?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showImportPlaylist by remember { mutableStateOf(false) }
    var pendingPlaylistSong by remember { mutableStateOf<SongEntity?>(null) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var videoSlotBounds by remember { mutableStateOf<Rect?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Permiso de notificación (Android 13+) para mostrar controles y mantener viva la música en segundo plano
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {},
    )
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportFullBackup { json ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    android.widget.Toast.makeText(
                        context,
                        "Respaldo guardado correctamente",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }.onFailure {
                    android.widget.Toast.makeText(
                        context,
                        "No se pudo escribir el archivo",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                viewModel.importFullBackup(content)
            } else {
                android.widget.Toast.makeText(
                    context,
                    "No se pudo leer el archivo seleccionado",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Aplicar preferencia de mantener pantalla encendida
    DisposableEffect(activity, settings.keepScreenOn) {
        if (settings.keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(playback.errorMessage) {
        playback.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }

    val artworkPalette = rememberArtworkPalette(
        artworkUri = playback.currentSong?.artworkUri,
        enabled = settings.dynamicAccent,
        fallbackAccentHex = playback.currentSong?.accentHex,
    )
    val accent = if (settings.dynamicAccent && playback.currentSong != null) {
        artworkPalette.secondary
    } else ElectricCyan

    val bottomPadding = if (playback.currentSong != null) 182.dp else 108.dp

    val ambientClock = rememberAmbientClockState()

    KalinMusicTheme(themeMode = settings.themeMode, accentColor = accent) {
        CompositionLocalProvider(
            LocalAmbientClock provides ambientClock,
            LocalGlowIntensity provides settings.ambientGlowStrength,
            LocalTextOutlineEnabled provides settings.textOutlineEnabled,
            LocalVisualStyle provides settings.visualStyle,
            LocalArtworkPalette provides artworkPalette,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Reproductor oficial YouTube IFrame API (audio en segundo plano O video oficial visible sin reiniciar)
                val density = LocalDensity.current
                val currentIsYt = playback.currentSong?.let { YouTubeMusicClient.extractVideoId(it.uri) != null } == true
                val activeVideoBounds = videoSlotBounds?.takeIf {
                    isVideoMode && showPlayerSheet && currentIsYt &&
                        playback.errorMessage == null &&
                        it.width > 10f && it.height > 10f
                }
                val webViewModifier = if (activeVideoBounds != null) {
                    val wDp = with(density) { activeVideoBounds.width.toDp() }
                    val hDp = with(density) { activeVideoBounds.height.toDp() }
                    Modifier
                        .zIndex(25f)
                        .offset {
                            IntOffset(
                                activeVideoBounds.left.roundToInt(),
                                activeVideoBounds.top.roundToInt(),
                            )
                        }
                        .size(width = wDp, height = hDp)
                        .clip(RoundedCornerShape(24.dp))
                        .alpha(1f)
                } else {
                    Modifier
                        .zIndex(0f)
                        .size(240.dp)
                        .alpha(0.01f)
                }
                val isVideoOverlayVisible = activeVideoBounds != null
                AndroidView(
                    factory = { ctx -> viewModel.playbackController.attachYouTubeWebView(ctx) },
                    update = { wv ->
                        val prevVisible = wv.tag as? Boolean
                        if (prevVisible != isVideoOverlayVisible) {
                            wv.tag = isVideoOverlayVisible
                            wv.onResume()
                            wv.resumeTimers()
                            wv.requestLayout()
                            wv.invalidate()
                        }
                    },
                    onRelease = { wv -> (wv.parent as? ViewGroup)?.removeView(wv) },
                    modifier = webViewModifier,
                )

                // Fondo Liquid Glass animado continuo detrás de TODAS las pantallas
                AnimatedAquaBackground(themeMode = settings.themeMode)

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = if (showPlayerSheet) 16.dp else 156.dp),
                        ) { data ->
                            val snackShape = RoundedCornerShape(18.dp)
                            Snackbar(
                                shape = snackShape,
                                containerColor = FrostedGlassMenu,
                                contentColor = Color.White,
                                actionContentColor = AquaCyanSoft,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .animatedLiquidGlassBorder(
                                        shape = snackShape,
                                        widthDp = 1.25.dp,
                                        durationSec = 4.8f,
                                        alphaScale = 1.0f,
                                    ),
                            ) {
                                Text(data.visuals.message, color = Color.White)
                            }
                        }
                    },
                ) { _ ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        val screenKey = when {
                            showEqualizer -> "eq"
                            activePlaylistId != null -> "pl_${activePlaylistId}"
                            else -> "tab_${currentTab.ordinal}"
                        }
                        if (showEqualizer || activePlaylistId != null) {
                            BackHandler {
                                showEqualizer = false
                                activePlaylistId = null
                            }
                        } else if (currentTab != TopTab.HOME) {
                            BackHandler { currentTab = TopTab.HOME }
                        }

                        ScreenTransitionContainer(
                            targetState = screenKey,
                            selectedStyle = settings.transitionStyle,
                            keyOf = { it },
                            directionProvider = { from, to ->
                                val fromTab = from.removePrefix("tab_").toIntOrNull()
                                val toTab = to.removePrefix("tab_").toIntOrNull()
                                when {
                                    fromTab != null && toTab != null -> if (toTab >= fromTab) 1 else -1
                                    fromTab != null && toTab == null -> 1
                                    else -> -1
                                }
                            },
                        ) { key ->
                            when {
                                key == "eq" -> {
                                    EqualizerScreen(
                                        fxState = fxState,
                                        presets = eqPresets,
                                        reverbNames = viewModel.fxEngine.reverbNames,
                                        speed = playback.speed,
                                        pitch = playback.pitch,
                                        onBack = { showEqualizer = false },
                                        onToggleEnabled = viewModel::toggleEqEnabled,
                                        onSelectPreset = viewModel::applyEqPreset,
                                        onBandChange = viewModel::setEqBand,
                                        onBassBoostChange = viewModel::setBassBoost,
                                        onLoudnessChange = viewModel::setLoudnessGain,
                                        onReverbChange = viewModel::setReverbPreset,
                                        onSpeedChange = viewModel.playbackController::setPlaybackSpeed,
                                        onPitchChange = viewModel.playbackController::setPlaybackPitch,
                                        onSavePreset = viewModel::saveCustomEqPreset,
                                        onDeletePreset = viewModel::deleteCustomEqPreset,
                                        contentBottomPadding = bottomPadding,
                                    )
                                }

                                key.startsWith("pl_") -> {
                                    val pid = key.removePrefix("pl_")
                                    val pw = playlists.firstOrNull { it.playlist.id == pid }
                                    if (pw != null) {
                                        val orderedSongs by viewModel.observePlaylistSongs(pw.playlist.id)
                                            .collectAsStateWithLifecycle(initialValue = pw.songs)
                                        PlaylistDetailScreen(
                                            playlist = pw.playlist,
                                            songs = orderedSongs,
                                            playback = playback,
                                            showAudioBadges = settings.showAudioBadges,
                                            downloadedSongIds = downloadedSongIds,
                                            isDownloading = downloadingPlaylistId == pw.playlist.id,
                                            downloadProgress = if (downloadingPlaylistId == pw.playlist.id) playlistDownloadProgress else 0f,
                                            downloadStatusText = if (downloadingPlaylistId == pw.playlist.id) playlistDownloadStatus else null,
                                            onBack = { activePlaylistId = null },
                                            onPlaySong = viewModel::playSong,
                                            onPlayAll = viewModel::playAll,
                                            onDownloadPlaylist = {
                                                viewModel.downloadPlaylist(pw.playlist.id, orderedSongs, pw.playlist.name)
                                            },
                                            onToggleLike = viewModel::toggleLike,
                                            onPlayNext = viewModel::playNextInQueue,
                                            onAddToPlaylist = { pendingPlaylistSong = it },
                                            onEditPlaylist = { name, desc -> viewModel.updatePlaylist(pw.playlist.id, name, desc) },
                                            onDeletePlaylist = {
                                                viewModel.deletePlaylist(pw.playlist.id)
                                                activePlaylistId = null
                                            },
                                            onMoveSong = { from, to -> viewModel.moveSongInPlaylist(pw.playlist.id, from, to) },
                                            onRemoveSong = { songId -> viewModel.removeSongFromPlaylist(pw.playlist.id, songId) },
                                            contentBottomPadding = bottomPadding,
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CircularProgressIndicator(color = ElectricCyan)
                                        }
                                    }
                                }

                                key == "tab_${TopTab.SEARCH.ordinal}" -> SearchScreen(
                                    query = searchQuery,
                                    onlineMode = searchOnlineMode,
                                    allSongs = allSongs,
                                    onlineTrending = onlineTrending,
                                    onlineResults = onlineSearchResults,
                                    isSearchingOnline = isSearchingOnline,
                                    onlineSearchError = onlineSearchError,
                                    playlists = playlists,
                                    history = searchHistory,
                                    playback = playback,
                                    showAudioBadges = settings.showAudioBadges,
                                    onSetOnlineMode = viewModel::setSearchOnlineMode,
                                    onQueryChange = viewModel::setSearchQuery,
                                    onSubmitQuery = viewModel::submitSearch,
                                    onSearchOnline = viewModel::searchOnline,
                                    onDeleteHistoryItem = viewModel::deleteSearchHistoryItem,
                                    onClearHistory = viewModel::clearSearchHistory,
                                    onPlaySong = viewModel::playSong,
                                    onToggleLike = viewModel::toggleLike,
                                    onPlayNext = viewModel::playNextInQueue,
                                    onAddToPlaylist = { pendingPlaylistSong = it },
                                    onOpenPlaylist = { activePlaylistId = it },
                                    contentBottomPadding = bottomPadding,
                                )

                                key == "tab_${TopTab.LIBRARY.ordinal}" -> LibraryScreen(
                                    allSongs = allSongs,
                                    likedSongs = likedSongs,
                                    playlists = playlists,
                                    filter = libraryFilter,
                                    sortOption = sortOption,
                                    isScanning = isScanning,
                                    playback = playback,
                                    showAudioBadges = settings.showAudioBadges,
                                    onSelectFilter = viewModel::setLibraryFilter,
                                    onSelectSort = viewModel::setSortOption,
                                    onScanDeviceMusic = viewModel::scanDeviceMusic,
                                    onPlaySong = viewModel::playSong,
                                    onPlayAll = viewModel::playAll,
                                    onToggleLike = viewModel::toggleLike,
                                    onPlayNext = viewModel::playNextInQueue,
                                    onAddToPlaylist = { pendingPlaylistSong = it },
                                    onCreatePlaylistClick = { showCreatePlaylist = true },
                                    onImportPlaylistClick = {
                                        viewModel.clearImportPlaylistError()
                                        showImportPlaylist = true
                                    },
                                    onOpenPlaylist = { activePlaylistId = it },
                                    contentBottomPadding = bottomPadding,
                                )

                                key == "tab_${TopTab.SETTINGS.ordinal}" -> SettingsScreen(
                                    settings = settings,
                                    totalSongs = allSongs.size,
                                    lyricsCount = lyricsCount,
                                    samplesSizeBytes = samplesSizeBytes,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSetDynamicAccent = viewModel::setDynamicAccent,
                                    onSetAmbientGlowStrength = viewModel::setAmbientGlowStrength,
                                    onSetTextOutlineEnabled = viewModel::setTextOutlineEnabled,
                                    onSetShowAudioBadges = viewModel::setShowAudioBadges,
                                    onSetTransitionStyle = viewModel::setTransitionStyle,
                                    onSetVisualStyle = viewModel::setVisualStyle,
                                    onSetSkipSilence = viewModel::setSkipSilence,
                                    onSetCrossfadeSeconds = viewModel::setCrossfadeSeconds,
                                    onSetLoudnessNormalize = viewModel::setLoudnessNormalize,
                                    onSetDefaultSpeed = viewModel::setDefaultSpeed,
                                    onSetAutoplayQueue = viewModel::setAutoplayQueue,
                                    onSetAutoPauseHeadset = viewModel::setAutoPauseHeadset,
                                    onSetKeepScreenOn = viewModel::setKeepScreenOn,
                                    onSetVinylModeDefault = viewModel::setVinylModeDefault,
                                    onSetLyricsFontSize = viewModel::setLyricsFontSize,
                                    onSetAutoFetchLyrics = viewModel::setAutoFetchLyrics,
                                    onOpenEqualizer = { showEqualizer = true },
                                    onExportCsv = {
                                        viewModel.exportLibraryCsv { csv ->
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/csv"
                                                putExtra(Intent.EXTRA_SUBJECT, "Biblioteca Kalin Music 503.csv")
                                                putExtra(Intent.EXTRA_TEXT, csv)
                                            }
                                            runCatching {
                                                context.startActivity(
                                                    Intent.createChooser(sendIntent, "Exportar biblioteca CSV")
                                                )
                                            }
                                        }
                                    },
                                    onExportBackup = {
                                        exportBackupLauncher.launch("kalin_music_503_backup.json")
                                    },
                                    onImportBackup = {
                                        importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    onClearSearchHistory = viewModel::clearSearchHistory,
                                    onClearLyricsCache = viewModel::clearLyricsCache,
                                    contentBottomPadding = bottomPadding,
                                )

                                else -> HomeScreen(
                                    allSongs = allSongs,
                                    recentSongs = recentSongs,
                                    onlineTrending = onlineTrending,
                                    isLoadingTrending = isLoadingTrending,
                                    onlineError = onlineError,
                                    creatorChannel = creatorChannel,
                                    isLoadingCreatorChannel = isLoadingCreatorChannel,
                                    creatorChannelError = creatorChannelError,
                                    playlists = playlists,
                                    selectedMood = selectedMood,
                                    playback = playback,
                                    showAudioBadges = settings.showAudioBadges,
                                    visualStyle = settings.visualStyle,
                                    onToggleVisualStyle = viewModel::toggleVisualStyle,
                                    onSelectMood = viewModel::setHomeMood,
                                    onRetryTrending = { viewModel.refreshOnlineTrending() },
                                    onRetryCreatorChannel = { viewModel.refreshCreatorChannel() },
                                    onOpenChannelUrl = { url ->
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    },
                                    onOpenSearchOnline = {
                                        viewModel.setSearchOnlineMode(true)
                                        currentTab = TopTab.SEARCH
                                    },
                                    onPlaySong = viewModel::playSong,
                                    onPlayAll = viewModel::playAll,
                                    onToggleLike = viewModel::toggleLike,
                                    onPlayNext = viewModel::playNextInQueue,
                                    onAddToPlaylist = { pendingPlaylistSong = it },
                                    onOpenPlaylist = { activePlaylistId = it },
                                    onOpenEqualizer = { showEqualizer = true },
                                    onOpenLibrary = { currentTab = TopTab.LIBRARY },
                                    contentBottomPadding = bottomPadding,
                                )
                            }
                        }

                        // Mini-reproductor flotante + barra de navegación tipo cápsula con animación
                        AnimatedVisibility(
                            visible = !showPlayerSheet,
                            enter = slideInVertically(spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(240)),
                            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180)),
                            modifier = Modifier.align(Alignment.BottomCenter),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AnimatedVisibility(
                                    visible = playback.currentSong != null,
                                    enter = slideInVertically(spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)) { it / 2 } + fadeIn(tween(220)),
                                    exit = slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(150)),
                                ) {
                                    FloatingMiniPlayer(
                                        playback = playback,
                                        onExpand = { showPlayerSheet = true },
                                        onTogglePlay = viewModel.playbackController::togglePlayPause,
                                        onToggleLike = { playback.currentSong?.let(viewModel::toggleLike) },
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                FloatingPillNavBar(
                                    selectedTab = currentTab,
                                    onSelectTab = { tab ->
                                        showEqualizer = false
                                        activePlaylistId = null
                                        currentTab = tab
                                    },
                                )
                            }
                        }

                        // Reproductor a pantalla completa (Zoom out en Mixto, o Carrusel / Zipper)
                        FullScreenPlayerTransition(
                            visible = showPlayerSheet && playback.currentSong != null,
                            selectedStyle = settings.transitionStyle,
                        ) {
                            BackHandler {
                                videoSlotBounds = null
                                showPlayerSheet = false
                            }
                            val currentSong = playback.currentSong
                            NowPlayingScreen(
                                playback = playback,
                                themeMode = settings.themeMode,
                                lyrics = currentLyrics,
                                lyricsFontSizeSp = settings.lyricsFontSizeSp,
                                vinylModeDefault = settings.vinylModeDefault,
                                isFetchingLyrics = isFetchingLyrics,
                                isVideoMode = isVideoMode,
                                isSearchingVideo = isSearchingVideo,
                                isDownloaded = currentSong?.id in downloadedSongIds,
                                isDisliked = currentSong?.id in dislikedSongIds,
                                onDismiss = {
                                    videoSlotBounds = null
                                    showPlayerSheet = false
                                },
                                onTogglePlay = viewModel.playbackController::togglePlayPause,
                                onSeek = viewModel.playbackController::seekTo,
                                onNext = viewModel.playbackController::skipNext,
                                onPrevious = viewModel.playbackController::skipPrevious,
                                onToggleShuffle = viewModel.playbackController::toggleShuffle,
                                onCycleRepeat = viewModel.playbackController::cycleRepeatMode,
                                onToggleLike = viewModel::toggleLike,
                                onDislikeSong = viewModel::dislikeSong,
                                onShareSong = { song ->
                                    val ytId = YouTubeMusicClient.extractVideoId(song.uri)
                                    val shareText = buildString {
                                        append("Escuchando \"${song.title}\" de ${song.artist} en Kalin Music 503")
                                        if (ytId != null) append("\nhttps://music.youtube.com/watch?v=$ytId")
                                    }
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, "Compartir canción"))
                                    }
                                },
                                onRevertToOriginal = viewModel::revertToOriginal,
                                onToggleVideoMode = viewModel::toggleVideoMode,
                                onSetVideoMode = viewModel::setVideoMode,
                                onAddToPlaylist = { pendingPlaylistSong = it },
                                onStartRadio = viewModel::startRadioForSong,
                                onPlayNext = viewModel::playNextInQueue,
                                onAddToQueue = viewModel::addToEndOfQueue,
                                onDownloadSong = viewModel::downloadSong,
                                onRemoveFromCache = viewModel::removeFromCache,
                                onOpenAlbum = { album ->
                                    videoSlotBounds = null
                                    showPlayerSheet = false
                                    viewModel.setSearchOnlineMode(true)
                                    viewModel.searchOnline(album)
                                    currentTab = TopTab.SEARCH
                                },
                                onOpenArtist = { artist ->
                                    videoSlotBounds = null
                                    showPlayerSheet = false
                                    viewModel.setSearchOnlineMode(true)
                                    viewModel.searchOnline(artist)
                                    currentTab = TopTab.SEARCH
                                },
                                onOpenEqualizer = {
                                    videoSlotBounds = null
                                    showPlayerSheet = false
                                    showEqualizer = true
                                },
                                onOpenSleepTimer = { showSleepTimer = true },
                                onFetchLyrics = viewModel::fetchOnlineLyrics,
                                onAdjustLyricsOffset = viewModel::adjustLyricsOffset,
                                onSetLyricsOffsetExact = viewModel::setLyricsOffsetExact,
                                onCopyLog = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Kalin Music Log", viewModel.buildDiagnosticLog()))
                                    android.widget.Toast.makeText(context, "Registro copiado al portapapeles", android.widget.Toast.LENGTH_SHORT).show()
                                },
                                onSetSpeed = viewModel.playbackController::setPlaybackSpeed,
                                onPlayQueueItem = { song -> viewModel.playSong(song, playback.queue) },
                                onMoveQueueItem = viewModel.playbackController::moveQueueItem,
                                onRemoveQueueItem = viewModel.playbackController::removeFromQueue,
                                onVideoSlotBoundsChanged = { bounds -> videoSlotBounds = bounds },
                                bookmarks = bookmarks,
                                onAddBookmark = viewModel::addSongBookmark,
                                onRemoveBookmark = viewModel::removeSongBookmark,
                                onFilterRemixes = viewModel::filterOutRemixesAndLive,
                                onFilterArtist = viewModel::filterOutCurrentArtist,
                            )
                        }
                    }
                }
            }

            // Diálogos
            if (showCreatePlaylist) {
                PlaylistEditorDialog(
                    dialogTitle = "Nueva playlist",
                    confirmLabel = "Crear",
                    onDismiss = { showCreatePlaylist = false },
                    onConfirm = { name, desc ->
                        viewModel.createPlaylist(name, desc)
                        showCreatePlaylist = false
                    },
                )
            }

            pendingPlaylistSong?.let { song ->
                AddToPlaylistDialog(
                    song = song,
                    playlists = playlists,
                    onDismiss = { pendingPlaylistSong = null },
                    onSelectPlaylist = { pw -> viewModel.addSongToPlaylist(pw.playlist.id, song, pw.playlist.name) },
                    onCreateNew = { showCreatePlaylist = true },
                )
            }

            if (showSleepTimer) {
                SleepTimerDialog(
                    activeMinutes = playback.sleepTimerMinutesRemaining,
                    onDismiss = { showSleepTimer = false },
                    onSelectMinutes = viewModel.playbackController::setSleepTimer,
                )
            }

            if (showImportPlaylist) {
                ImportPlaylistDialog(
                    isImporting = isImportingPlaylist,
                    statusText = importPlaylistStatus,
                    errorText = importPlaylistError,
                    onDismiss = {
                        viewModel.clearImportPlaylistError()
                        showImportPlaylist = false
                    },
                    onImport = { url, downloadAll ->
                        viewModel.importPlaylistFromUrl(url, downloadAll) { newPlaylistId ->
                            showImportPlaylist = false
                            currentTab = TopTab.LIBRARY
                            viewModel.setLibraryFilter(LibraryFilter.PLAYLISTS)
                            activePlaylistId = newPlaylistId
                        }
                    },
                )
            }
        }
    }
}
