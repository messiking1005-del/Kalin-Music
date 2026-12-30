package com.kalin.music.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.kalin.music.KalinMusicApp
import com.kalin.music.MainActivity
import com.kalin.music.R
import com.kalin.music.widget.KalinGlassWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Servicio en primer plano real (`mediaPlayback`) que mantiene viva la reproducción de
 * Kalin Music 503 tanto para YouTube IFrame API como para ExoPlayer cuando el usuario
 * sale de la app, bloquea la pantalla o abre un juego.
 *
 * Incluye:
 * - Notificación MediaStyle con controles (Anterior, Reproducir/Pausa, Siguiente, Cerrar)
 * - MediaSession del sistema (pantalla de bloqueo y audífonos Bluetooth)
 * - PARTIAL_WAKE_LOCK y WifiLock mientras hay audio activo o cargando
 */
class KalinPlaybackService : Service() {

    companion object {
        private const val CHANNEL_ID = "kalin_playback_channel"
        private const val NOTIFICATION_ID = 5031

        const val ACTION_START = "com.kalin.music.action.START_PLAYBACK_SERVICE"
        const val ACTION_PREV = "com.kalin.music.action.PREV"
        const val ACTION_TOGGLE_PLAY = "com.kalin.music.action.TOGGLE_PLAY"
        const val ACTION_NEXT = "com.kalin.music.action.NEXT"
        const val ACTION_STOP = "com.kalin.music.action.STOP"

        fun ensureStarted(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, KalinPlaybackService::class.java).apply {
                action = ACTION_START
            }
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var playbackController: PlaybackController
    private lateinit var notificationManager: NotificationManager
    private var mediaSession: MediaSession? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var isInForeground = false
    private var lastNotificationKey: String? = null
    private var lastSessionKey: String? = null
    private var autoPauseHeadsetEnabled = true
    private var autoPausedByHeadsetAtMs = 0L
    private var noisyReceiverRegistered = false
    private var audioManager: AudioManager? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && autoPauseHeadsetEnabled) {
                val st = playbackController.state.value
                if (st.isPlaying || st.isResolvingStream) {
                    autoPausedByHeadsetAtMs = System.currentTimeMillis()
                    playbackController.pauseIfPlaying()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val app = application as KalinMusicApp
        playbackController = app.playbackController
        notificationManager = getSystemService(NotificationManager::class.java)

        serviceScope.launch {
            app.repository.userSettings.collectLatest { settings ->
                autoPauseHeadsetEnabled = settings.autoPauseHeadset
            }
        }

        createNotificationChannel()
        initWakeLocks()
        initMediaSession()
        registerHeadsetObservers()
        observePlaybackState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PREV -> playbackController.skipPrevious()
            ACTION_TOGGLE_PLAY -> playbackController.togglePlayPause()
            ACTION_NEXT -> playbackController.skipNext()
            ACTION_STOP -> {
                playbackController.pauseIfPlaying()
                releaseWakeLocks()
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                isInForeground = false
                stopSelf()
                return START_NOT_STICKY
            }
        }

        // Android 8–15 exige promote inmediato a foreground tras startForegroundService()
        val currentState = playbackController.state.value
        promoteOrUpdateNotification(currentState, forceForeground = !isInForeground)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        val st = playbackController.state.value
        if (!st.isPlaying && !st.isResolvingStream) {
            releaseWakeLocks()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            isInForeground = false
            stopSelf()
        }
        // Si está reproduciendo, mantenemos vivo el servicio y el audio
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        unregisterHeadsetObservers()
        releaseWakeLocks()
        serviceScope.cancel()
        mediaSession?.run {
            isActive = false
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun observePlaybackState() {
        serviceScope.launch {
            playbackController.state.collectLatest { st ->
                val sessionKey = "${st.currentSong?.id}|${st.durationMs}|${st.isPlaying}|${st.isResolvingStream}|${st.speed}"
                if (sessionKey != lastSessionKey) {
                    lastSessionKey = sessionKey
                    updateMediaSession(st)
                }

                val notifKey = "${st.currentSong?.id}|${st.currentSong?.title}|${st.currentSong?.artist}|${st.isPlaying}|${st.isResolvingStream}"
                if (notifKey != lastNotificationKey) {
                    KalinGlassWidgetProvider.updateAllWidgets(
                        context = this@KalinPlaybackService,
                        title = st.currentSong?.title ?: getString(R.string.app_name),
                        artist = st.currentSong?.artist ?: "Toca para reproducir",
                        isPlaying = st.isPlaying || st.isResolvingStream,
                    )
                }

                if (st.isPlaying || st.isResolvingStream) {
                    acquireWakeLocks()
                    if (notifKey != lastNotificationKey || !isInForeground) {
                        lastNotificationKey = notifKey
                        promoteOrUpdateNotification(st, forceForeground = true)
                    }
                } else {
                    releaseWakeLocks()
                    if (st.currentSong != null) {
                        if (notifKey != lastNotificationKey || isInForeground) {
                            lastNotificationKey = notifKey
                            promoteOrUpdateNotification(st, forceForeground = false)
                        }
                    } else if (isInForeground) {
                        lastNotificationKey = null
                        ServiceCompat.stopForeground(this@KalinPlaybackService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        isInForeground = false
                    }
                }
            }
        }
    }

    private fun isHeadsetDevice(device: AudioDeviceInfo): Boolean {
        return when (device.type) {
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_USB_HEADSET -> true
            else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                device.type == AudioDeviceInfo.TYPE_BLE_HEADSET
        }
    }

    private fun registerHeadsetObservers() {
        runCatching {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            ContextCompat.registerReceiver(
                this,
                noisyReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
            noisyReceiverRegistered = true
        }
        runCatching {
            val manager = getSystemService(AudioManager::class.java) ?: return
            audioManager = manager
            val callback = object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                    if (!autoPauseHeadsetEnabled) return
                    val hasHeadset = addedDevices?.any { isHeadsetDevice(it) } == true
                    if (!hasHeadset) return
                    val pausedAt = autoPausedByHeadsetAtMs
                    val elapsed = System.currentTimeMillis() - pausedAt
                    if (pausedAt > 0L && elapsed in 0..600_000L) {
                        val st = playbackController.state.value
                        if (st.currentSong != null && !st.isPlaying && !st.isResolvingStream) {
                            autoPausedByHeadsetAtMs = 0L
                            playbackController.togglePlayPause()
                        }
                    }
                }
            }
            audioDeviceCallback = callback
            manager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        }
    }

    private fun unregisterHeadsetObservers() {
        if (noisyReceiverRegistered) {
            runCatching { unregisterReceiver(noisyReceiver) }
            noisyReceiverRegistered = false
        }
        val callback = audioDeviceCallback
        if (callback != null) {
            runCatching { audioManager?.unregisterAudioDeviceCallback(callback) }
            audioDeviceCallback = null
        }
    }

    private fun initMediaSession() {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val launchPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession(this, "KalinMusic503Session").apply {
            setSessionActivity(launchPendingIntent)
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    if (!playbackController.state.value.isPlaying) {
                        playbackController.togglePlayPause()
                    }
                }

                override fun onPause() {
                    playbackController.pauseIfPlaying()
                }

                override fun onSkipToNext() {
                    playbackController.skipNext()
                }

                override fun onSkipToPrevious() {
                    playbackController.skipPrevious()
                }

                override fun onSeekTo(pos: Long) {
                    playbackController.seekTo(pos)
                }

                override fun onStop() {
                    playbackController.pauseIfPlaying()
                    releaseWakeLocks()
                    ServiceCompat.stopForeground(this@KalinPlaybackService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    isInForeground = false
                    stopSelf()
                }
            })
            isActive = true
        }
    }

    private fun updateMediaSession(st: PlaybackUiState) {
        val session = mediaSession ?: return
        val song = st.currentSong
        if (song != null) {
            val meta = MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, song.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, song.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, song.album)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, st.durationMs.coerceAtLeast(0L))
                .build()
            session.setMetadata(meta)
        }

        val pbState = when {
            st.isResolvingStream -> PlaybackState.STATE_BUFFERING
            st.isPlaying -> PlaybackState.STATE_PLAYING
            st.currentSong != null -> PlaybackState.STATE_PAUSED
            else -> PlaybackState.STATE_STOPPED
        }
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP

        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(pbState, st.positionMs.coerceAtLeast(0L), st.speed.coerceAtLeast(0.5f))
                .build()
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Reproducción de música",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Mantiene la música activa y muestra controles en segundo plano."
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun actionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, KalinPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun buildNotification(st: PlaybackUiState): Notification {
        val song = st.currentSong
        val title = song?.title ?: getString(R.string.app_name)
        val subtitle = when {
            st.isResolvingStream -> "Cargando audio… • ${song?.artist.orEmpty()}".trimEnd(' ', '•')
            song != null -> "${song.artist} • ${song.album}"
            else -> "Listo para reproducir"
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            10,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val prevAction = Notification.Action.Builder(
            android.R.drawable.ic_media_previous,
            "Anterior",
            actionPendingIntent(ACTION_PREV, 1),
        ).build()

        val playPauseAction = Notification.Action.Builder(
            if (st.isPlaying || st.isResolvingStream) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            if (st.isPlaying || st.isResolvingStream) "Pausar" else "Reproducir",
            actionPendingIntent(ACTION_TOGGLE_PLAY, 2),
        ).build()

        val nextAction = Notification.Action.Builder(
            android.R.drawable.ic_media_next,
            "Siguiente",
            actionPendingIntent(ACTION_NEXT, 3),
        ).build()

        val closeAction = Notification.Action.Builder(
            android.R.drawable.ic_menu_close_clear_cancel,
            "Cerrar",
            actionPendingIntent(ACTION_STOP, 4),
        ).build()

        val mediaStyle = Notification.MediaStyle()
            .setMediaSession(mediaSession?.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setSmallIcon(if (st.isPlaying) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(contentIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(st.isPlaying || st.isResolvingStream)
            .setDeleteIntent(actionPendingIntent(ACTION_STOP, 5))
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .addAction(closeAction)
            .setStyle(mediaStyle)
            .build()
    }

    private fun promoteOrUpdateNotification(st: PlaybackUiState, forceForeground: Boolean) {
        val notification = buildNotification(st)
        val shouldStayForeground = forceForeground || st.isPlaying || st.isResolvingStream
        if (shouldStayForeground) {
            val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            runCatching {
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgType)
                isInForeground = true
            }.onFailure {
                // Si el sistema bloqueó temporalmente foreground, al menos publicamos la notificación
                runCatching { notificationManager.notify(NOTIFICATION_ID, notification) }
            }
        } else {
            if (isInForeground) {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
                isInForeground = false
            }
            runCatching { notificationManager.notify(NOTIFICATION_ID, notification) }
        }
    }

    private fun initWakeLocks() {
        runCatching {
            val pm = getSystemService(PowerManager::class.java)
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "KalinMusic503:PlaybackWakeLock").apply {
                setReferenceCounted(false)
            }
        }
        runCatching {
            val wm = applicationContext.getSystemService(WifiManager::class.java)
            @Suppress("DEPRECATION")
            val lockMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wm.createWifiLock(lockMode, "KalinMusic503:PlaybackWifiLock").apply {
                setReferenceCounted(false)
            }
        }
    }

    private fun acquireWakeLocks() {
        runCatching {
            if (wakeLock?.isHeld == false) {
                // Renovación segura hasta 6 horas continuas sin bloquear de forma indefinida
                wakeLock?.acquire(6 * 60 * 60 * 1000L)
            }
        }
        runCatching {
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
        }
    }

    private fun releaseWakeLocks() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        runCatching {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        }
    }
}
