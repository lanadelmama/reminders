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
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Home screen widget: the next date in large type, then as many of the next dates
// as the widget's current height allows. It is resizable, follows the app theme,
// and opens the app when tapped.
class DatesWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        render(context, manager, appWidgetId)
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
            try {
                manager.updateAppWidget(id, build(ctx, manager, id))
            } catch (e: Exception) {
                // Never leave a broken widget on the home screen: show a plain fallback instead.
                val fallback = RemoteViews(ctx.packageName, R.layout.widget_dates)
                fallback.setTextViewText(R.id.widget_count, ctx.getString(R.string.widget_empty))
                fallback.setViewVisibility(R.id.widget_name, View.GONE)
                ROWS.forEach { (row, _, _) -> fallback.setViewVisibility(row, View.GONE) }
                manager.updateAppWidget(id, fallback)
            }
        }

        private fun build(ctx: Context, manager: AppWidgetManager, id: Int): RemoteViews {
            val key = Store.prefs(ctx).getString("theme", "cream") ?: "cream"
            val p = paletteFor(key, ctx)
            val today = LocalDate.now()
            val upcoming = sortByDays(Store.load(ctx), today)
            val next = upcoming.firstOrNull()

            // Size decides how much fits: fewer rows and a smaller countdown when the widget is small.
            val options = manager.getAppWidgetOptions(id)
            val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180)
            val rowsToShow = when {
                height >= 230 -> 3
                height >= 170 -> 2
                height >= 130 -> 1
                else -> 0
            }
            val roomy = width >= 260 && height >= 150

            val views = RemoteViews(ctx.packageName, R.layout.widget_dates)
            views.setImageViewBitmap(R.id.widget_bg, background(p))
            views.setTextColor(R.id.widget_kicker, p.accent.toArgb())
            views.setTextColor(R.id.widget_count, p.ink.toArgb())
            views.setTextColor(R.id.widget_name, p.muted.toArgb())
            views.setTextViewText(R.id.widget_kicker, ctx.getString(R.string.next_up).uppercase())
            views.setTextViewTextSize(R.id.widget_count, TypedValue.COMPLEX_UNIT_SP, if (roomy) 26f else 20f)

            if (next == null) {
                views.setTextViewText(R.id.widget_count, ctx.getString(R.string.widget_empty))
                views.setViewVisibility(R.id.widget_name, View.GONE)
            } else {
                views.setTextViewText(R.id.widget_count, countdown(next.daysUntil(today), ctx))
                views.setTextViewText(R.id.widget_name, "${next.name} · ${typeLabel(next, ctx)}")
                views.setViewVisibility(R.id.widget_name, if (height >= 130) View.VISIBLE else View.GONE)
            }

            val format = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
            val after = upcoming.drop(1)
            ROWS.forEachIndexed { i, (row, nameId, dateId) ->
                val e = after.getOrNull(i)
                if (e == null || i >= rowsToShow) {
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
            return views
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
