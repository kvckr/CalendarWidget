package me.kvckr.calendarwidget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

class CalendarWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarGlanceWidget()
}

class CalendarGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            CalendarWidget()
        }
    }

    @Composable
    private fun CalendarWidget() {
        val context = LocalContext.current
        val size = LocalSize.current
        val today = LocalDate.now()
        val yearMonth = YearMonth.from(today)
        val bitmap = remember(size, yearMonth, today) {
            CalendarBitmapRenderer(
                size = size,
                density = context.resources.displayMetrics.density,
                yearMonth = yearMonth,
                today = today,
            ).render()
        }
        val openCalendarIntent = Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            Intent.CATEGORY_APP_CALENDAR
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        Image(
            provider = ImageProvider(bitmap),
            contentDescription = null,
            modifier = GlanceModifier
                .fillMaxSize()
                .clickable(actionStartActivity(openCalendarIntent)),
            contentScale = ContentScale.FillBounds,
        )
    }
}

/** Draws the entire widget as one surface so host layout cannot resize individual day cells. */
private class CalendarBitmapRenderer(
    private val size: DpSize,
    private val density: Float,
    private val yearMonth: YearMonth,
    private val today: LocalDate,
) {
    fun render(): Bitmap {
        val width = max(1, ceil(size.width.value * density).toInt())
        val height = max(1, ceil(size.height.value * density).toInt())
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val widthF = width.toFloat()
        val heightF = height.toFloat()

        canvas.drawColor(Color.TRANSPARENT)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isSubpixelText = true
        }

        // iOS Calendar widget look: white rounded card, red uppercase month header,
        // black weekdays with gray weekends, today as a red filled circle.
        // All coordinates below are fractions of the current widget size, so the same
        // proportions survive launcher resizing.
        paint.color = Color.WHITE
        canvas.drawRoundRect(
            RectF(0f, 0f, widthF, heightF),
            widthF * 0.135f,
            widthF * 0.135f,
            paint,
        )

        // Text sizes and the grid are fractions of the widget width, measured off the
        // reference iOS widget, so the look holds at any widget size.
        val columnStart = widthF * 0.135f
        val columnEnd = widthF * 0.865f
        fun columnCenter(index: Int): Float =
            columnStart + (columnEnd - columnStart) * index / 6f

        paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
        paint.textSize = widthF * 0.082f
        paint.color = ACCENT_RED
        paint.textAlign = Paint.Align.LEFT
        val month = yearMonth.month
            .getDisplayName(JavaTextStyle.FULL_STANDALONE, Locale.forLanguageTag("ru-RU"))
            .uppercase(Locale.forLanguageTag("ru-RU"))
        canvas.drawText(month, widthF * 0.108f, heightF * 0.17f, paint)

        paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        paint.textSize = widthF * 0.063f
        paint.textAlign = Paint.Align.CENTER
        val weekLabelBaseline = heightF * 0.285f
        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { index, label ->
            paint.color = if (index >= 5) WEEKEND_GRAY else LABEL_BLACK
            canvas.drawText(label, columnCenter(index), weekLabelBaseline, paint)
        }

        val firstDayOffset = yearMonth.atDay(1).dayOfWeek.value - 1
        val daysInMonth = yearMonth.lengthOfMonth()
        val rowCount = ceil((firstDayOffset + daysInMonth) / 7f).toInt()
        val firstRowBaseline = heightF * 0.415f
        val lastRowBaseline = heightF * 0.9f
        val rowStep = if (rowCount > 1) {
            (lastRowBaseline - firstRowBaseline) / (rowCount - 1)
        } else {
            0f
        }
        val dayTextSize = widthF * 0.077f
        val markerDiameter = widthF * 0.107f

        for (day in 1..daysInMonth) {
            val dayIndex = firstDayOffset + day - 1
            val week = dayIndex / 7
            val weekday = dayIndex % 7
            val centerX = columnCenter(weekday)
            val baseline = firstRowBaseline + rowStep * week
            val isToday = day == today.dayOfMonth && yearMonth == YearMonth.from(today)

            if (isToday) {
                paint.color = ACCENT_RED
                // Center the circle on the digits: cap height is ~0.7 of the text size.
                canvas.drawCircle(centerX, baseline - dayTextSize * 0.35f, markerDiameter / 2f, paint)
            }

            paint.typeface = if (isToday) {
                Typeface.create("sans-serif", Typeface.BOLD)
            } else {
                Typeface.create("sans-serif-medium", Typeface.NORMAL)
            }
            paint.textSize = dayTextSize
            paint.color = when {
                isToday -> Color.WHITE
                weekday >= 5 -> WEEKEND_GRAY
                else -> LABEL_BLACK
            }
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(day.toString(), centerX, baseline, paint)
        }

        return bitmap
    }

    private companion object {
        /** Coral red sampled from the reference widget's month header and today marker. */
        val ACCENT_RED = Color.rgb(229, 78, 66)

        /** iOS primary label color. */
        val LABEL_BLACK = Color.rgb(28, 28, 30)

        /** iOS tertiary label gray used for weekend columns. */
        val WEEKEND_GRAY = Color.rgb(174, 174, 178)
    }
}
