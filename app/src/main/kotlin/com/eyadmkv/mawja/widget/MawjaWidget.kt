package com.eyadmkv.mawja.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.RemoteViews
import com.eyadmkv.mawja.MainActivity
import com.eyadmkv.mawja.R
import java.util.concurrent.Executors

/**
 * The home screen widget: what is playing, and a play/pause that works without opening the app.
 *
 * Every update asks the playback service what is playing; nothing is kept between updates, so a
 * reboot, a process death, or a widget added while the app is dead all draw the truth. The play
 * button sends [ACTION_TOGGLE] to the service, so tapping it never opens the app.
 */
abstract class MawjaWidget : AppWidgetProvider() {

    /** The layout this widget draws. */
    abstract val layout: Int

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        val appContext = context.applicationContext
        EXECUTOR.execute {
            try {
                update(appContext, manager, ids, this)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            onUpdate(context, manager, manager.getAppWidgetIds(ComponentName(context, javaClass)))
            return
        }
        if (intent.action != ACTION_TOGGLE) {
            super.onReceive(context, intent)
            return
        }
        // The controller connects off the main thread, so the broadcast is kept alive with
        // goAsync rather than hoping the process outlives the work.
        val pending = goAsync()
        val appContext = context.applicationContext
        val provider = this
        EXECUTOR.execute {
            try {
                val controller = connectController(appContext)
                if (controller != null) {
                    try {
                        onMain(appContext) { if (controller.isPlaying) controller.pause() else controller.play() }
                    } finally {
                        onMain(appContext) { controller.release() }
                    }
                }
                val manager = AppWidgetManager.getInstance(appContext)
                val ids = manager.getAppWidgetIds(ComponentName(appContext, provider.javaClass))
                update(appContext, manager, ids, provider)
            } finally {
                pending.finish()
            }
        }
    }

    private fun update(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        provider: MawjaWidget,
    ) {
        if (ids.isEmpty()) return
        var state = NowPlaying.Nothing
        val controller = connectController(context)
        if (controller != null) {
            try {
                state = onMain(context) { controller.nowPlaying() }
            } finally {
                onMain(context) { controller.release() }
            }
        }
        val artwork = loadArtwork(state.artworkUri, ARTWORK_MAX_PX)
        ids.forEach { id -> manager.updateAppWidget(id, draw(context, provider, state, artwork)) }
    }

    private fun draw(
        context: Context,
        provider: MawjaWidget,
        state: NowPlaying,
        artwork: Bitmap?,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, provider.layout)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, open)

        if (state.hasSomething) {
            views.setTextViewText(R.id.widget_title, state.title)
            views.setTextViewText(R.id.widget_station, state.station.orEmpty())
        } else {
            views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_idle_title))
            views.setTextViewText(R.id.widget_station, context.getString(R.string.widget_idle_body))
        }

        if (artwork != null) {
            views.setImageViewBitmap(R.id.widget_artwork, artwork)
        } else {
            views.setImageViewResource(R.id.widget_artwork, R.drawable.widget_artwork_fallback)
        }

        views.setImageViewResource(
            R.id.widget_toggle,
            if (state.playing) R.drawable.widget_pause else R.drawable.widget_play,
        )
        views.setContentDescription(
            R.id.widget_toggle,
            context.getString(if (state.playing) R.string.widget_pause else R.string.widget_play),
        )
        // With nothing playing there is nothing to pause, so the button opens the app instead.
        views.setOnClickPendingIntent(
            R.id.widget_toggle,
            if (state.hasSomething) toggleIntent(context, provider) else open,
        )
        return views
    }

    private fun toggleIntent(context: Context, provider: MawjaWidget): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, provider.javaClass).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private companion object {
        const val ARTWORK_MAX_PX = 192
        const val ACTION_REFRESH = "com.eyadmkv.mawja.widget.REFRESH"
        const val ACTION_TOGGLE = "com.eyadmkv.mawja.widget.TOGGLE"
        val EXECUTOR = Executors.newSingleThreadExecutor()
    }
}

/** The 4x2 widget: artwork, two lines of text, and the play control. */
class MawjaWidgetWide : MawjaWidget() {
    override val layout: Int = R.layout.widget_wide
}

/** The 2x2 widget: the same three things, in a square. */
class MawjaWidgetSmall : MawjaWidget() {
    override val layout: Int = R.layout.widget_small
}
