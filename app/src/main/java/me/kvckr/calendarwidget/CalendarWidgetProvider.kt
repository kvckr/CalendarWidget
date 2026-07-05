package me.kvckr.calendarwidget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as JavaTextStyle
import java.util.*

class CalendarWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarGlanceWidget()
}

class CalendarGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                CalendarWidget()
            }
        }
    }

    @Composable
    private fun CalendarWidget() {
        val today = LocalDate.now()
        val yearMonth = YearMonth.from(today)
        val openCalendarIntent = Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            Intent.CATEGORY_APP_CALENDAR
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .padding(12.dp)
                .clickable(actionStartActivity(openCalendarIntent)),
            verticalAlignment = Alignment.Top,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = yearMonth.month.getDisplayName(JavaTextStyle.FULL_STANDALONE, Locale.forLanguageTag("ru-RU")).replaceFirstChar { it.uppercase() },
                style = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlanceTheme.colors.primary,
                ),
                modifier = GlanceModifier.padding(horizontal = 5.dp)
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Days of week
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { day ->
                    Box(
                        modifier = GlanceModifier.defaultWeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = day,
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = GlanceTheme.colors.onSurfaceVariant
                            )
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))


            // Calendar grid
            CalendarGrid(yearMonth, today)
        }
    }

    @Composable
    private fun CalendarGrid(yearMonth: YearMonth, today: LocalDate) {
        val firstDayOfMonth = yearMonth.atDay(1)
        val firstDayOfWeek = (firstDayOfMonth.dayOfWeek.value - 1 % 7)
        val daysInMonth = yearMonth.lengthOfMonth()

        Column(
            modifier = GlanceModifier.fillMaxWidth()
        ) {
            var dayCounter = 1

            // Create rows for weeks
            for (week in 0..5) {
                if (dayCounter > daysInMonth) break

                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (dayOfWeek in 0..6) {
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (week == 0 && dayOfWeek < firstDayOfWeek) {
                                // Empty space before first day
                                Text(text = "")
                            } else if (dayCounter <= daysInMonth) {
                                val isToday = dayCounter == today.dayOfMonth &&
                                        yearMonth.month == today.month

                                DayCell(dayCounter, isToday)
                                dayCounter++
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun DayCell(day: Int, isToday: Boolean) {
        Box(
            modifier = GlanceModifier
                .size(20.dp)
                .background(
                    if (isToday) GlanceTheme.colors.primaryContainer
                    else ColorProvider(android.graphics.Color.TRANSPARENT)
                )
                .cornerRadius(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = day.toString(),
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (isToday) GlanceTheme.colors.onPrimaryContainer
                    else GlanceTheme.colors.onSurface,
                    textAlign = TextAlign.Center
                )
            )
        }
    }
}
