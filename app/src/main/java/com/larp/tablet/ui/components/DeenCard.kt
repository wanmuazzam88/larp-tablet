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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.larp.tablet.data.LarpRepository
import com.larp.tablet.data.LarpState
import com.larp.tablet.ui.theme.LarpColors
import com.larp.tablet.ui.theme.luxuryCard
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private val DeenSlideEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val DeenDayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
fun DeenCard(
    state: LarpState,
    today: LocalDate,
    onToggleToday: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val weekCount = remember(today.year, today.monthValue) {
        LarpRepository.weeksCountInMonth(today.year, today.monthValue)
    }
    var selectedWeek by remember(today) {
        mutableIntStateOf(LarpRepository.currentWeekIndexInMonth(today))
    }
    val safeWeek = selectedWeek.coerceIn(0, (weekCount - 1).coerceAtLeast(0))
    val weekDates = remember(today.year, today.monthValue, safeWeek) {
        LarpRepository.weekDatesForMonth(today.year, today.monthValue, safeWeek)
    }
    val weekPct = LarpRepository.deenWeekCompletionPct(state, weekDates)
    val animatedBar by animateFloatAsState(
        targetValue = (weekPct / 100f).coerceIn(0f, 1f),
        animationSpec = tween(360, easing = DeenSlideEase),
        label = "deen_bar"
    )
    val togglePulses = remember { mutableStateMapOf<String, Int>() }

    Column(
        modifier = modifier
            .luxuryCard(state.useSmokedGlass)
            .padding(20.dp)
    ) {
        // Header matching LarpHabitCard
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Deen",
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
                DeenSlidingWeekControl(
                    weekCount = weekCount,
                    selectedWeek = safeWeek,
                    onSelectWeek = { selectedWeek = it }
                )
                Box(
                    modifier = Modifier.width(64.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    OdometerNumber(value = weekPct, suffix = "%", fontSize = 24.sp)
                }
            }
        }

        // Razor gold progress bar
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

        // Weekly column headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "IBADAH",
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
                        text = DeenDayHeaders[idx],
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

        // 4 Deen Rows: Solat, Quran, Zikir, Sunnah
        Column {
            state.deenItems.forEach { item ->
                val todayIso = today.toString()
                val checkedToday = item.id in state.deenCompletions[todayIso].orEmpty()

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
                            icon = item.icon,
                            checkedToday = checkedToday,
                            togglePulse = togglePulses[item.id] ?: 0,
                            size = 18.dp
                        )
                        Text(
                            text = item.name,
                            fontSize = 13.sp,
                            color = LarpColors.Ivory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    weekDates.forEach { date ->
                        val isToday = date == today
                        val isFuture = date.isAfter(today)
                        val checked = item.id in state.deenCompletions[date.toString()].orEmpty()

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            DeenTile(
                                checked = checked,
                                isToday = isToday,
                                isFuture = isFuture,
                                onClick = if (isToday) {
                                    {
                                        togglePulses[item.id] = (togglePulses[item.id] ?: 0) + 1
                                        onToggleToday(item.id)
                                    }
                                } else null
                            )
                        }
                    }
                }
                HorizontalDivider(color = Color(0x0AFFFFFF), thickness = 1.dp)
            }
        }
    }
}

@Composable
private fun DeenSlidingWeekControl(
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
            animationSpec = tween(340, easing = DeenSlideEase),
            label = "deen_week_slide"
        )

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
private fun DeenTile(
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
