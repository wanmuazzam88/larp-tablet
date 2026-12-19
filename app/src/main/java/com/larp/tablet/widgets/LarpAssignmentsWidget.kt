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
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.larp.tablet.MainActivity
import com.larp.tablet.data.LarpRepository
import com.larp.tablet.data.LarpState
import java.time.LocalDate

private val AssignIdKey = ActionParameters.Key<String>("assign_id")

class CompleteAssignmentAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val id = parameters[AssignIdKey] ?: return
        LarpRepository.setAssignmentDone(context, id, true)
    }
}

class LarpAssignmentsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = LarpRepository.load(context)
        provideContent {
            LarpAssignmentsWidgetContent(state)
        }
    }
}

@Composable
private fun LarpAssignmentsWidgetContent(state: LarpState) {
    val today = LocalDate.now()
    val active = LarpRepository.sortedActiveAssignments(state, today)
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
                text = "ASSIGNMENTS",
                style = TextStyle(color = ColorProvider(Color(0xFF8E8980)), fontSize = 12.sp),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "${active.size} LEFT",
                style = TextStyle(color = ColorProvider(Color(0xFFC9A96E)), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            )
        }

        Spacer(GlanceModifier.height(10.dp))

        if (active.isEmpty()) {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ALL CLEAR",
                    style = TextStyle(color = ColorProvider(Color(0xFF6F6A62)), fontSize = 12.sp)
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(active, itemId = { it.id.hashCode().toLong() }) { item ->
                    val days = item.daysLeft(today)
                    val cardBg = when {
                        days <= 0 -> Color(0x33B95C4A)
                        days == 1L -> Color(0x2BC9A96E)
                        days <= 3L -> Color(0x16C9A96E)
                        else -> Color(0x0AFFFFFF)
                    }
                    val tagColor = when {
                        days <= 0 -> Color(0xFFEFB0A1)
                        days <= 3L -> Color(0xFFE6CC9A)
                        else -> Color(0xFF8E8980)
                    }
                    val timeTag = when {
                        days < 0 -> "OVERDUE"
                        days == 0L -> "TODAY"
                        days == 1L -> "1D"
                        else -> "${days}D"
                    }

                    Box(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 7.dp)) {
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .cornerRadius(10.dp)
                                .background(cardBg)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .size(16.dp)
                                    .cornerRadius(4.dp)
                                    .background(Color(0x24D6B981))
                                    .clickable(
                                        actionRunCallback<CompleteAssignmentAction>(
                                            actionParametersOf(AssignIdKey to item.id)
                                        )
                                    )
                            ) {}

                            Spacer(GlanceModifier.width(10.dp))

                            Column(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .clickable(actionStartActivity<MainActivity>())
                            ) {
                                Text(
                                    text = item.title,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = ColorProvider(Color(0xFFF5F1EA)),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Text(
                                    text = item.course.uppercase(),
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = ColorProvider(Color(0xFF8E8980)),
                                        fontSize = 11.sp
                                    )
                                )
                            }

                            Spacer(GlanceModifier.width(8.dp))

                            Text(
                                text = timeTag,
                                style = TextStyle(
                                    color = ColorProvider(tagColor),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

class LarpAssignmentsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LarpAssignmentsWidget()
}
