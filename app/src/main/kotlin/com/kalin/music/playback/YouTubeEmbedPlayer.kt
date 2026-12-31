package com.kalin.music.playback

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reproductor oficial de YouTube basado en YouTube IFrame Player API
 * (https://www.youtube.com/iframe_api) ejecutado dentro de un WebView HTTPS.
 *
 * No extrae URLs directas de googlevideo.com, no descifra firmas y no evade
 * verificaciones anti-bot ni restricciones de acceso de YouTube.
 */
class YouTubeEmbedPlayer(
    private val callbacks: Callbacks,
) {
    interface Callbacks {
        fun onPlaybackState(videoId: String, isPlaying: Boolean, isBuffering: Boolean)
        fun onProgress(videoId: String, positionMs: Long, durationMs: Long)
        fun onEnded(videoId: String)
        fun onError(videoId: String, message: String)
    }

    companion object {
        private const val PLAYER_ORIGIN = "https://kalinmusic503.app"
        private const val LOAD_TIMEOUT_MS = 15_000L
        private const val BRIDGE_NAME = "KalinYTBridge"
        private val VIDEO_ID_REGEX = Regex("""^[A-Za-z0-9_-]{6,20}$""")

        fun mapYouTubeErrorCode(code: Int): String = when (code) {
            2 -> "Error al iniciar la reproducción: identificador de canción no válido (código 2)."
            5 -> "Error al iniciar la reproducción: el reproductor HTML5 de YouTube no pudo iniciar el audio (código 5)."
            100 -> "Canción no disponible: fue eliminada, ocultada o marcada como privada en YouTube (código 100)."
            101, 150 -> "Restricción de YouTube: el propietario de la canción no permite reproducirla en reproductores integrados (código $code)."
            153 -> "Restricción de YouTube: error de verificación de origen/referencia del reproductor (código 153)."
            else -> "Error al iniciar la reproducción: YouTube devolvió un error inesperado (código $code)."
        }

        fun mapWebViewError(errorCode: Int): String = when (errorCode) {
            WebViewClient.ERROR_AUTHENTICATION,
            WebViewClient.ERROR_PROXY_AUTHENTICATION ->
                "Error de autenticación: no se pudo validar el acceso al reproductor de YouTube."
            WebViewClient.ERROR_TIMEOUT ->
                "Tiempo de espera agotado: el reproductor oficial de YouTube tardó demasiado en responder."
            WebViewClient.ERROR_HOST_LOOKUP,
            WebViewClient.ERROR_CONNECT,
            WebViewClient.ERROR_IO,
            WebViewClient.ERROR_REDIRECT_LOOP ->
                "Error de conexión: no se pudo conectar con YouTube. Verifica tu Wi-Fi o datos móviles."
            else ->
                "Error al iniciar la reproducción: no se pudo cargar el reproductor oficial de YouTube."
        }

        fun mapHttpError(statusCode: Int): String = when (statusCode) {
            401, 403 -> "Error de autenticación: YouTube rechazó el acceso (HTTP $statusCode)."
            404, 410 -> "Canción no disponible: el contenido solicitado ya no existe en YouTube (HTTP $statusCode)."
            408, 504 -> "Tiempo de espera agotado: YouTube no respondió a tiempo (HTTP $statusCode)."
            429 -> "Restricción de YouTube: demasiadas solicitudes seguidas desde esta red (HTTP 429)."
            in 500..599 -> "Error de conexión: los servidores de YouTube no respondieron correctamente (HTTP $statusCode)."
            else -> "Error al iniciar la reproducción: respuesta inesperada de YouTube (HTTP $statusCode)."
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var webView: WebView? = null
    private var apiReady = false
    private var isBootstrapping = false
    private var pageLoadedOnce = false
    private var released = false

    private var currentVideoId: String? = null
    private var pendingVideoId: String? = null
    private var pendingSpeed: Float = 1.0f
    private var pendingAutoPlay: Boolean = false
    private var currentSpeed: Float = 1.0f
    private var lastKnownPlaying = false
    private var keepAliveInBackground = false
    private var activeSessionToken: Int = 0
    private var timeoutJob: Job? = null

    /**
     * WebView especializado para audio en segundo plano: mientras haya música reproduciéndose
     * o cargando dentro del servicio foreground `mediaPlayback`, evita que Chromium congele
     * el motor HTML5 y los temporizadores al salir de la app o abrir un juego.
     */
    private class BackgroundAudioWebView(context: Context) : WebView(context) {
        @Volatile
        var keepAlive: Boolean = false

        override fun onWindowVisibilityChanged(visibility: Int) {
            if (keepAlive && visibility != View.VISIBLE) {
                super.onWindowVisibilityChanged(View.VISIBLE)
            } else {
                super.onWindowVisibilityChanged(visibility)
            }
        }

        override fun onVisibilityChanged(changedView: View, visibility: Int) {
            if (keepAlive && visibility != View.VISIBLE) {
                super.onVisibilityChanged(changedView, View.VISIBLE)
            } else {
                super.onVisibilityChanged(changedView, visibility)
            }
        }

        override fun onPause() {
            if (!keepAlive) {
                super.onPause()
            }
        }
    }

    fun setBackgroundKeepAlive(enabled: Boolean) {
        keepAliveInBackground = enabled
        val wv = webView ?: return
        (wv as? BackgroundAudioWebView)?.keepAlive = enabled
        if (enabled) {
            mainHandler.post {
                if (!released) {
                    wv.onResume()
                    wv.resumeTimers()
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun attachWebView(context: Context): WebView {
        val existing = webView
        if (existing != null) {
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }

        val wv = BackgroundAudioWebView(context.applicationContext).apply {
            keepAlive = keepAliveInBackground
            setBackgroundColor(Color.TRANSPARENT)
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                cacheMode = WebSettings.LOAD_DEFAULT
                useWideViewPort = false
                loadWithOverviewMode = false
                setSupportZoom(false)
                builtInZoomControls = false
                displayZoomControls = false
            }

            runCatching {
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)
                cookieManager.setAcceptThirdPartyCookies(this, true)
            }

            addJavascriptInterface(PlayerJsBridge(), BRIDGE_NAME)

            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean = true
                override fun getDefaultVideoPoster(): Bitmap =
                    Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val host = request?.url?.host?.lowercase().orEmpty()
                    val isAllowed = host == "www.youtube.com" ||
                        host == "youtube.com" ||
                        host == "www.youtube-nocookie.com" ||
                        host.endsWith(".youtube.com") ||
                        host.endsWith(".ytimg.com") ||
                        host.endsWith(".googlevideo.com") ||
                        host == "kalinmusic503.app"
                    return !isAllowed
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    if (request?.isForMainFrame == true) {
                        isBootstrapping = false
                        apiReady = false
                        val activeId = currentVideoId ?: pendingVideoId ?: return
                        failCurrent(
                            videoId = activeId,
                            message = mapWebViewError(error?.errorCode ?: WebViewClient.ERROR_UNKNOWN),
                        )
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?,
                ) {
                    if (request?.isForMainFrame == true) {
                        val code = errorResponse?.statusCode ?: return
                        if (code >= 400) {
                            isBootstrapping = false
                            apiReady = false
                            val activeId = currentVideoId ?: pendingVideoId ?: return
                            failCurrent(
                                videoId = activeId,
                                message = mapHttpError(code),
                            )
                        }
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?,
                ) {
                    handler?.cancel()
                    isBootstrapping = false
                    apiReady = false
                    val activeId = currentVideoId ?: pendingVideoId ?: return
                    failCurrent(
                        videoId = activeId,
                        message = "Error de conexión: no se pudo verificar la conexión segura con YouTube.",
                    )
                }
            }
        }

        webView = wv
        if (pendingVideoId != null && !pageLoadedOnce) {
            bootstrapPlayer(wv)
        }
        return wv
    }

    fun loadAndPlay(videoId: String, speed: Float = 1.0f) {
        if (released) return
        if (!VIDEO_ID_REGEX.matches(videoId)) {
            callbacks.onError(
                videoId = videoId,
                message = "Error al iniciar la reproducción: identificador de canción no válido.",
            )
            return
        }

        activeSessionToken++
        val token = activeSessionToken
        currentVideoId = videoId
        currentSpeed = speed.coerceIn(0.25f, 2.0f)
        pendingVideoId = videoId
        pendingSpeed = currentSpeed
        pendingAutoPlay = true
        lastKnownPlaying = false
        setBackgroundKeepAlive(true)

        callbacks.onPlaybackState(videoId, isPlaying = false, isBuffering = true)
        startLoadTimeout(videoId, token)

        val wv = webView
        if (wv == null) {
            // El WebView aún se está adjuntando en Compose; se iniciará al completarse attachWebView.
            return
        }

        wv.onResume()
        wv.resumeTimers()

        if (!apiReady) {
            if (!isBootstrapping) {
                bootstrapPlayer(wv)
            }
            return
        }

        dispatchLoadJs(wv, videoId, currentSpeed)
    }

    fun play() {
        val vid = currentVideoId ?: return
        val wv = webView ?: return
        if (!apiReady) {
            loadAndPlay(vid, currentSpeed)
            return
        }
        setBackgroundKeepAlive(true)
        wv.onResume()
        wv.resumeTimers()
        activeSessionToken++
        startLoadTimeout(vid, activeSessionToken)
        evalJs(wv, "window.kalinYT && window.kalinYT.play();")
    }

    fun pause() {
        timeoutJob?.cancel()
        lastKnownPlaying = false
        setBackgroundKeepAlive(false)
        val wv = webView ?: return
        if (apiReady) {
            evalJs(wv, "window.kalinYT && window.kalinYT.pause();")
        }
        currentVideoId?.let { callbacks.onPlaybackState(it, isPlaying = false, isBuffering = false) }
    }

    fun seekTo(positionMs: Long) {
        val wv = webView ?: return
        if (!apiReady) return
        val sec = (positionMs.coerceAtLeast(0L) / 1000.0)
        evalJs(wv, "window.kalinYT && window.kalinYT.seekTo($sec);")
    }

    fun setSpeed(speed: Float) {
        currentSpeed = speed.coerceIn(0.25f, 2.0f)
        val wv = webView ?: return
        if (!apiReady) return
        evalJs(wv, "window.kalinYT && window.kalinYT.setSpeed($currentSpeed);")
    }

    fun setVolume(volumePercent: Int) {
        val clamped = volumePercent.coerceIn(0, 100)
        val wv = webView ?: return
        if (!apiReady) return
        evalJs(wv, "window.kalinYT && window.kalinYT.setVolume($clamped);")
    }

    fun stop() {
        activeSessionToken++
        timeoutJob?.cancel()
        currentVideoId = null
        pendingVideoId = null
        pendingAutoPlay = false
        lastKnownPlaying = false
        setBackgroundKeepAlive(false)
        val wv = webView ?: return
        if (apiReady) {
            evalJs(wv, "window.kalinYT && window.kalinYT.stop();")
        }
    }

    fun release() {
        released = true
        timeoutJob?.cancel()
        currentVideoId = null
        pendingVideoId = null
        apiReady = false
        isBootstrapping = false
        webView?.let { wv ->
            mainHandler.post {
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.removeJavascriptInterface(BRIDGE_NAME)
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
        }
        webView = null
    }

    private fun bootstrapPlayer(wv: WebView) {
        isBootstrapping = true
        pageLoadedOnce = true
        wv.loadDataWithBaseURL(
            "$PLAYER_ORIGIN/",
            buildPlayerHtml(),
            "text/html",
            "UTF-8",
            null,
        )
    }

    private fun dispatchLoadJs(wv: WebView, videoId: String, speed: Float) {
        pendingVideoId = null
        pendingAutoPlay = false
        evalJs(wv, "window.kalinYT && window.kalinYT.load('$videoId', $speed);")
    }

    private fun evalJs(wv: WebView, script: String) {
        mainHandler.post {
            if (!released) {
                wv.evaluateJavascript(script, null)
            }
        }
    }

    private fun startLoadTimeout(videoId: String, token: Int) {
        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(LOAD_TIMEOUT_MS)
            if (token == activeSessionToken && currentVideoId == videoId && !lastKnownPlaying) {
                failCurrent(
                    videoId = videoId,
                    message = "Tiempo de espera agotado: la canción tardó demasiado en iniciar. Revisa tu conexión e intenta de nuevo.",
                )
            }
        }
    }

    private fun failCurrent(videoId: String, message: String) {
        timeoutJob?.cancel()
        pendingAutoPlay = false
        pendingVideoId = null
        lastKnownPlaying = false
        setBackgroundKeepAlive(false)
        callbacks.onPlaybackState(videoId, isPlaying = false, isBuffering = false)
        callbacks.onError(videoId, message)
    }

    private inner class PlayerJsBridge {
        @JavascriptInterface
        fun onReady() {
            mainHandler.post {
                if (released) return@post
                apiReady = true
                isBootstrapping = false
                val wv = webView ?: return@post
                val pendingId = pendingVideoId
                if (pendingId != null && pendingAutoPlay && pendingId == currentVideoId) {
                    dispatchLoadJs(wv, pendingId, pendingSpeed)
                }
            }
        }

        @JavascriptInterface
        fun onStateChange(state: Int) {
            mainHandler.post {
                if (released) return@post
                val vid = currentVideoId ?: return@post
                when (state) {
                    1 -> { // YT.PlayerState.PLAYING
                        timeoutJob?.cancel()
                        lastKnownPlaying = true
                        setBackgroundKeepAlive(true)
                        callbacks.onPlaybackState(vid, isPlaying = true, isBuffering = false)
                    }
                    2 -> { // YT.PlayerState.PAUSED
                        timeoutJob?.cancel()
                        lastKnownPlaying = false
                        setBackgroundKeepAlive(false)
                        callbacks.onPlaybackState(vid, isPlaying = false, isBuffering = false)
                    }
                    3 -> { // YT.PlayerState.BUFFERING
                        lastKnownPlaying = false
                        setBackgroundKeepAlive(true)
                        callbacks.onPlaybackState(vid, isPlaying = false, isBuffering = true)
                    }
                    0 -> { // YT.PlayerState.ENDED
                        timeoutJob?.cancel()
                        lastKnownPlaying = false
                        callbacks.onPlaybackState(vid, isPlaying = false, isBuffering = false)
                        callbacks.onEnded(vid)
                    }
                    -1, 5 -> { // UNSTARTED / CUED
                        lastKnownPlaying = false
                        callbacks.onPlaybackState(vid, isPlaying = false, isBuffering = false)
                    }
                }
            }
        }

        @JavascriptInterface
        fun onProgress(positionSec: Double, durationSec: Double) {
            mainHandler.post {
                if (released) return@post
                val vid = currentVideoId ?: return@post
                val posMs = if (positionSec.isFinite() && positionSec >= 0.0) (positionSec * 1000.0).toLong() else 0L
                val durMs = if (durationSec.isFinite() && durationSec > 0.0) (durationSec * 1000.0).toLong() else 0L
                callbacks.onProgress(vid, posMs, durMs)
            }
        }

        @JavascriptInterface
        fun onError(code: Int) {
            mainHandler.post {
                if (released) return@post
                val vid = currentVideoId ?: pendingVideoId ?: return@post
                failCurrent(vid, mapYouTubeErrorCode(code))
            }
        }

        @JavascriptInterface
        fun onApiError(reason: String?) {
            mainHandler.post {
                if (released) return@post
                isBootstrapping = false
                apiReady = false
                val vid = currentVideoId ?: pendingVideoId ?: return@post
                val msg = if (reason.equals("timeout", ignoreCase = true)) {
                    "Tiempo de espera agotado: no se pudo cargar el reproductor oficial de YouTube."
                } else {
                    "Error de conexión: no se pudo cargar el reproductor oficial de YouTube."
                }
                failCurrent(vid, msg)
            }
        }
    }

    private fun buildPlayerHtml(): String = """
        <!DOCTYPE html>
        <html lang="es">
        <head>
          <meta charset="UTF-8">
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <meta name="referrer" content="strict-origin-when-cross-origin">
          <style>
            html, body, #yt-player {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              overflow: hidden;
              background: transparent;
            }
          </style>
        </head>
        <body>
          <div id="yt-player"></div>
          <script>
            (function() {
              var player = null;
              var ready = false;
              var pending = null;
              var progressTimer = null;
              var apiTimeout = setTimeout(function() {
                if (!ready && window.$BRIDGE_NAME) {
                  window.$BRIDGE_NAME.onApiError('timeout');
                }
              }, 12000);

              function stopProgress() {
                if (progressTimer !== null) {
                  clearInterval(progressTimer);
                  progressTimer = null;
                }
              }

              function startProgress() {
                stopProgress();
                progressTimer = setInterval(function() {
                  if (!player || !ready) return;
                  try {
                    var pos = Number(player.getCurrentTime()) || 0;
                    var dur = Number(player.getDuration()) || 0;
                    if (window.$BRIDGE_NAME) {
                      window.$BRIDGE_NAME.onProgress(pos, dur);
                    }
                  } catch (e) {}
                }, 250);
              }

              function emitCurrentProgress() {
                if (!player || !ready) return;
                try {
                  var pos = Number(player.getCurrentTime()) || 0;
                  var dur = Number(player.getDuration()) || 0;
                  if (window.$BRIDGE_NAME) {
                    window.$BRIDGE_NAME.onProgress(pos, dur);
                  }
                } catch (e) {}
              }

              window.onYouTubeIframeAPIReady = function() {
                clearTimeout(apiTimeout);
                player = new YT.Player('yt-player', {
                  width: '100%',
                  height: '100%',
                  playerVars: {
                    autoplay: 1,
                    controls: 0,
                    disablekb: 1,
                    fs: 0,
                    iv_load_policy: 3,
                    modestbranding: 1,
                    playsinline: 1,
                    rel: 0,
                    enablejsapi: 1,
                    origin: '$PLAYER_ORIGIN'
                  },
                  events: {
                    onReady: function() {
                      ready = true;
                      if (window.$BRIDGE_NAME) {
                        window.$BRIDGE_NAME.onReady();
                      }
                      if (pending) {
                        var job = pending;
                        pending = null;
                        window.kalinYT.load(job.videoId, job.speed);
                      }
                    },
                    onStateChange: function(event) {
                      var state = event.data;
                      if (state === 1) {
                        startProgress();
                        emitCurrentProgress();
                      } else {
                        stopProgress();
                        if (state === 2 || state === 0) {
                          emitCurrentProgress();
                        }
                      }
                      if (window.$BRIDGE_NAME) {
                        window.$BRIDGE_NAME.onStateChange(state);
                      }
                    },
                    onError: function(event) {
                      stopProgress();
                      if (window.$BRIDGE_NAME) {
                        window.$BRIDGE_NAME.onError(Number(event.data) || 0);
                      }
                    }
                  }
                });
              };

              window.kalinYT = {
                load: function(videoId, speed) {
                  if (!ready || !player) {
                    pending = { videoId: videoId, speed: speed };
                    return;
                  }
                  stopProgress();
                  try {
                    player.loadVideoById({ videoId: videoId, startSeconds: 0, suggestedQuality: 'hd720' });
                    if (typeof player.setPlaybackQuality === 'function') {
                      player.setPlaybackQuality('hd720');
                    }
                    if (speed && typeof player.setPlaybackRate === 'function') {
                      player.setPlaybackRate(speed);
                    }
                    if (typeof player.unMute === 'function') {
                      player.unMute();
                    }
                    if (typeof player.setVolume === 'function') {
                      player.setVolume(100);
                    }
                  } catch (e) {
                    if (window.$BRIDGE_NAME) {
                      window.$BRIDGE_NAME.onError(5);
                    }
                  }
                },
                play: function() {
                  if (!ready || !player) return;
                  try { player.playVideo(); } catch (e) {}
                },
                pause: function() {
                  stopProgress();
                  if (!ready || !player) return;
                  try { player.pauseVideo(); } catch (e) {}
                },
                stop: function() {
                  stopProgress();
                  if (!ready || !player) return;
                  try { player.stopVideo(); } catch (e) {}
                },
                seekTo: function(seconds) {
                  if (!ready || !player) return;
                  try {
                    player.seekTo(seconds, true);
                    emitCurrentProgress();
                  } catch (e) {}
                },
                setSpeed: function(speed) {
                  if (!ready || !player) return;
                  try { player.setPlaybackRate(speed); } catch (e) {}
                },
                setVolume: function(vol) {
                  if (!ready || !player) return;
                  try {
                    var clamped = Math.max(0, Math.min(100, Number(vol) || 0));
                    if (typeof player.unMute === 'function' && clamped > 0) {
                      player.unMute();
                    }
                    if (typeof player.setVolume === 'function') {
                      player.setVolume(clamped);
                    }
                  } catch (e) {}
                }
              };

              var tag = document.createElement('script');
              tag.src = 'https://www.youtube.com/iframe_api';
              tag.onerror = function() {
                clearTimeout(apiTimeout);
                if (window.$BRIDGE_NAME) {
                  window.$BRIDGE_NAME.onApiError('network');
                }
              };
              document.head.appendChild(tag);
            })();
          </script>
        </body>
        </html>
    """.trimIndent()
}
