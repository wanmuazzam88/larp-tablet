package com.larp.tablet.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.larp.tablet.MainActivity
import com.larp.tablet.data.LarpRepository
import com.larp.tablet.data.LarpState
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private val HabitIdKey = ActionParameters.Key<String>("habit_id")

class ToggleHabitAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[HabitIdKey] ?: return
        LarpRepository.toggleTodayHabit(context, habitId)
    }
}

class LarpHabitWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = LarpRepository.load(context)
        provideContent {
            LarpHabitWidgetContent(state)
        }
    }
}

@Composable
private fun LarpHabitWidgetContent(state: LarpState) {
    val today = LocalDate.now()
    val weekIdx = LarpRepository.currentWeekIndexInMonth(today)
    val weekDates = LarpRepository.weekDatesForMonth(today.year, today.monthValue, weekIdx)
    val weekPct = LarpRepository.weekCompletionPct(state, weekDates)
    val monthName = today.month.getDisplayName(JavaTextStyle.FULL, Locale.ENGLISH)
    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

    val bg = if (state.useSmokedGlass) Color(0xCC121216) else Color(0xFF0E0E11)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(18.dp)
            .background(bg)
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Larp",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFD6B981)),
                        fontSize = 18.sp,
                        fontStyle = FontStyle.Italic
                    )
                )
                Text(
                    text = monthName,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFF5F1EA)),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
            Text(
                text = "$weekPct%",
                style = TextStyle(
                    color = ColorProvider(Color(0xFFD6B981)),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }

        Spacer(GlanceModifier.height(10.dp))

        // Day headers
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DISCIPLINE",
                style = TextStyle(color = ColorProvider(Color(0xFF6F6A62)), fontSize = 11.sp),
                modifier = GlanceModifier.defaultWeight()
            )
            weekDates.forEachIndexed { idx, d ->
                val isToday = d == today
                Box(
                    modifier = GlanceModifier.width(26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dayLetters[idx],
                        style = TextStyle(
                            color = ColorProvider(if (isToday) Color(0xFFD6B981) else Color(0xFF6F6A62)),
                            fontSize = 11.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }
        }

        Spacer(GlanceModifier.height(6.dp))

        // Habit Rows (only Today's tile is clickable directly on home screen)
        state.habits.take(6).forEach { habit ->
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = habit.name,
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(Color(0xFFECE8E1)), fontSize = 12.sp),
                    modifier = GlanceModifier.defaultWeight()
                )
                weekDates.forEach { d ->
                    val isToday = d == today
                    val isFuture = d.isAfter(today)
                    val checked = habit.id in state.completions[d.toString()].orEmpty()
                    val tileColor = when {
                        isToday && checked -> Color(0xFFD6B981)
                        isToday -> Color(0x28D6B981)
                        isFuture -> Color(0x0DFFFFFF)
                        checked -> Color(0x7AC9A96E)
                        else -> Color(0x14FFFFFF)
                    }
                    Box(
                        modifier = GlanceModifier.width(26.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val mod = GlanceModifier
                            .size(20.dp)
                            .cornerRadius(5.dp)
                            .background(tileColor)
                        Box(
                            modifier = if (isToday) {
                                mod.clickable(
                                    actionRunCallback<ToggleHabitAction>(
                                        actionParametersOf(HabitIdKey to habit.id)
                                    )
                                )
                            } else mod
                        ) {}
                    }
                }
            }
        }
    }
}

class LarpHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LarpHabitWidget()
}
