package com.kalin.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.kalin.music.MainActivity
import com.kalin.music.R
import com.kalin.music.playback.KalinPlaybackService

class KalinGlassWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
        val title = prefs.getString(KEY_TITLE, null) ?: context.getString(R.string.app_name)
        val artist = prefs.getString(KEY_ARTIST, null) ?: DEFAULT_SUBTITLE
        val isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false)
        appWidgetIds.forEach { widgetId ->
            val views = buildRemoteViews(context, title, artist, isPlaying)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        private const val WIDGET_PREFS = "kalin_widget_state"
        private const val KEY_TITLE = "title"
        private const val KEY_ARTIST = "artist"
        private const val KEY_IS_PLAYING = "is_playing"
        private const val DEFAULT_SUBTITLE = "Toca para reproducir"

        fun updateAllWidgets(
            context: Context,
            title: String,
            artist: String,
            isPlaying: Boolean
        ) {
            context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TITLE, title)
                .putString(KEY_ARTIST, artist)
                .putBoolean(KEY_IS_PLAYING, isPlaying)
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, KalinGlassWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            val views = buildRemoteViews(context, title, artist, isPlaying)
            ids.forEach { widgetId ->
                manager.updateAppWidget(widgetId, views)
            }
        }

        private fun buildRemoteViews(
            context: Context,
            title: String,
            artist: String,
            isPlaying: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_kalin_glass)
            views.setTextViewText(R.id.widget_title, title.ifBlank { context.getString(R.string.app_name) })
            views.setTextViewText(R.id.widget_artist, artist.ifBlank { DEFAULT_SUBTITLE })
            views.setImageViewResource(
                R.id.widget_play_pause,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                100,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPending)

            views.setOnClickPendingIntent(
                R.id.widget_prev,
                servicePendingIntent(context, 101, KalinPlaybackService.ACTION_PREV, foreground = false)
            )
            views.setOnClickPendingIntent(
                R.id.widget_play_pause,
                servicePendingIntent(context, 102, KalinPlaybackService.ACTION_TOGGLE_PLAY, foreground = !isPlaying)
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                servicePendingIntent(context, 103, KalinPlaybackService.ACTION_NEXT, foreground = false)
            )
            return views
        }

        private fun servicePendingIntent(
            context: Context,
            requestCode: Int,
            action: String,
            foreground: Boolean
        ): PendingIntent {
            val intent = Intent(context, KalinPlaybackService::class.java).apply {
                this.action = action
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return if (foreground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PendingIntent.getForegroundService(context, requestCode, intent, flags)
            } else {
                PendingIntent.getService(context, requestCode, intent, flags)
            }
        }
    }
}
