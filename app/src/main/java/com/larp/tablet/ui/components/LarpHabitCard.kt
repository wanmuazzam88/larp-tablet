package com.larp.tablet.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.larp.tablet.data.Habit
import com.larp.tablet.data.HabitIcon
import com.larp.tablet.data.LarpRepository
import com.larp.tablet.data.LarpState
import com.larp.tablet.ui.theme.LarpColors
import com.larp.tablet.ui.theme.luxuryCard
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private val SlideEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val DayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
fun LarpHabitCard(
    state: LarpState,
    today: LocalDate,
    selectedWeek: Int,
    onSelectWeek: (Int) -> Unit,
    onToggleToday: (String) -> Unit,
    onOpenFullMonth: () -> Unit,
    onAddHabit: (String, HabitIcon) -> Unit,
    onUpdateHabit: (String, String, HabitIcon) -> Unit,
    onDeleteHabit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val weekCount = remember(today.year, today.monthValue) {
        LarpRepository.weeksCountInMonth(today.year, today.monthValue)
    }
    val safeWeek = selectedWeek.coerceIn(0, (weekCount - 1).coerceAtLeast(0))
    val weekDates = remember(today.year, today.monthValue, safeWeek) {
        LarpRepository.weekDatesForMonth(today.year, today.monthValue, safeWeek)
    }
    val weekPct = LarpRepository.weekCompletionPct(state, weekDates)
    val animatedBar by animateFloatAsState(
        targetValue = (weekPct / 100f).coerceIn(0f, 1f),
        animationSpec = tween(360, easing = SlideEase),
        label = "larp_bar"
    )

    val togglePulses = remember { mutableStateMapOf<String, Int>() }
    var showEditDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .luxuryCard(state.useSmokedGlass)
            .padding(20.dp)
    ) {
        // Header: Larp (elegant italic serif) + Month | Sliding W1-W4 + Odometer %
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Larp",
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 24.sp,
                        letterSpacing = 1.6.sp,
                        color = LarpColors.GoldLight
                    )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = today.month.getDisplayName(JavaTextStyle.FULL, Locale.ENGLISH),
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontSize = 24.sp,
                        color = LarpColors.IvoryBright
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SlidingWeekControl(
                    weekCount = weekCount,
                    selectedWeek = safeWeek,
                    onSelectWeek = onSelectWeek
                )
                Box(
                    modifier = Modifier.width(64.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    OdometerNumber(value = weekPct, suffix = "%", fontSize = 24.sp)
                }
            }
        }

        // Razor progress rule
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Color(0x0FFFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedBar)
                    .fillMaxHeight()
                    .background(LarpColors.Gold)
            )
        }

        Spacer(Modifier.height(12.dp))

        // Fixed-column Weekly Grid (Discipline + 7 Days)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DISCIPLINE",
                fontSize = 11.sp,
                letterSpacing = 1.8.sp,
                color = LarpColors.AshDim,
                modifier = Modifier.weight(2.6f)
            )
            weekDates.forEachIndexed { idx, date ->
                val isToday = date == today
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = DayHeaders[idx],
                        fontSize = 12.sp,
                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isToday) LarpColors.GoldLight else LarpColors.AshDim
                    )
                    Text(
                        text = date.dayOfMonth.toString(),
                        fontSize = 12.sp,
                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isToday) LarpColors.IvoryBright else Color(0xFF5C5852)
                    )
                }
            }
        }

        HorizontalDivider(color = LarpColors.Hairline, thickness = 1.dp)

        // Habit Rows
        Column {
            state.habits.forEach { habit ->
                val todayIso = today.toString()
                val checkedToday = habit.id in state.completions[todayIso].orEmpty()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(2.6f)
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HabitVectorIcon(
                            icon = habit.icon,
                            checkedToday = checkedToday,
                            togglePulse = togglePulses[habit.id] ?: 0,
                            size = 18.dp
                        )
                        Text(
                            text = habit.name,
                            fontSize = 13.sp,
                            color = LarpColors.Ivory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    weekDates.forEach { date ->
                        val isToday = date == today
                        val isFuture = date.isAfter(today)
                        val checked = habit.id in state.completions[date.toString()].orEmpty()

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            HabitTile(
                                checked = checked,
                                isToday = isToday,
                                isFuture = isFuture,
                                onClick = if (isToday) {
                                    {
                                        togglePulses[habit.id] = (togglePulses[habit.id] ?: 0) + 1
                                        onToggleToday(habit.id)
                                    }
                                } else null
                            )
                        }
                    }
                }
                HorizontalDivider(color = Color(0x0AFFFFFF), thickness = 1.dp)
            }
        }

        // Subtle Footer: Edit Habits + Full Month
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EDIT HABITS",
                fontSize = 12.sp,
                letterSpacing = 1.6.sp,
                color = LarpColors.Ash,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { showEditDialog = true }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
            Text(
                text = "FULL MONTH",
                fontSize = 12.sp,
                letterSpacing = 1.6.sp,
                color = LarpColors.Gold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onOpenFullMonth)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }

    if (showEditDialog) {
        EditHabitsDialog(
            habits = state.habits,
            onDismiss = { showEditDialog = false },
            onAdd = onAddHabit,
            onUpdate = onUpdateHabit,
            onDelete = onDeleteHabit
        )
    }
}

@Composable
private fun SlidingWeekControl(
    weekCount: Int,
    selectedWeek: Int,
    onSelectWeek: (Int) -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    val count = weekCount.coerceAtLeast(4)
    val totalWidth = (count * 36).dp
    BoxWithConstraints(
        modifier = Modifier
            .width(totalWidth)
            .height(32.dp)
            .clip(shape)
            .background(Color(0x66000000))
            .border(1.dp, Color(0x14FFFFFF), shape)
            .padding(2.dp)
    ) {
        val segmentW = maxWidth / count
        val offsetX by animateDpAsState(
            targetValue = segmentW * selectedWeek,
            animationSpec = tween(340, easing = SlideEase),
            label = "week_slide"
        )

        // Sliding thumb
        Box(
            modifier = Modifier
                .offset(x = offsetX)
                .width(segmentW)
                .fillMaxHeight()
                .clip(RoundedCornerShape(7.dp))
                .background(LarpColors.Gold.copy(alpha = 0.20f))
                .border(1.dp, LarpColors.GoldLight.copy(alpha = 0.32f), RoundedCornerShape(7.dp))
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            for (idx in 0 until count) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelectWeek(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "W${idx + 1}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (idx == selectedWeek) LarpColors.GoldPale else LarpColors.AshDim
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitTile(
    checked: Boolean,
    isToday: Boolean,
    isFuture: Boolean,
    onClick: (() -> Unit)?
) {
    val shape = RoundedCornerShape(6.dp)
    val bgBrush = when {
        isToday && checked -> Brush.linearGradient(listOf(Color(0xFFD8BC86), Color(0xFFB89455)))
        isToday -> SolidColor(LarpColors.Gold.copy(alpha = 0.06f))
        isFuture -> SolidColor(Color(0x05FFFFFF))
        checked -> SolidColor(LarpColors.Gold.copy(alpha = 0.48f))
        else -> SolidColor(Color(0x06FFFFFF))
    }
    val borderColor = when {
        isToday && checked -> LarpColors.GoldPale
        isToday -> LarpColors.GoldLight.copy(alpha = 0.45f)
        isFuture -> Color(0x0DFFFFFF)
        checked -> LarpColors.Gold.copy(alpha = 0.55f)
        else -> Color(0x12FFFFFF)
    }

    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    )
}

@Composable
private fun EditHabitsDialog(
    habits: List<Habit>,
    onDismiss: () -> Unit,
    onAdd: (String, HabitIcon) -> Unit,
    onUpdate: (String, String, HabitIcon) -> Unit,
    onDelete: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var newIcon by remember { mutableStateOf(HabitIcon.SLEEP) }
    var editingId by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .luxuryCard(smoked = false)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "HABITS",
                    fontSize = 12.sp,
                    letterSpacing = 2.sp,
                    color = LarpColors.GoldLight
                )
                Text(
                    text = "DONE",
                    fontSize = 12.sp,
                    letterSpacing = 1.6.sp,
                    color = LarpColors.Ash,
                    modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp)
                )
            }

            // Existing habits list
            LazyColumn(
                modifier = Modifier.height(210.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(habits, key = { it.id }) { habit ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x08FFFFFF))
                            .border(1.dp, LarpColors.Hairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            HabitVectorIcon(icon = habit.icon, checkedToday = true, togglePulse = 0, size = 16.dp)
                            Text(text = habit.name, fontSize = 13.sp, color = LarpColors.Ivory)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Edit",
                                fontSize = 12.sp,
                                color = LarpColors.GoldLight,
                                modifier = Modifier.clickable {
                                    editingId = habit.id
                                    newName = habit.name
                                    newIcon = habit.icon
                                }
                            )
                            Text(
                                text = "Remove",
                                fontSize = 12.sp,
                                color = LarpColors.CrimsonBronze,
                                modifier = Modifier.clickable { onDelete(habit.id) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = LarpColors.Hairline)

            // Add / Edit form
            BasicTextField(
                value = newName,
                onValueChange = { newName = it },
                singleLine = true,
                textStyle = TextStyle(color = LarpColors.IvoryBright, fontSize = 13.sp),
                cursorBrush = SolidColor(LarpColors.Gold),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x0AFFFFFF))
                            .border(1.dp, LarpColors.HairlineStrong, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (newName.isEmpty()) {
                            Text("Habit name (e.g. 23:00 Sleep, Coding)", fontSize = 13.sp, color = LarpColors.AshDim)
                        }
                        inner()
                    }
                }
            )

            // Icon selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HabitIcon.entries.forEach { ic ->
                    val selected = ic == newIcon
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) LarpColors.Gold.copy(alpha = 0.22f) else Color(0x06FFFFFF))
                            .border(
                                1.dp,
                                if (selected) LarpColors.GoldLight else LarpColors.Hairline,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { newIcon = ic },
                        contentAlignment = Alignment.Center
                    ) {
                        HabitVectorIcon(icon = ic, checkedToday = selected, togglePulse = 0, size = 15.dp)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (editingId != null) {
                    Text(
                        text = "Cancel Edit",
                        fontSize = 12.sp,
                        color = LarpColors.Ash,
                        modifier = Modifier
                            .clickable {
                                editingId = null
                                newName = ""
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(LarpColors.Gold)
                        .clickable {
                            if (newName.isNotBlank()) {
                                val target = editingId
                                if (target != null) {
                                    onUpdate(target, newName, newIcon)
                                    editingId = null
                                } else {
                                    onAdd(newName, newIcon)
                                }
                                newName = ""
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (editingId != null) "Save" else "Add Habit",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0B0B0D)
                    )
                }
            }
        }
    }
}
