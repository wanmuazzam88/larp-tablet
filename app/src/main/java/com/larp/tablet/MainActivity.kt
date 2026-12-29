package com.larp.tablet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.larp.tablet.data.LarpRepository
import com.larp.tablet.ui.components.AssignmentsCard
import com.larp.tablet.ui.components.ConsistencyCard
import com.larp.tablet.ui.components.FullMonthView
import com.larp.tablet.ui.components.LarpHabitCard
import com.larp.tablet.ui.components.MentalStateCard
import com.larp.tablet.ui.theme.LarpColors
import com.larp.tablet.ui.theme.LarpTheme
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val currentDateFlow = MutableStateFlow(LocalDate.now())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LarpRepository.load(applicationContext)

        setContent {
            LarpTheme {
                val today by currentDateFlow.collectAsState()
                LarpTabletScreen(today = today)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val now = LocalDate.now()
        if (currentDateFlow.value != now) {
            currentDateFlow.value = now
            LarpRepository.refreshAllWidgets(applicationContext)
        }
    }

    override fun onPause() {
        super.onPause()
        LarpRepository.refreshAllWidgets(applicationContext)
    }
}

@Composable
private fun LarpTabletScreen(today: LocalDate) {
    val context = LocalContext.current
    val stateOrNull by LarpRepository.stateFlow.collectAsState()
    val state = stateOrNull ?: remember { LarpRepository.load(context) }

    var showMonthly by remember { mutableStateOf(false) }
    var selectedWeek by remember(today) { mutableIntStateOf(LarpRepository.currentWeekIndexInMonth(today)) }

    val backdrop = Brush.linearGradient(
        colors = listOf(LarpColors.Background, LarpColors.BackgroundMid, Color(0xFF08080A))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdrop)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Minimal Switcher (Home / Monthly | Obsidian / Smoked Glass)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SegmentedPill(
                    left = "Home",
                    right = "Monthly",
                    rightSelected = showMonthly,
                    onSelectLeft = { showMonthly = false },
                    onSelectRight = { showMonthly = true }
                )

                SegmentedPill(
                    left = "Obsidian",
                    right = "Smoked Glass",
                    rightSelected = state.useSmokedGlass,
                    onSelectLeft = { LarpRepository.setSurfaceSmoked(context, false) },
                    onSelectRight = { LarpRepository.setSurfaceSmoked(context, true) }
                )
            }

            if (showMonthly) {
                FullMonthView(
                    state = state,
                    onBackHome = { showMonthly = false }
                )
            } else {
                // Responsive Tablet Grid: 2 columns on landscape/tablet (>= 760dp), stacked on portrait
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth >= 760.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(7f),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                LarpHabitCard(
                                    state = state,
                                    today = today,
                                    selectedWeek = selectedWeek,
                                    onSelectWeek = { selectedWeek = it },
                                    onToggleToday = { LarpRepository.toggleTodayHabit(context, it) },
                                    onOpenFullMonth = { showMonthly = true },
                                    onAddHabit = { n, ic -> LarpRepository.addHabit(context, n, ic) },
                                    onUpdateHabit = { id, n, ic -> LarpRepository.updateHabit(context, id, n, ic) },
                                    onDeleteHabit = { LarpRepository.deleteHabit(context, it) }
                                )
                                MentalStateCard(
                                    state = state,
                                    onMoodChange = { LarpRepository.setTodayMental(context, mood = it) },
                                    onDriveChange = { LarpRepository.setTodayMental(context, drive = it) }
                                )
                            }

                            Column(
                                modifier = Modifier.weight(5f),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                AssignmentsCard(
                                    state = state,
                                    onAddAssignment = { t, c, p, d ->
                                        LarpRepository.addAssignment(context, t, c, p, d)
                                    },
                                    onSetDone = { id, done -> LarpRepository.setAssignmentDone(context, id, done) }
                                )
                                ConsistencyCard(
                                    state = state,
                                    selectedWeek = selectedWeek
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            LarpHabitCard(
                                state = state,
                                today = today,
                                selectedWeek = selectedWeek,
                                onSelectWeek = { selectedWeek = it },
                                onToggleToday = { LarpRepository.toggleTodayHabit(context, it) },
                                onOpenFullMonth = { showMonthly = true },
                                onAddHabit = { n, ic -> LarpRepository.addHabit(context, n, ic) },
                                onUpdateHabit = { id, n, ic -> LarpRepository.updateHabit(context, id, n, ic) },
                                onDeleteHabit = { LarpRepository.deleteHabit(context, it) }
                            )
                            AssignmentsCard(
                                state = state,
                                onAddAssignment = { t, c, p, d ->
                                    LarpRepository.addAssignment(context, t, c, p, d)
                                },
                                onSetDone = { id, done -> LarpRepository.setAssignmentDone(context, id, done) }
                            )
                            MentalStateCard(
                                state = state,
                                onMoodChange = { LarpRepository.setTodayMental(context, mood = it) },
                                onDriveChange = { LarpRepository.setTodayMental(context, drive = it) }
                            )
                            ConsistencyCard(
                                state = state,
                                selectedWeek = selectedWeek
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SegmentedPill(
    left: String,
    right: String,
    rightSelected: Boolean,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(Color(0xFF121215))
            .border(1.dp, LarpColors.HairlineStrong, shape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        PillOption(label = left, selected = !rightSelected, onClick = onSelectLeft)
        PillOption(label = right, selected = rightSelected, onClick = onSelectRight)
    }
}

@Composable
private fun PillOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) LarpColors.Gold else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color(0xFF0B0B0D) else LarpColors.Ash
        )
    }
}
