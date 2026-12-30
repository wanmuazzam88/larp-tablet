package com.larp.tablet.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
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
import androidx.glance.currentState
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
import androidx.glance.state.PreferencesGlanceStateDefinition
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

private val DeenItemIdKey = ActionParameters.Key<String>("deen_item_id")

class ToggleDeenItemAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val itemId = parameters[DeenItemIdKey] ?: return
        LarpRepository.toggleTodayDeenItem(context, itemId, triggerWidgetRefresh = false)
        LarpRepository.refreshAllWidgetsSuspend(context)
    }
}

class LarpDeenWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        LarpRepository.load(context)
        provideContent {
            val prefs = currentState<Preferences>()
            val rev = prefs[WidgetSync.REV_KEY] ?: 0
            val live by LarpRepository.stateFlow.collectAsState()
            val state = remember(rev, live) { live ?: LarpRepository.load(context) }
            LarpDeenWidgetContent(state)
        }
    }
}

@Composable
private fun LarpDeenWidgetContent(state: LarpState) {
    val today = LocalDate.now()
    val weekIdx = LarpRepository.currentWeekIndexInMonth(today)
    val weekDates = LarpRepository.weekDatesForMonth(today.year, today.monthValue, weekIdx)
    val weekPct = LarpRepository.deenWeekCompletionPct(state, weekDates)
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
        // Header matching LarpHabitWidget
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Deen",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFD6B981)),
                        fontSize = 18.sp,
                        fontStyle = FontStyle.Italic
                    )
                )
                Text(
                    text = "$monthName · W${weekIdx + 1}",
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
                text = "IBADAH",
                style = TextStyle(color = ColorProvider(Color(0xFF6F6A62)), fontSize = 11.sp),
                modifier = GlanceModifier.defaultWeight()
            )
            weekDates.forEachIndexed { idx, d ->
                val isToday = d == today
                Column(
                    modifier = GlanceModifier.width(34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = dayLetters[idx],
                        style = TextStyle(
                            color = ColorProvider(if (isToday) Color(0xFFD6B981) else Color(0xFF6F6A62)),
                            fontSize = 11.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                    Text(
                        text = d.dayOfMonth.toString(),
                        style = TextStyle(
                            color = ColorProvider(if (isToday) Color(0xFFF5F1EA) else Color(0xFF5C5852)),
                            fontSize = 10.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }
        }

        Spacer(GlanceModifier.height(4.dp))

        // 4 Deen rows: Solat, Quran, Zikir, Sunnah
        state.deenItems.forEach { item ->
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.name,
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(Color(0xFFECE8E1)), fontSize = 12.sp),
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity<MainActivity>())
                )
                weekDates.forEach { d ->
                    val isToday = d == today
                    val isFuture = d.isAfter(today)
                    val checked = item.id in state.deenCompletions[d.toString()].orEmpty()
                    val tileColor = when {
                        isToday && checked -> Color(0xFFD6B981)
                        isToday -> Color(0x33D6B981)
                        isFuture -> Color(0x0DFFFFFF)
                        checked -> Color(0x7AC9A96E)
                        else -> Color(0x14FFFFFF)
                    }
                    val cellMod = GlanceModifier.size(34.dp)
                    Box(
                        modifier = if (isToday) {
                            cellMod.clickable(
                                actionRunCallback<ToggleDeenItemAction>(
                                    actionParametersOf(DeenItemIdKey to item.id)
                                )
                            )
                        } else cellMod,
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(22.dp)
                                .cornerRadius(6.dp)
                                .background(tileColor)
                        ) {}
                    }
                }
            }
        }
    }
}

class LarpDeenWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LarpDeenWidget()
}
