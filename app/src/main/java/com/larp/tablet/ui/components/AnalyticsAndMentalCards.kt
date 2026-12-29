package com.larp.tablet.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.larp.tablet.data.LarpRepository
import com.larp.tablet.data.LarpState
import com.larp.tablet.ui.theme.LarpColors
import com.larp.tablet.ui.theme.luxuryCard
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val ShortDays = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
fun ConsistencyCard(
    state: LarpState,
    selectedWeek: Int,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val weekDates = remember(today.year, today.monthValue, selectedWeek) {
        LarpRepository.weekDatesForMonth(today.year, today.monthValue, selectedWeek)
    }
    val dailyPcts = LarpRepository.dailyCompletionPcts(state, weekDates)
    val weekPct = LarpRepository.weekCompletionPct(state, weekDates)
    val topHabits = LarpRepository.topHabitsForMonth(state, today)

    Column(
        modifier = modifier
            .luxuryCard(state.useSmokedGlass)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "CONSISTENCY",
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                color = LarpColors.Ash
            )
            OdometerNumber(value = weekPct, suffix = "%", fontSize = 18.sp, color = LarpColors.Ivory)
        }

        HorizontalDivider(color = LarpColors.Hairline)
        Spacer(Modifier.height(10.dp))

        // Compact Gold Area Chart
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
        ) {
            val padL = 8.dp.toPx()
            val padR = 8.dp.toPx()
            val padT = 6.dp.toPx()
            val padB = 6.dp.toPx()
            val plotW = (size.width - padL - padR).coerceAtLeast(1f)
            val plotH = (size.height - padT - padB).coerceAtLeast(1f)

            // Hairline reference rules
            listOf(0f, 0.5f, 1f).forEach { r ->
                val y = padT + plotH * (1f - r)
                drawLine(Color(0x0FFFFFFF), Offset(padL, y), Offset(size.width - padR, y), 1.dp.toPx())
            }

            val pts = dailyPcts.mapIndexed { i, v ->
                val x = padL + (i / (dailyPcts.size - 1).coerceAtLeast(1).toFloat()) * plotW
                val y = padT + plotH * (1f - (v / 100f).coerceIn(0f, 1f))
                Offset(x, y)
            }

            if (pts.size >= 2) {
                val linePath = Path().apply {
                    pts.forEachIndexed { idx, p -> if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                }
                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(pts.last().x, padT + plotH)
                    lineTo(pts.first().x, padT + plotH)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        listOf(LarpColors.Gold.copy(alpha = 0.28f), Color.Transparent),
                        startY = padT,
                        endY = padT + plotH
                    )
                )
                drawPath(
                    path = linePath,
                    color = LarpColors.Gold,
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                pts.forEach { p ->
                    drawCircle(LarpColors.ObsidianBottom, radius = 3.dp.toPx(), center = p)
                    drawCircle(LarpColors.GoldLight, radius = 3.dp.toPx(), center = p, style = Stroke(width = 1.5.dp.toPx()))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ShortDays.forEach { d ->
                Text(text = d, fontSize = 11.sp, color = LarpColors.AshDim)
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = LarpColors.Hairline)
        Spacer(Modifier.height(10.dp))

        // Top 3 most consistent habits
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            topHabits.forEach { (habit, pct) ->
                val barColor = when {
                    pct >= 70 -> LarpColors.Gold
                    pct >= 50 -> Color(0xFF9E988E)
                    else -> Color(0xFF8A6B62)
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            HabitVectorIcon(icon = habit.icon, checkedToday = false, togglePulse = 0, size = 14.dp)
                            Text(
                                text = habit.name,
                                fontSize = 12.sp,
                                color = Color(0xFFD6D0C6),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(text = "$pct%", fontSize = 12.sp, color = Color(0xFFA8A298))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(Color(0x0FFFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                                .height(2.dp)
                                .background(barColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MentalStateCard(
    state: LarpState,
    onMoodChange: (Int) -> Unit,
    onDriveChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val entries = LarpRepository.last7Mental(state, today)
    val todayEntry = entries.last()
    val score = (((todayEntry.mood + todayEntry.drive) / 20f) * 100f).toInt()

    Column(
        modifier = modifier
            .luxuryCard(state.useSmokedGlass)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "MENTAL STATE",
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                color = LarpColors.Ash
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OdometerNumber(value = score, fontSize = 20.sp, color = LarpColors.GoldLight)
                Text(text = "/ 100", fontSize = 12.sp, color = LarpColors.AshDim, modifier = Modifier.padding(bottom = 2.dp))
            }
        }

        HorizontalDivider(color = LarpColors.Hairline)
        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Left: Custom Gold & Platinum Hairline Sliders
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("MOOD", fontSize = 11.sp, letterSpacing = 1.6.sp, color = LarpColors.Gold)
                        Text(todayEntry.mood.toString(), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = LarpColors.Ivory)
                    }
                    LuxuryHairlineSlider(
                        value = todayEntry.mood,
                        onValueChange = onMoodChange,
                        accentColor = LarpColors.GoldLight
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("DRIVE", fontSize = 11.sp, letterSpacing = 1.6.sp, color = LarpColors.Platinum)
                        Text(todayEntry.drive.toString(), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = LarpColors.Ivory)
                    }
                    LuxuryHairlineSlider(
                        value = todayEntry.drive,
                        onValueChange = onDriveChange,
                        accentColor = LarpColors.Platinum
                    )
                }
            }

            // Right: Dual-Line 7-Day Trend
            Column(modifier = Modifier.weight(1.25f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                ) {
                    val pad = 8.dp.toPx()
                    val plotW = (size.width - pad * 2).coerceAtLeast(1f)
                    val plotH = (size.height - pad * 2).coerceAtLeast(1f)

                    listOf(0f, 0.5f, 1f).forEach { r ->
                        val y = pad + plotH * (1f - r)
                        drawLine(Color(0x0FFFFFFF), Offset(pad, y), Offset(size.width - pad, y), 1.dp.toPx())
                    }

                    val moodPts = entries.mapIndexed { i, e ->
                        Offset(
                            pad + (i / 6f) * plotW,
                            pad + plotH * (1f - ((e.mood - 1) / 9f).coerceIn(0f, 1f))
                        )
                    }
                    val drivePts = entries.mapIndexed { i, e ->
                        Offset(
                            pad + (i / 6f) * plotW,
                            pad + plotH * (1f - ((e.drive - 1) / 9f).coerceIn(0f, 1f))
                        )
                    }

                    val drivePath = Path().apply {
                        drivePts.forEachIndexed { idx, p -> if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                    }
                    val moodPath = Path().apply {
                        moodPts.forEachIndexed { idx, p -> if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                    }

                    drawPath(
                        path = drivePath,
                        color = LarpColors.Platinum,
                        style = Stroke(
                            width = 1.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                        )
                    )
                    drawPath(
                        path = moodPath,
                        color = LarpColors.Gold,
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    moodPts.forEach { drawCircle(LarpColors.GoldLight, radius = 2.6.dp.toPx(), center = it) }
                    drivePts.forEach { drawCircle(LarpColors.Platinum, radius = 2.2.dp.toPx(), center = it) }
                }
            }
        }
    }
}

@Composable
fun FullMonthView(
    state: LarpState,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val ym = remember(today) { YearMonth.of(today.year, today.monthValue) }
    val daysCount = ym.lengthOfMonth()
    val monthTitle = "${today.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${today.year}"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .luxuryCard(state.useSmokedGlass)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = monthTitle,
                fontFamily = FontFamily.Serif,
                fontSize = 24.sp,
                color = LarpColors.IvoryBright
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x0DFFFFFF))
                    .border(1.dp, LarpColors.HairlineStrong, RoundedCornerShape(8.dp))
                    .clickable(onClick = onBackHome)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text("HOME", fontSize = 12.sp, letterSpacing = 1.6.sp, color = LarpColors.GoldLight)
            }
        }

        HorizontalDivider(color = LarpColors.Hairline)

        // Horizontally scrollable full-month heatmap
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            state.habits.forEach { habit ->
                var doneCount = 0
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.width(142.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HabitVectorIcon(icon = habit.icon, checkedToday = false, togglePulse = 0, size = 15.dp)
                        Text(
                            text = habit.name,
                            fontSize = 13.sp,
                            color = LarpColors.Ivory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    for (d in 1..daysCount) {
                        if (d > 1 && (d - 1) % 7 == 0) Spacer(Modifier.width(6.dp))
                        val iso = ym.atDay(d).toString()
                        val checked = habit.id in state.completions[iso].orEmpty()
                        if (checked) doneCount++
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (checked) LarpColors.Gold else Color(0x0FFFFFFF))
                        )
                    }

                    Spacer(Modifier.width(10.dp))
                    val pct = ((doneCount * 100f) / daysCount).toInt()
                    Text(
                        text = "$pct%",
                        fontSize = 12.sp,
                        color = LarpColors.GoldLight,
                        modifier = Modifier.width(40.dp)
                    )
                }
                HorizontalDivider(color = Color(0x08FFFFFF))
            }
        }

        // Weekly summary strip
        val weekCount = LarpRepository.weeksCountInMonth(today.year, today.monthValue)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (w in 0 until weekCount) {
                val dates = LarpRepository.weekDatesForMonth(today.year, today.monthValue, w)
                val pct = LarpRepository.weekCompletionPct(state, dates)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x06FFFFFF))
                        .border(1.dp, LarpColors.Hairline, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text("W${w + 1}", fontSize = 12.sp, letterSpacing = 1.4.sp, color = LarpColors.Ash)
                        Text("$pct%", fontFamily = FontFamily.Serif, fontSize = 16.sp, color = LarpColors.Ivory)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(Color(0x0FFFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                                .height(2.dp)
                                .background(LarpColors.Gold)
                        )
                    }
                }
            }
        }
    }
}
