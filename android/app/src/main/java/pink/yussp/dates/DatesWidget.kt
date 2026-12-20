package pink.yussp.dates

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Home screen widget: the next date in large type, then the three after it.
// It follows the app theme and opens the app when tapped.
class DatesWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(context, manager, it) }
    }

    companion object {
        fun updateAll(ctx: Context) {
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = manager.getAppWidgetIds(ComponentName(ctx, DatesWidget::class.java))
            ids.forEach { render(ctx, manager, it) }
        }

        private val ROWS = listOf(
            Triple(R.id.widget_r1, R.id.widget_r1_name, R.id.widget_r1_date),
            Triple(R.id.widget_r2, R.id.widget_r2_name, R.id.widget_r2_date),
            Triple(R.id.widget_r3, R.id.widget_r3_name, R.id.widget_r3_date)
        )

        private fun render(ctx: Context, manager: AppWidgetManager, id: Int) {
            val key = runCatching { Store.prefs(ctx).getString("theme", "cream") }.getOrNull() ?: "cream"
            val p = paletteFor(key, ctx)
            val today = LocalDate.now()
            val upcoming = sortByDays(Store.load(ctx), today)
            val next = upcoming.firstOrNull()
            val views = RemoteViews(ctx.packageName, R.layout.widget_dates)

            views.setImageViewBitmap(R.id.widget_bg, background(p))
            views.setTextColor(R.id.widget_kicker, p.accent.toArgb())
            views.setTextColor(R.id.widget_count, p.ink.toArgb())
            views.setTextColor(R.id.widget_name, p.muted.toArgb())
            views.setTextViewText(R.id.widget_kicker, ctx.getString(R.string.next_up))

            if (next == null) {
                views.setTextViewText(R.id.widget_count, ctx.getString(R.string.widget_empty))
                views.setViewVisibility(R.id.widget_name, View.GONE)
            } else {
                views.setTextViewText(R.id.widget_count, countdown(next.daysUntil(today), ctx))
                views.setTextViewText(R.id.widget_name, "${next.name} · ${typeLabel(next, ctx)}")
                views.setViewVisibility(R.id.widget_name, View.VISIBLE)
            }

            val format = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
            val after = upcoming.drop(1)
            ROWS.forEachIndexed { i, (row, nameId, dateId) ->
                val e = after.getOrNull(i)
                if (e == null) {
                    views.setViewVisibility(row, View.GONE)
                } else {
                    views.setViewVisibility(row, View.VISIBLE)
                    views.setTextViewText(nameId, e.name)
                    views.setTextColor(nameId, p.ink.toArgb())
                    views.setTextViewText(dateId, e.next(today).format(format))
                    views.setTextColor(dateId, p.accent.toArgb())
                }
            }

            val open = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                next?.let { putExtra(Reminders.EXTRA_ENTRY_ID, it.id) }
            }
            val tap = PendingIntent.getActivity(
                ctx, 9001, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, tap)
            manager.updateAppWidget(id, views)
        }

        // Card background with a soft accent glow in the corner, drawn once per render.
        private fun background(p: Palette): Bitmap {
            val w = 840
            val h = 420
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
            canvas.clipPath(Path().apply { addRoundRect(rect, 64f, 64f, Path.Direction.CW) })
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = p.card.toArgb()
            canvas.drawRect(rect, paint)
            paint.color = p.accent.toArgb()
            paint.alpha = 40
            canvas.drawCircle(w - 40f, 40f, 260f, paint)
            return bmp
        }
    }
}
