package com.music.bitchord.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Bundle
import android.os.SystemClock
import android.widget.RemoteViews
import com.music.bitchord.MainActivity
import com.music.bitchord.R
import com.music.bitchord.playback.PlayerDeepLink
import kotlinx.coroutines.*

/** Three liquid-glass widgets: 4×2, 2×2 and 2×1. */
abstract class MediaWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = renderAsync(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle?) =
        renderAsync(context)

    private fun renderAsync(context: Context) {
        val pending = goAsync()
        val app = context.applicationContext
        scope.launch {
            try { withTimeoutOrNull(8_000) { render(app) } } finally { runCatching { pending.finish() } }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        private var ticker: Job? = null
        private var drawing: Job? = null

        private val widgets = listOf(
            MediaWidgetWide::class.java to R.layout.widget_glass_wide,
            MediaWidgetSquare::class.java to R.layout.widget_glass_square,
            MediaWidgetPill::class.java to R.layout.widget_glass_mini,
        )

        fun refresh(context: Context) {
            val app = context.applicationContext
            drawing?.cancel()
            drawing = scope.launch { render(app) }
        }

        private fun placed(context: Context): List<Pair<IntArray, Int>> {
            val manager = AppWidgetManager.getInstance(context)
            return widgets.map { (cls, layout) -> manager.getAppWidgetIds(ComponentName(context, cls)) to layout }
                .filter { it.first.isNotEmpty() }
        }

        private suspend fun render(context: Context) {
            runCatching {
                val targets = placed(context)
                if (targets.isEmpty()) return
                val manager = AppWidgetManager.getInstance(context)
                val s = MediaWidgetSnapshot.load(context)
                val cover = s.artworkUrl?.let { MediaWidgetArt.loadArtwork(context, it, 256) }
                for ((ids, layout) in targets) {
                    val art = cover?.let { rounded(it, if (layout == R.layout.widget_glass_mini) 0.5f else 0.18f) }
                    manager.updateAppWidget(ids, views(context, layout, s, art))
                }
                tick(context, s)
            }.onFailure { if (it is CancellationException) throw it }
        }

        /** Moves the progress bar once a second while a track is playing. */
        private fun tick(context: Context, s: MediaWidgetSnapshot) {
            ticker?.cancel()
            if (!s.isPlaying || s.durationMs <= 0) return
            ticker = scope.launch {
                while (isActive && position(s) < s.durationMs) {
                    delay(1_000)
                    for ((ids, layout) in placed(context)) {
                        val v = RemoteViews(context.packageName, layout)
                        progress(v, layout, s)
                        AppWidgetManager.getInstance(context).partiallyUpdateAppWidget(ids, v)
                    }
                }
            }
        }

        private fun position(s: MediaWidgetSnapshot): Long {
            val moved = if (s.isPlaying) SystemClock.elapsedRealtime() - s.savedAt else 0
            return (s.positionMs + moved).coerceIn(0, s.durationMs.coerceAtLeast(0))
        }

        private fun time(ms: Long) = "%d:%02d".format(ms / 60_000, ms / 1_000 % 60)

        private fun progress(v: RemoteViews, layout: Int, s: MediaWidgetSnapshot) {
            val at = position(s)
            val value = if (s.durationMs > 0) (at * 1000 / s.durationMs).toInt() else 0
            v.setProgressBar(R.id.widget_progress, 1000, value, false)
            if (layout == R.layout.widget_glass_wide) {
                v.setTextViewText(R.id.widget_elapsed, time(at))
                v.setTextViewText(R.id.widget_remaining, "-" + time(s.durationMs - at))
            }
            if (layout == R.layout.widget_glass_square) {
                v.setTextViewText(R.id.widget_elapsed, time(at) + " / " + time(s.durationMs))
            }
        }

        private fun views(context: Context, layout: Int, s: MediaWidgetSnapshot, art: Bitmap?): RemoteViews {
            val v = RemoteViews(context.packageName, layout)
            art?.let { v.setImageViewBitmap(R.id.widget_art, it) }
            v.setTextViewText(R.id.widget_title, if (s.hasTrack) s.title else context.getString(R.string.widget_nothing_played))
            v.setTextViewText(R.id.widget_artist, s.artist)
            v.setImageViewResource(R.id.widget_toggle, if (s.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play)
            progress(v, layout, s)

            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(PlayerDeepLink.EXTRA_OPEN_PLAYER, true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            v.setOnClickPendingIntent(R.id.widget_root, open)
            fun bind(id: Int, action: String) = v.setOnClickPendingIntent(
                id, if (s.hasTrack) MediaWidgetActions.pendingIntent(context, action) else open,
            )
            bind(R.id.widget_previous, MediaWidgetActions.ACTION_PREVIOUS)
            bind(R.id.widget_toggle, MediaWidgetActions.ACTION_TOGGLE)
            bind(R.id.widget_next, MediaWidgetActions.ACTION_NEXT)
            if (layout == R.layout.widget_glass_wide) {
                bind(R.id.widget_shuffle, MediaWidgetActions.ACTION_SHUFFLE)
                bind(R.id.widget_repeat, MediaWidgetActions.ACTION_REPEAT)
                val on = Color.YELLOW
                v.setInt(R.id.widget_shuffle, "setColorFilter", if (s.shuffleEnabled) on else Color.WHITE)
                v.setInt(R.id.widget_repeat, "setColorFilter", if (s.repeatMode != 0) on else Color.WHITE)
            }
            return v
        }

        private fun rounded(src: Bitmap, corner: Float): Bitmap {
            val size = 256
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawRoundRect(RectF(0f, 0f, 256f, 256f), size * corner, size * corner, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            val side = minOf(src.width, src.height)
            val x = (src.width - side) / 2
            val y = (src.height - side) / 2
            canvas.drawBitmap(src, Rect(x, y, x + side, y + side), Rect(0, 0, size, size), paint)
            return out
        }
    }
}

class MediaWidgetSquare : MediaWidget()
class MediaWidgetWide : MediaWidget()
class MediaWidgetPill : MediaWidget()
