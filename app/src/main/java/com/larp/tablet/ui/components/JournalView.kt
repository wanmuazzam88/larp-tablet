package com.larp.tablet.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.larp.tablet.data.JournalDay
import com.larp.tablet.data.LarpState
import com.larp.tablet.ui.theme.LarpColors
import com.larp.tablet.ui.theme.luxuryCard
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val JournalEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val WeekDayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
fun JournalView(
    state: LarpState,
    today: LocalDate,
    onAddTask: (dateIso: String, text: String) -> Unit,
    onToggleTask: (dateIso: String, taskId: String) -> Unit,
    onDeleteTask: (dateIso: String, taskId: String) -> Unit,
    onNoteChange: (dateIso: String, note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDate by remember(today) { mutableStateOf(today) }
    var calendarOpen by remember { mutableStateOf(false) }
    var taskInput by remember { mutableStateOf("") }

    val dateIso = selectedDate.toString()
    val dayData = state.journal[dateIso] ?: JournalDay(dateIso)
    val monday = remember(selectedDate) {
        selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val weekDates = remember(monday) { (0..6).map { monday.plusDays(it.toLong()) } }
    val headerTitle = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Date Navigation & 7-Day Strip Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .luxuryCard(state.useSmokedGlass)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DateArrow("‹") { selectedDate = selectedDate.minusDays(1) }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { calendarOpen = !calendarOpen }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "JOURNAL",
                            fontSize = 11.sp,
                            letterSpacing = 2.sp,
                            color = LarpColors.Gold
                        )
                        Text(
                            text = headerTitle,
                            fontFamily = FontFamily.Serif,
                            fontSize = 22.sp,
                            color = LarpColors.IvoryBright
                        )
                    }
                    DateArrow("›") { selectedDate = selectedDate.plusDays(1) }
                }

                if (selectedDate != today) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x0DFFFFFF))
                            .border(1.dp, LarpColors.GoldLight.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .clickable {
                                selectedDate = today
                                calendarOpen = false
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("TODAY", fontSize = 11.sp, letterSpacing = 1.4.sp, color = LarpColors.GoldLight)
                    }
                }
            }

            // Collapsible Calendar Jump Picker
            AnimatedVisibility(
                visible = calendarOpen,
                enter = expandVertically(tween(280, easing = JournalEase)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(220, easing = JournalEase)) + fadeOut(tween(150))
            ) {
                LuxuryCalendarPicker(
                    selectedDate = selectedDate,
                    onSelectDate = {
                        selectedDate = it
                        calendarOpen = false
                    }
                )
            }

            // 7-Day Week Strip with subtle gold indicators for days that have tasks or notes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                weekDates.forEachIndexed { idx, d ->
                    val iso = d.toString()
                    val entry = state.journal[iso]
                    val hasContent = entry != null && (entry.tasks.isNotEmpty() || entry.note.isNotBlank())
                    val isSelected = d == selectedDate
                    val isToday = d == today

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                when {
                                    isSelected -> LarpColors.Gold.copy(alpha = 0.20f)
                                    isToday -> Color(0x0AFFFFFF)
                                    else -> Color(0x04FFFFFF)
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isSelected -> LarpColors.GoldLight.copy(alpha = 0.50f)
                                    isToday -> LarpColors.GoldLight.copy(alpha = 0.22f)
                                    else -> LarpColors.Hairline
                                },
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedDate = d }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = WeekDayLetters[idx],
                            fontSize = 11.sp,
                            color = if (isSelected) LarpColors.GoldPale else LarpColors.AshDim
                        )
                        Text(
                            text = d.dayOfMonth.toString(),
                            fontSize = 13.sp,
                            fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected || isToday) LarpColors.IvoryBright else LarpColors.Ash
                        )
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (hasContent) LarpColors.GoldLight else Color.Transparent)
                        )
                    }
                }
            }
        }

        // Responsive Two-Column (Tablet Landscape) or Stacked (Portrait): Day Tasks + Daily Notes
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth >= 760.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    JournalTasksCard(
                        smoked = state.useSmokedGlass,
                        dayData = dayData,
                        taskInput = taskInput,
                        onTaskInputChange = { taskInput = it },
                        onAdd = {
                            if (taskInput.isNotBlank()) {
                                onAddTask(dateIso, taskInput)
                                taskInput = ""
                            }
                        },
                        onToggle = { onToggleTask(dateIso, it) },
                        onDelete = { onDeleteTask(dateIso, it) },
                        modifier = Modifier.weight(1.1f)
                    )

                    JournalNoteCard(
                        smoked = state.useSmokedGlass,
                        note = dayData.note,
                        onNoteChange = { onNoteChange(dateIso, it) },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    JournalTasksCard(
                        smoked = state.useSmokedGlass,
                        dayData = dayData,
                        taskInput = taskInput,
                        onTaskInputChange = { taskInput = it },
                        onAdd = {
                            if (taskInput.isNotBlank()) {
                                onAddTask(dateIso, taskInput)
                                taskInput = ""
                            }
                        },
                        onToggle = { onToggleTask(dateIso, it) },
                        onDelete = { onDeleteTask(dateIso, it) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    JournalNoteCard(
                        smoked = state.useSmokedGlass,
                        note = dayData.note,
                        onNoteChange = { onNoteChange(dateIso, it) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalTasksCard(
    smoked: Boolean,
    dayData: JournalDay,
    taskInput: String,
    onTaskInputChange: (String) -> Unit,
    onAdd: () -> Unit,
    onToggle: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val doneCount = dayData.tasks.count { it.done }

    Column(
        modifier = modifier
            .luxuryCard(smoked)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DAY TASKS",
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                color = LarpColors.Ash
            )
            Text(
                text = "$doneCount / ${dayData.tasks.size}",
                fontSize = 12.sp,
                color = LarpColors.Gold
            )
        }

        HorizontalDivider(color = LarpColors.Hairline)

        // Add task row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BasicTextField(
                value = taskInput,
                onValueChange = onTaskInputChange,
                singleLine = true,
                textStyle = TextStyle(color = LarpColors.IvoryBright, fontSize = 13.sp),
                cursorBrush = SolidColor(LarpColors.Gold),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0x08FFFFFF))
                            .border(1.dp, LarpColors.HairlineStrong, RoundedCornerShape(9.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (taskInput.isEmpty()) {
                            Text("Add a task or plan for this day...", fontSize = 13.sp, color = LarpColors.AshDim)
                        }
                        inner()
                    }
                }
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(LarpColors.Gold)
                    .clickable(onClick = onAdd)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text("Add", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0B0B0D))
            }
        }

        if (dayData.tasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("NO TASKS LOGGED", fontSize = 12.sp, letterSpacing = 1.6.sp, color = LarpColors.AshDim)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dayData.tasks.forEach { task ->
                    val shape = RoundedCornerShape(10.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (task.done) Color(0x04FFFFFF) else Color(0x08FFFFFF))
                            .border(
                                1.dp,
                                if (task.done) LarpColors.Hairline else LarpColors.GoldBorder,
                                shape
                            )
                            .clickable { onToggle(task.id) }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (task.done) {
                                        Brush.linearGradient(listOf(Color(0xFFD8BC86), Color(0xFFB89455)))
                                    } else {
                                        SolidColor(Color.Transparent)
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (task.done) LarpColors.GoldPale else LarpColors.GoldLight.copy(alpha = 0.45f),
                                    RoundedCornerShape(5.dp)
                                )
                        )

                        Text(
                            text = task.text,
                            fontSize = 13.sp,
                            color = if (task.done) LarpColors.AshDim else LarpColors.Ivory,
                            textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = "×",
                            fontSize = 16.sp,
                            color = LarpColors.AshDim,
                            modifier = Modifier
                                .clickable { onDelete(task.id) }
                                .padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalNoteCard(
    smoked: Boolean,
    note: String,
    onNoteChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .luxuryCard(smoked)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "DAILY NOTES",
            fontSize = 12.sp,
            letterSpacing = 2.sp,
            color = LarpColors.Ash
        )

        HorizontalDivider(color = LarpColors.Hairline)

        BasicTextField(
            value = note,
            onValueChange = onNoteChange,
            textStyle = TextStyle(
                color = LarpColors.Ivory,
                fontSize = 14.sp,
                lineHeight = 22.sp
            ),
            cursorBrush = SolidColor(LarpColors.Gold),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 210.dp),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 210.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x06FFFFFF))
                        .border(1.dp, LarpColors.Hairline, RoundedCornerShape(10.dp))
                        .padding(14.dp)
                ) {
                    if (note.isEmpty()) {
                        Text(
                            text = "Write notes, reminders, or reflections for this day...",
                            fontSize = 13.sp,
                            color = LarpColors.AshDim
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@Composable
private fun DateArrow(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x08FFFFFF))
            .border(1.dp, LarpColors.Hairline, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = symbol, fontSize = 16.sp, color = LarpColors.Ivory)
    }
}
