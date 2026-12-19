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
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.larp.tablet.MainActivity
import com.larp.tablet.data.LarpRepository
import com.larp.tablet.data.LarpState
import java.time.LocalDate

class LarpConsistencyWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        LarpRepository.load(context)
        provideContent {
            val prefs = currentState<Preferences>()
            val rev = prefs[WidgetSync.REV_KEY] ?: 0
            val live by LarpRepository.stateFlow.collectAsState()
            val state = remember(rev, live) { live ?: LarpRepository.load(context) }
            LarpConsistencyWidgetContent(state)
        }
    }
}

@Composable
private fun LarpConsistencyWidgetContent(state: LarpState) {
    val today = LocalDate.now()
    val weekIdx = LarpRepository.currentWeekIndexInMonth(today)
    val weekDates = LarpRepository.weekDatesForMonth(today.year, today.monthValue, weekIdx)
    val dailyPcts = LarpRepository.dailyCompletionPcts(state, weekDates)
    val weekPct = LarpRepository.weekCompletionPct(state, weekDates)
    val topHabits = LarpRepository.topHabitsForMonth(state, today)
    val chartBmp = WidgetChartRenderer.renderConsistencyArea(dailyPcts)
    val bg = if (state.useSmokedGlass) Color(0xCC121216) else Color(0xFF0E0E11)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(18.dp)
            .background(bg)
            .clickable(actionStartActivity<MainActivity>())
            .padding(16.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CONSISTENCY",
                style = TextStyle(color = ColorProvider(Color(0xFF8E8980)), fontSize = 12.sp),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "$weekPct%",
                style = TextStyle(color = ColorProvider(Color(0xFFECE8E1)), fontSize = 16.sp, fontWeight = FontWeight.Medium)
            )
        }

        Spacer(GlanceModifier.height(8.dp))

        Image(
            provider = ImageProvider(chartBmp),
            contentDescription = "Consistency trend",
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxWidth().height(58.dp)
        )

        Spacer(GlanceModifier.height(8.dp))

        topHabits.forEach { (habit, pct) ->
            Row(
                modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = habit.name,
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(Color(0xFFD6D0C6)), fontSize = 12.sp),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = "$pct%",
                    style = TextStyle(color = ColorProvider(Color(0xFFD6B981)), fontSize = 12.sp)
                )
            }
        }
    }
}

class LarpConsistencyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LarpConsistencyWidget()
}
