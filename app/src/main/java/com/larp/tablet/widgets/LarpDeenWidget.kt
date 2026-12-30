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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.larp.tablet.MainActivity
import com.larp.tablet.data.LarpRepository
import com.larp.tablet.data.LarpState
import java.time.LocalDate

private val DeenTypeKey = ActionParameters.Key<String>("deen_type")
private val DeenValueKey = ActionParameters.Key<String>("deen_value")

class DeenWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val type = parameters[DeenTypeKey] ?: return
        val value = parameters[DeenValueKey] ?: return
        when (type) {
            "prayer" -> LarpRepository.toggleDeenPrayer(context, value, triggerWidgetRefresh = false)
            "quran" -> LarpRepository.adjustQuranPages(context, value.toIntOrNull() ?: 0, triggerWidgetRefresh = false)
            "adhkar" -> LarpRepository.toggleDeenAdhkar(context, value, triggerWidgetRefresh = false)
            "sunnah" -> LarpRepository.toggleDeenSunnah(context, value, triggerWidgetRefresh = false)
        }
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
    val deen = LarpRepository.todayDeen(state, today)
    val prayers = listOf("Subuh", "Zohor", "Asar", "Maghrib", "Isyak")
    val adhkar = listOf("Morning", "Evening")
    val sunnah = listOf("Dhuha", "Tahajjud", "Rawatib")
    val solatDone = prayers.count { it in deen.prayers }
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DEEN",
                style = TextStyle(color = ColorProvider(Color(0xFF8E8980)), fontSize = 12.sp),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "$solatDone / 5 SOLAT",
                style = TextStyle(
                    color = ColorProvider(Color(0xFFD6B981)),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }

        Spacer(GlanceModifier.height(10.dp))

        // 5 Daily Prayers row
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            prayers.forEachIndexed { idx, p ->
                val done = p in deen.prayers
                if (idx > 0) Spacer(GlanceModifier.width(5.dp))
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .height(34.dp)
                        .cornerRadius(8.dp)
                        .background(if (done) Color(0xFFD6B981) else Color(0x14FFFFFF))
                        .clickable(
                            actionRunCallback<DeenWidgetAction>(
                                actionParametersOf(DeenTypeKey to "prayer", DeenValueKey to p)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = p,
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(if (done) Color(0xFF0B0B0D) else Color(0xFFECE8E1)),
                            fontSize = 11.sp,
                            fontWeight = if (done) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }
        }

        Spacer(GlanceModifier.height(10.dp))

        // Quran counter row
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(9.dp)
                .background(Color(0x0CFFFFFF))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "QURAN  ·  ${deen.quranPages} / ${state.quranDailyGoal} pages",
                style = TextStyle(color = ColorProvider(Color(0xFFE3CBA0)), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity<MainActivity>())
            )
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .cornerRadius(7.dp)
                    .background(Color(0x1AFFFFFF))
                    .clickable(
                        actionRunCallback<DeenWidgetAction>(
                            actionParametersOf(DeenTypeKey to "quran", DeenValueKey to "-1")
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("−", style = TextStyle(color = ColorProvider(Color(0xFFECE8E1)), fontSize = 14.sp))
            }
            Spacer(GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .cornerRadius(7.dp)
                    .background(Color(0x28D6B981))
                    .clickable(
                        actionRunCallback<DeenWidgetAction>(
                            actionParametersOf(DeenTypeKey to "quran", DeenValueKey to "1")
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("+", style = TextStyle(color = ColorProvider(Color(0xFFD6B981)), fontSize = 14.sp))
            }
        }

        Spacer(GlanceModifier.height(8.dp))

        // Zikir row
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "ZIKIR",
                style = TextStyle(color = ColorProvider(Color(0xFF6F6A62)), fontSize = 10.sp),
                modifier = GlanceModifier.width(48.dp)
            )
            adhkar.forEachIndexed { idx, slot ->
                val done = slot in deen.adhkar
                if (idx > 0) Spacer(GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .height(28.dp)
                        .cornerRadius(7.dp)
                        .background(if (done) Color(0x38C9A96E) else Color(0x0EFFFFFF))
                        .clickable(
                            actionRunCallback<DeenWidgetAction>(
                                actionParametersOf(DeenTypeKey to "adhkar", DeenValueKey to slot)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = slot,
                        style = TextStyle(
                            color = ColorProvider(if (done) Color(0xFFE3CBA0) else Color(0xFF8E8980)),
                            fontSize = 11.sp,
                            fontWeight = if (done) FontWeight.Medium else FontWeight.Normal
                        )
                    )
                }
            }
        }

        Spacer(GlanceModifier.height(6.dp))

        // Sunnah row
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "SUNNAH",
                style = TextStyle(color = ColorProvider(Color(0xFF6F6A62)), fontSize = 10.sp),
                modifier = GlanceModifier.width(48.dp)
            )
            sunnah.forEachIndexed { idx, name ->
                val done = name in deen.sunnah
                if (idx > 0) Spacer(GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .height(28.dp)
                        .cornerRadius(7.dp)
                        .background(if (done) Color(0x38C9A96E) else Color(0x0EFFFFFF))
                        .clickable(
                            actionRunCallback<DeenWidgetAction>(
                                actionParametersOf(DeenTypeKey to "sunnah", DeenValueKey to name)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name,
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(if (done) Color(0xFFE3CBA0) else Color(0xFF8E8980)),
                            fontSize = 11.sp,
                            fontWeight = if (done) FontWeight.Medium else FontWeight.Normal
                        )
                    )
                }
            }
        }
    }
}

class LarpDeenWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LarpDeenWidget()
}
