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
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.larp.tablet.MainActivity
import com.larp.tablet.data.LarpRepository
import com.larp.tablet.data.LarpState
import java.time.LocalDate

private val FieldKey = ActionParameters.Key<String>("field")
private val DeltaKey = ActionParameters.Key<Int>("delta")

class AdjustMentalAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val field = parameters[FieldKey] ?: return
        val delta = parameters[DeltaKey] ?: return
        val state = LarpRepository.load(context)
        val todayEntry = LarpRepository.last7Mental(state).last()
        if (field == "mood") {
            LarpRepository.setTodayMental(context, mood = todayEntry.mood + delta, triggerWidgetRefresh = false)
        } else {
            LarpRepository.setTodayMental(context, drive = todayEntry.drive + delta, triggerWidgetRefresh = false)
        }
        LarpRepository.refreshAllWidgetsSuspend(context)
    }
}

class LarpMentalWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        LarpRepository.load(context)
        provideContent {
            val prefs = currentState<Preferences>()
            val rev = prefs[WidgetSync.REV_KEY] ?: 0
            val live by LarpRepository.stateFlow.collectAsState()
            val state = remember(rev, live) { live ?: LarpRepository.load(context) }
            LarpMentalWidgetContent(state)
        }
    }
}

@Composable
private fun LarpMentalWidgetContent(state: LarpState) {
    val today = LocalDate.now()
    val entries = LarpRepository.last7Mental(state, today)
    val current = entries.last()
    val score = (((current.mood + current.drive) / 20f) * 100f).toInt()
    val chartBmp = WidgetChartRenderer.renderMentalLines(entries)
    val bg = if (state.useSmokedGlass) Color(0xCC121216) else Color(0xFF0E0E11)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(18.dp)
            .background(bg)
            .padding(16.dp)
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MENTAL STATE",
                style = TextStyle(color = ColorProvider(Color(0xFF8E8980)), fontSize = 12.sp),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "$score / 100",
                style = TextStyle(color = ColorProvider(Color(0xFFD6B981)), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            )
        }

        Spacer(GlanceModifier.height(8.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepperRow(label = "MOOD", value = current.mood, accent = Color(0xFFC9A96E), field = "mood", modifier = GlanceModifier.defaultWeight())
            Spacer(GlanceModifier.width(12.dp))
            StepperRow(label = "DRIVE", value = current.drive, accent = Color(0xFFA3AAB5), field = "drive", modifier = GlanceModifier.defaultWeight())
        }

        Spacer(GlanceModifier.height(8.dp))

        Image(
            provider = ImageProvider(chartBmp),
            contentDescription = "Mental state trend",
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(54.dp)
                .clickable(actionStartActivity<MainActivity>())
        )
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    accent: Color,
    field: String,
    modifier: GlanceModifier = GlanceModifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label $value",
            style = TextStyle(color = ColorProvider(accent), fontSize = 11.sp, fontWeight = FontWeight.Medium),
            modifier = GlanceModifier.defaultWeight()
        )
        Box(
            modifier = GlanceModifier
                .size(30.dp)
                .cornerRadius(8.dp)
                .background(Color(0x1AFFFFFF))
                .clickable(actionRunCallback<AdjustMentalAction>(actionParametersOf(FieldKey to field, DeltaKey to -1))),
            contentAlignment = Alignment.Center
        ) {
            Text("−", style = TextStyle(color = ColorProvider(Color(0xFFECE8E1)), fontSize = 14.sp))
        }
        Spacer(GlanceModifier.width(6.dp))
        Box(
            modifier = GlanceModifier
                .size(30.dp)
                .cornerRadius(8.dp)
                .background(Color(0x1AFFFFFF))
                .clickable(actionRunCallback<AdjustMentalAction>(actionParametersOf(FieldKey to field, DeltaKey to 1))),
            contentAlignment = Alignment.Center
        ) {
            Text("+", style = TextStyle(color = ColorProvider(accent), fontSize = 14.sp))
        }
    }
}

class LarpMentalWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LarpMentalWidget()
}
