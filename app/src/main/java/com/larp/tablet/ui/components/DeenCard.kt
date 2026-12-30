package com.larp.tablet.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.larp.tablet.data.LarpRepository
import com.larp.tablet.data.LarpState
import com.larp.tablet.ui.theme.LarpColors
import com.larp.tablet.ui.theme.luxuryCard
import java.time.LocalDate

private val DeenEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val FivePrayers = listOf("Subuh", "Zohor", "Asar", "Maghrib", "Isyak")
private val AdhkarSlots = listOf("Morning", "Evening")
private val SunnahList = listOf("Dhuha", "Tahajjud", "Rawatib")

@Composable
fun DeenCard(
    state: LarpState,
    today: LocalDate,
    onTogglePrayer: (String) -> Unit,
    onAdjustQuran: (Int) -> Unit,
    onToggleAdhkar: (String) -> Unit,
    onToggleSunnah: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val deen = LarpRepository.todayDeen(state, today)
    val solatCount = FivePrayers.count { it in deen.prayers }
    val solatProgress by animateFloatAsState(
        targetValue = solatCount / 5f,
        animationSpec = tween(360, easing = DeenEase),
        label = "solat_bar"
    )
    val quranGoal = state.quranDailyGoal.coerceAtLeast(1)
    val quranProgress by animateFloatAsState(
        targetValue = (deen.quranPages.toFloat() / quranGoal).coerceIn(0f, 1f),
        animationSpec = tween(320, easing = DeenEase),
        label = "quran_bar"
    )

    Column(
        modifier = modifier
            .luxuryCard(state.useSmokedGlass)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: DEEN + rolling prayer count
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "DEEN",
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                color = LarpColors.Ash
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OdometerNumber(value = solatCount, fontSize = 20.sp, color = LarpColors.GoldLight)
                Text(
                    text = "/ 5 SOLAT",
                    fontSize = 11.sp,
                    letterSpacing = 1.2.sp,
                    color = LarpColors.AshDim,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }

        // Razor gold progress bar for the 5 prayers
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Color(0x0FFFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(solatProgress)
                    .fillMaxHeight()
                    .background(LarpColors.Gold)
            )
        }

        // 5 Daily Prayers (Subuh, Zohor, Asar, Maghrib, Isyak)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FivePrayers.forEach { prayer ->
                val done = prayer in deen.prayers
                val shape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(
                            if (done) {
                                Brush.linearGradient(listOf(Color(0xFFD8BC86), Color(0xFFB89455)))
                            } else {
                                SolidColor(Color(0x08FFFFFF))
                            }
                        )
                        .border(
                            1.dp,
                            if (done) LarpColors.GoldPale else LarpColors.HairlineStrong,
                            shape
                        )
                        .clickable { onTogglePrayer(prayer) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = prayer,
                        fontSize = 12.sp,
                        fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (done) Color(0xFF0B0B0D) else LarpColors.Ivory
                    )
                }
            }
        }

        HorizontalDivider(color = LarpColors.Hairline)

        // Quran Daily Reading Row
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "QURAN",
                        fontSize = 11.sp,
                        letterSpacing = 1.8.sp,
                        color = LarpColors.Ash
                    )
                    Text(
                        text = "${deen.quranPages} / $quranGoal PAGES",
                        fontSize = 12.sp,
                        color = LarpColors.GoldLight
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepChip("−") { onAdjustQuran(-1) }
                    StepChip("+", accent = true) { onAdjustQuran(1) }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color(0x0FFFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(quranProgress)
                        .fillMaxHeight()
                        .background(LarpColors.GoldLight)
                )
            }
        }

        HorizontalDivider(color = LarpColors.Hairline)

        // Zikir (Morning / Evening) & Sunnah (Dhuha / Tahajjud / Rawatib)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("ZIKIR", fontSize = 11.sp, letterSpacing = 1.8.sp, color = LarpColors.AshDim)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdhkarSlots.forEach { slot ->
                        DeenTogglePill(
                            label = slot,
                            active = slot in deen.adhkar,
                            onClick = { onToggleAdhkar(slot) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1.45f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("SUNNAH", fontSize = 11.sp, letterSpacing = 1.8.sp, color = LarpColors.AshDim)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SunnahList.forEach { name ->
                        DeenTogglePill(
                            label = name,
                            active = name in deen.sunnah,
                            onClick = { onToggleSunnah(name) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeenTogglePill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (active) LarpColors.Gold.copy(alpha = 0.22f) else Color(0x06FFFFFF))
            .border(1.dp, if (active) LarpColors.GoldLight.copy(alpha = 0.50f) else LarpColors.Hairline, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
            color = if (active) LarpColors.GoldPale else LarpColors.Ash
        )
    }
}

@Composable
private fun StepChip(symbol: String, accent: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(shape)
            .background(Color(0x0EFFFFFF))
            .border(1.dp, if (accent) LarpColors.Gold.copy(alpha = 0.4f) else LarpColors.HairlineStrong, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            fontSize = 14.sp,
            color = if (accent) LarpColors.GoldLight else LarpColors.Ivory
        )
    }
}
