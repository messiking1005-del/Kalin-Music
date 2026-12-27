// Kalin Music 503 — Free and open-source Android music player (GPL-3.0)
// Based on Mochy Music by realidkroo (https://github.com/realidkroo/mochy-music).
// Original upstream projects: ViviMusic (vivizzz007) and Metrolist (MetrolistGroup).

package com.kalin.music

import android.app.Application
import com.kalin.music.data.KalinRepository
import com.kalin.music.playback.AudioFxEngine
import com.kalin.music.playback.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class KalinMusicApp : Application() {

    lateinit var repository: KalinRepository
        private set
    lateinit var fxEngine: AudioFxEngine
        private set
    lateinit var playbackController: PlaybackController
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        repository = KalinRepository(this)
        fxEngine = AudioFxEngine()
        playbackController = PlaybackController(
            context = this,
            fxEngine = fxEngine,
            onSongStarted = { song ->
                appScope.launch { repository.recordSongPlay(song.id) }
            },
        )
    }

    override fun onTerminate() {
        playbackController.release()
        super.onTerminate()
    }
}
