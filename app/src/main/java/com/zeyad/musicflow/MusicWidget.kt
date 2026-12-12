package com.zeyad.musicflow

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/** ودجت الشاشة الرئيسية: اسم الأغنية + السابق / تشغيل-إيقاف / التالي. */
class MusicWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetManager.updateAppWidget(appWidgetIds, MusicWidget.buildViews(context))
    }
}

object MusicWidget {
    const val ACTION_PREVIOUS = "com.zeyad.musicflow.action.PREVIOUS"
    const val ACTION_TOGGLE = "com.zeyad.musicflow.action.TOGGLE"
    const val ACTION_NEXT = "com.zeyad.musicflow.action.NEXT"

    private const val PREFS_NAME = "widget_state"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_PLAYING = "playing"

    /** بيتنادى من الـ Service كل ما الأغنية أو حالة التشغيل تتغير. */
    fun update(context: Context, title: String?, artist: String?, isPlaying: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TITLE, title)
            .putString(KEY_ARTIST, artist)
            .putBoolean(KEY_PLAYING, isPlaying)
            .apply()

        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, MusicWidgetProvider::class.java))
        if (ids.isNotEmpty()) manager.updateAppWidget(ids, buildViews(context))
    }

    fun buildViews(context: Context): RemoteViews {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isPlaying = prefs.getBoolean(KEY_PLAYING, false)

        return RemoteViews(context.packageName, R.layout.widget_music).apply {
            setTextViewText(
                R.id.widget_title,
                prefs.getString(KEY_TITLE, null) ?: context.getString(R.string.widget_idle_title),
            )
            setTextViewText(
                R.id.widget_artist,
                prefs.getString(KEY_ARTIST, null) ?: context.getString(R.string.widget_idle_subtitle),
            )
            setImageViewResource(
                R.id.widget_play,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )
            setOnClickPendingIntent(R.id.widget_prev, serviceIntent(context, ACTION_PREVIOUS, 1))
            setOnClickPendingIntent(R.id.widget_play, serviceIntent(context, ACTION_TOGGLE, 2))
            setOnClickPendingIntent(R.id.widget_next, serviceIntent(context, ACTION_NEXT, 3))
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
        }
    }

    private fun serviceIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, PlaybackService::class.java).setAction(action)
        return PendingIntent.getService(
            context, requestCode, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }
}
