package com.larp.tablet.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.larp.tablet.ui.theme.LarpColors
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun LuxuryCalendarPicker(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    var displayYear by remember(selectedDate) { mutableIntStateOf(selectedDate.year) }
    var displayMonth by remember(selectedDate) { mutableIntStateOf(selectedDate.monthValue) }
    var pickingMonth by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0B0B0E))
            .border(1.dp, LarpColors.GoldLight.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header with clickable Month/Year
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NavChip("‹") {
                if (pickingMonth) {
                    displayYear--
                } else {
                    val prev = YearMonth.of(displayYear, displayMonth).minusMonths(1)
                    displayYear = prev.year
                    displayMonth = prev.monthValue
                }
            }

            val title = if (pickingMonth) {
                displayYear.toString()
            } else {
                val mName = Month.of(displayMonth).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                "$mName $displayYear"
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { pickingMonth = !pickingMonth }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = FontFamily.Serif,
                    fontSize = 15.sp,
                    color = LarpColors.IvoryBright
                )
            }

            NavChip("›") {
                if (pickingMonth) {
                    displayYear++
                } else {
                    val next = YearMonth.of(displayYear, displayMonth).plusMonths(1)
                    displayYear = next.year
                    displayMonth = next.monthValue
                }
            }
        }

        if (pickingMonth) {
            // 3x4 fast month grid
            val months = Month.entries
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (col in 0 until 3) {
                            val m = months[row * 3 + col]
                            val isActive = m.value == displayMonth
                            val isCurrent = displayYear == today.year && m.value == today.monthValue
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isActive -> LarpColors.Gold
                                            isCurrent -> Color(0x0DFFFFFF)
                                            else -> Color(0x06FFFFFF)
                                        }
                                    )
                                    .then(
                                        if (isCurrent && !isActive) {
                                            Modifier.border(1.dp, LarpColors.GoldLight.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        } else Modifier
                                    )
                                    .clickable {
                                        displayMonth = m.value
                                        pickingMonth = false
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = m.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                                    fontSize = 12.sp,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isActive) Color(0xFF0B0B0D) else LarpColors.Ivory
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Weekday headers (Monday first)
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(text = d, fontSize = 12.sp, color = LarpColors.AshDim)
                    }
                }
            }

            val ym = YearMonth.of(displayYear, displayMonth)
            val firstDayOffset = (ym.atDay(1).dayOfWeek.value - 1) // Mon=0..Sun=6
            val totalCells = ((firstDayOffset + ym.lengthOfMonth() + 6) / 7) * 7

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (row in 0 until (totalCells / 7)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val idx = row * 7 + col
                            val dayNum = idx - firstDayOffset + 1
                            if (dayNum < 1 || dayNum > ym.lengthOfMonth()) {
                                Spacer(modifier = Modifier.weight(1f).height(30.dp))
                            } else {
                                val cellDate = ym.atDay(dayNum)
                                val isSelected = cellDate == selectedDate
                                val isToday = cellDate == today
                                val isPast = cellDate.isBefore(today)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .padding(horizontal = 2.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            when {
                                                isSelected -> LarpColors.Gold
                                                isToday -> Color(0x0DFFFFFF)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (isToday && !isSelected) {
                                                Modifier.border(1.dp, LarpColors.GoldLight.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                                            } else Modifier
                                        )
                                        .clickable { onSelectDate(cellDate) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = when {
                                            isSelected -> Color(0xFF0B0B0D)
                                            isToday -> LarpColors.IvoryBright
                                            isPast -> Color(0xFF4D4943)
                                            else -> LarpColors.Ivory
                                        }
                                    )
                                    if (isToday && !isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 2.dp)
                                                .size(3.dp)
                                                .clip(CircleShape)
                                                .background(LarpColors.GoldLight)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick-select shortcuts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickChip("Today") { onSelectDate(today) }
            QuickChip("Tomorrow") { onSelectDate(today.plusDays(1)) }
            QuickChip("+1W") { onSelectDate(today.plusDays(7)) }
        }
    }
}

@Composable
private fun NavChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0x08FFFFFF))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, fontSize = 16.sp, color = LarpColors.Ivory)
    }
}

@Composable
private fun QuickChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x0AFFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text = label, fontSize = 12.sp, color = LarpColors.Ash)
    }
}
