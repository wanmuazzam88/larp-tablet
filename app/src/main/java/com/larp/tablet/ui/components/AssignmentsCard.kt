package com.larp.tablet.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.larp.tablet.data.Assignment
import com.larp.tablet.data.LarpRepository
import com.larp.tablet.data.LarpState
import com.larp.tablet.ui.theme.LarpColors
import com.larp.tablet.ui.theme.luxuryCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val SmoothEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun AssignmentsCard(
    state: LarpState,
    onAddAssignment: (title: String, course: String, priority: Int, dueDate: LocalDate) -> Unit,
    onSetDone: (id: String, done: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val activeItems = remember(state.assignments) { LarpRepository.sortedActiveAssignments(state, today) }
    val binnedItems = remember(state.assignments) { state.assignments.filter { it.done } }

    var addOpen by remember { mutableStateOf(false) }
    var binOpen by remember { mutableStateOf(false) }
    var calOpen by remember { mutableStateOf(false) }

    var titleInput by remember { mutableStateOf("") }
    var selectedCourse by remember(state.courses) { mutableStateOf(state.courses.firstOrNull() ?: "Math") }
    var selectedPriority by remember { mutableStateOf(3) }
    var selectedDue by remember { mutableStateOf(today.plusDays(2)) }
    var courseMenuExpanded by remember { mutableStateOf(false) }
    var priorityMenuExpanded by remember { mutableStateOf(false) }

    // 3-stage completion animation state: Strike L->R -> Crumple -> Parabolic throw into lower-right bin
    val scope = rememberCoroutineScope()
    val strikeProgress = remember { mutableStateMapOf<String, Animatable<Float, *>>() }
    val crumpleProgress = remember { mutableStateMapOf<String, Animatable<Float, *>>() }
    var flyingBallVisible by remember { mutableStateOf(false) }
    val ballProgress = remember { Animatable(0f) }
    var ballStart by remember { mutableStateOf(Offset.Zero) }
    var binCenter by remember { mutableStateOf(Offset(260f, 340f)) }
    var binLidOpen by remember { mutableStateOf(false) }
    val binScale = remember { Animatable(1f) }
    val itemCenters = remember { mutableStateMapOf<String, Offset>() }

    val plusRotation by animateFloatAsState(
        targetValue = if (addOpen) 45f else 0f,
        animationSpec = tween(320, easing = SmoothEase),
        label = "plus_rot"
    )
    val binLidAngle by animateFloatAsState(
        targetValue = if (binLidOpen) 34f else 0f,
        animationSpec = tween(240, easing = SmoothEase),
        label = "bin_lid"
    )

    fun triggerCompleteAnimation(item: Assignment) {
        if (strikeProgress.containsKey(item.id)) return
        val strikeAnim = Animatable(0f)
        val crumpleAnim = Animatable(0f)
        strikeProgress[item.id] = strikeAnim
        crumpleProgress[item.id] = crumpleAnim

        scope.launch {
            // Stage 1: Left-to-right strike line across title
            strikeAnim.animateTo(1f, tween(360, easing = SmoothEase))
            // Stage 2: Crumple card like paper
            binLidOpen = true
            crumpleAnim.animateTo(1f, tween(380, easing = CubicBezierEasing(0.55f, 0.06f, 0.68f, 0.19f)))
            // Stage 3: Parabolic arc throw into lower-right garbage bin
            ballStart = itemCenters[item.id] ?: Offset(160f, 120f)
            ballProgress.snapTo(0f)
            flyingBallVisible = true
            ballProgress.animateTo(1f, tween(420))
            flyingBallVisible = false
            binLidOpen = false

            // Bin catch recoil
            launch {
                binScale.animateTo(1.18f, tween(130, easing = SmoothEase))
                binScale.animateTo(1f, tween(220, easing = SmoothEase))
            }

            onSetDone(item.id, true)
            delay(80)
            strikeProgress.remove(item.id)
            crumpleProgress.remove(item.id)
        }
    }

    Box(
        modifier = modifier
            .luxuryCard(state.useSmokedGlass)
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (binOpen) "COMPLETED BIN" else "ASSIGNMENTS",
                        fontSize = 12.sp,
                        letterSpacing = 2.sp,
                        color = LarpColors.Ash
                    )
                    Text(
                        text = if (binOpen) "${binnedItems.size} DONE" else "${activeItems.size} LEFT",
                        fontSize = 12.sp,
                        color = LarpColors.Gold
                    )
                }

                // Animated '+' button (rotates 45deg to X)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x0AFFFFFF))
                        .border(1.dp, LarpColors.HairlineStrong, RoundedCornerShape(8.dp))
                        .clickable {
                            if (binOpen) binOpen = false
                            addOpen = !addOpen
                            if (!addOpen) calOpen = false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer { rotationZ = plusRotation }
                    ) {
                        val c = size.width / 2f
                        drawLine(LarpColors.GoldLight, Offset(c, 2f), Offset(c, size.height - 2f), 1.6.dp.toPx(), StrokeCap.Round)
                        drawLine(LarpColors.GoldLight, Offset(2f, c), Offset(size.width - 2f, c), 1.6.dp.toPx(), StrokeCap.Round)
                    }
                }
            }

            HorizontalDivider(color = LarpColors.Hairline)

            // Smooth Animated Add Drawer
            AnimatedVisibility(
                visible = addOpen,
                enter = expandVertically(tween(340, easing = SmoothEase)) + fadeIn(tween(240)),
                exit = shrinkVertically(tween(280, easing = SmoothEase)) + fadeOut(tween(180))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x66000000))
                        .border(1.dp, LarpColors.HairlineStrong, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BasicTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        singleLine = true,
                        textStyle = TextStyle(color = LarpColors.IvoryBright, fontSize = 13.sp),
                        cursorBrush = SolidColor(LarpColors.Gold),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            ) {
                                if (titleInput.isEmpty()) {
                                    Text("Assignment title", fontSize = 13.sp, color = Color(0xFF656058))
                                }
                                inner()
                            }
                        }
                    )
                    HorizontalDivider(color = Color(0x1EFFFFFF))

                    // Course + Priority + Date Trigger Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Course Selector
                        Box(modifier = Modifier.weight(1.2f)) {
                            SelectorBox(text = selectedCourse) { courseMenuExpanded = true }
                            DropdownMenu(
                                expanded = courseMenuExpanded,
                                onDismissRequest = { courseMenuExpanded = false },
                                modifier = Modifier.background(Color(0xFF141418))
                            ) {
                                state.courses.forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text(c, fontSize = 12.sp, color = LarpColors.Ivory) },
                                        onClick = {
                                            selectedCourse = c
                                            courseMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Priority Selector
                        Box(modifier = Modifier.weight(0.9f)) {
                            val pLabel = when (selectedPriority) { 3 -> "High"; 2 -> "Medium"; else -> "Low" }
                            SelectorBox(text = pLabel) { priorityMenuExpanded = true }
                            DropdownMenu(
                                expanded = priorityMenuExpanded,
                                onDismissRequest = { priorityMenuExpanded = false },
                                modifier = Modifier.background(Color(0xFF141418))
                            ) {
                                listOf(3 to "High", 2 to "Medium", 1 to "Low").forEach { (lvl, lbl) ->
                                    DropdownMenuItem(
                                        text = { Text(lbl, fontSize = 12.sp, color = LarpColors.Ivory) },
                                        onClick = {
                                            selectedPriority = lvl
                                            priorityMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Date Trigger
                        Box(modifier = Modifier.weight(1f)) {
                            val dText = formatShortDue(selectedDue, today)
                            SelectorBox(text = dText, accent = true) { calOpen = !calOpen }
                        }
                    }

                    AnimatedVisibility(
                        visible = calOpen,
                        enter = expandVertically(tween(280, easing = SmoothEase)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(220, easing = SmoothEase)) + fadeOut(tween(150))
                    ) {
                        LuxuryCalendarPicker(
                            selectedDate = selectedDue,
                            onSelectDate = {
                                selectedDue = it
                                calOpen = false
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 12.sp,
                            color = LarpColors.Ash,
                            modifier = Modifier
                                .clickable {
                                    addOpen = false
                                    calOpen = false
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(LarpColors.Gold)
                                .clickable {
                                    if (titleInput.isNotBlank()) {
                                        onAddAssignment(titleInput, selectedCourse, selectedPriority, selectedDue)
                                        titleInput = ""
                                        addOpen = false
                                        calOpen = false
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("Add", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0B0B0D))
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Scrollable Assignment List or Completed Bin
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 285.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (binOpen) {
                    if (binnedItems.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("BIN EMPTY", fontSize = 12.sp, letterSpacing = 1.6.sp, color = LarpColors.AshDim)
                            }
                        }
                    } else {
                        items(binnedItems, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x06FFFFFF))
                                    .border(1.dp, LarpColors.Hairline, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = item.title,
                                        fontSize = 13.sp,
                                        color = LarpColors.Ash,
                                        textDecoration = TextDecoration.LineThrough,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.course.uppercase(),
                                        fontSize = 11.sp,
                                        letterSpacing = 1.sp,
                                        color = Color(0xFF656058),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0x0AFFFFFF))
                                        .border(1.dp, LarpColors.HairlineStrong, RoundedCornerShape(7.dp))
                                        .clickable { onSetDone(item.id, false) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text("RESTORE", fontSize = 11.sp, letterSpacing = 1.sp, color = LarpColors.GoldLight)
                                }
                            }
                        }
                    }
                } else {
                    if (activeItems.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("ALL CLEAR", fontSize = 12.sp, letterSpacing = 1.6.sp, color = LarpColors.AshDim)
                            }
                        }
                    } else {
                        items(activeItems, key = { it.id }) { item ->
                            val strikeVal = strikeProgress[item.id]?.value ?: 0f
                            val crumpleVal = crumpleProgress[item.id]?.value ?: 0f

                            AssignmentRowItem(
                                item = item,
                                today = today,
                                strikeProgress = strikeVal,
                                crumpleProgress = crumpleVal,
                                onPositioned = { center -> itemCenters[item.id] = center },
                                onCompleteClick = { triggerCompleteAnimation(item) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = LarpColors.Hairline)

            // Lower-right Garbage Bin Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (binOpen) "ARCHIVE" else "",
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    color = LarpColors.AshDim
                )

                Row(
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInParent()
                            binCenter = Offset(pos.x + coords.size.width * 0.4f, pos.y + 340f)
                        }
                        .graphicsLayer {
                            scaleX = binScale.value
                            scaleY = binScale.value
                        }
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0x08FFFFFF))
                        .border(
                            1.dp,
                            if (binOpen) LarpColors.GoldLight.copy(alpha = 0.48f) else LarpColors.HairlineStrong,
                            RoundedCornerShape(9.dp)
                        )
                        .clickable {
                            binOpen = !binOpen
                            addOpen = false
                            calOpen = false
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GarbageBinIcon(
                        lidAngle = binLidAngle,
                        tint = if (binOpen) LarpColors.GoldPale else LarpColors.Ash
                    )
                    Text(
                        text = binnedItems.size.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = LarpColors.GoldLight
                    )
                }
            }
        }

        // Flying crumpled paper ball overlay (parabolic toss into lower-right bin)
        if (flyingBallVisible) {
            val t = ballProgress.value
            val x = ballStart.x + (binCenter.x - ballStart.x) * t
            val linearY = ballStart.y + (binCenter.y - ballStart.y) * t
            val arcLift = -4f * 130f * t * (1f - t)
            val y = linearY + arcLift
            val ballScale = 1f - 0.5f * t

            Canvas(
                modifier = Modifier
                    .offset { IntOffset(x.roundToInt() - 12, y.roundToInt() - 12) }
                    .size(24.dp)
                    .graphicsLayer {
                        rotationZ = t * 520f
                        scaleX = ballScale
                        scaleY = ballScale
                        alpha = if (t > 0.85f) (1f - t) / 0.15f else 1f
                    }
            ) {
                val w = size.width
                val h = size.height
                val poly = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    lineTo(w * 0.82f, h * 0.22f)
                    lineTo(w * 0.92f, h * 0.52f)
                    lineTo(w * 0.76f, h * 0.84f)
                    lineTo(w * 0.42f, h * 0.92f)
                    lineTo(w * 0.14f, h * 0.72f)
                    lineTo(w * 0.08f, h * 0.36f)
                    lineTo(w * 0.30f, h * 0.16f)
                    close()
                }
                drawPath(poly, Color(0xFFD6C7AD))
                drawPath(poly, Color(0xFF8E7D63), style = Stroke(width = 1.2.dp.toPx()))
                drawLine(Color(0xFF6B5E4A), Offset(w * 0.30f, h * 0.16f), Offset(w * 0.52f, h * 0.48f), 1.dp.toPx())
                drawLine(Color(0xFF6B5E4A), Offset(w * 0.52f, h * 0.48f), Offset(w * 0.76f, h * 0.84f), 1.dp.toPx())
            }
        }
    }
}

private data class UrgencyStyle(
    val bgBrush: Brush,
    val borderColor: Color,
    val leftBarColor: Color,
    val accentColor: Color,
    val dueColor: Color,
    val titleColor: Color
)

@Composable
private fun AssignmentRowItem(
    item: Assignment,
    today: LocalDate,
    strikeProgress: Float,
    crumpleProgress: Float,
    onPositioned: (Offset) -> Unit,
    onCompleteClick: () -> Unit
) {
    val daysLeft = item.daysLeft(today)

    val style = when {
        daysLeft <= 0 -> UrgencyStyle(
            bgBrush = Brush.horizontalGradient(listOf(LarpColors.CrimsonBg, Color(0x0FB95C4A))),
            borderColor = LarpColors.CrimsonBorder,
            leftBarColor = LarpColors.CrimsonBronze,
            accentColor = Color(0xFFE2907D),
            dueColor = LarpColors.CrimsonText,
            titleColor = Color(0xFFFAF6F0)
        )
        daysLeft == 1L -> UrgencyStyle(
            bgBrush = Brush.horizontalGradient(listOf(Color(0x2BC9A96E), Color(0x0AC9A96E))),
            borderColor = LarpColors.Gold.copy(alpha = 0.36f),
            leftBarColor = LarpColors.GoldLight,
            accentColor = LarpColors.GoldLight,
            dueColor = Color(0xFFE6CC9A),
            titleColor = LarpColors.IvoryBright
        )
        daysLeft <= 3L -> UrgencyStyle(
            bgBrush = SolidColor(LarpColors.Gold.copy(alpha = 0.08f)),
            borderColor = LarpColors.Gold.copy(alpha = 0.22f),
            leftBarColor = Color(0xFFB8985E),
            accentColor = LarpColors.Gold,
            dueColor = LarpColors.GoldLight,
            titleColor = LarpColors.Ivory
        )
        daysLeft <= 6L -> UrgencyStyle(
            bgBrush = SolidColor(Color(0x07FFFFFF)),
            borderColor = Color(0x14FFFFFF),
            leftBarColor = Color.Transparent,
            accentColor = Color(0xFF9E988E),
            dueColor = Color(0xFFA8A298),
            titleColor = Color(0xFFD6D0C6)
        )
        else -> UrgencyStyle(
            bgBrush = SolidColor(Color.Transparent),
            borderColor = Color(0x0DFFFFFF),
            leftBarColor = Color.Transparent,
            accentColor = LarpColors.AshDim,
            dueColor = LarpColors.AshDim,
            titleColor = Color(0xFFA8A298)
        )
    }
    val bgBrush = style.bgBrush
    val borderColor = style.borderColor
    val leftBarColor = style.leftBarColor
    val accentColor = style.accentColor
    val dueColor = style.dueColor
    val titleColor = style.titleColor

    val timeTag = when {
        daysLeft < 0 -> "OVERDUE"
        daysLeft == 0L -> "TODAY"
        daysLeft == 1L -> "1D LEFT"
        else -> "${daysLeft}D LEFT"
    }
    val dueDate = runCatching { LocalDate.parse(item.dueDateIso) }.getOrDefault(today)
    val dueText = formatShortDue(dueDate, today)

    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInParent()
                onPositioned(Offset(pos.x + coords.size.width * 0.5f, pos.y + coords.size.height * 0.5f))
            }
            .graphicsLayer {
                scaleX = 1f - 0.78f * crumpleProgress
                scaleY = 1f - 0.65f * crumpleProgress
                rotationZ = if (crumpleProgress > 0f) -12f * crumpleProgress else 0f
                alpha = 1f - crumpleProgress
            }
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leftBarColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(54.dp)
                    .background(leftBarColor)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (strikeProgress > 0f) LarpColors.Gold else Color.Transparent)
                        .border(1.dp, accentColor, RoundedCornerShape(4.dp))
                        .clickable(onClick = onCompleteClick)
                )

                Column(modifier = Modifier.weight(1f)) {
                    // Title with animated left-to-right gold strike line
                    Box {
                        Text(
                            text = item.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = titleColor.copy(alpha = 1f - 0.38f * strikeProgress),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (strikeProgress > 0f) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val cy = size.height * 0.54f
                                drawLine(
                                    color = LarpColors.GoldPale,
                                    start = Offset(0f, cy),
                                    end = Offset(size.width * strikeProgress, cy),
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(3.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PriorityMicroBars(level = item.priority, color = accentColor)
                        Text(
                            text = item.course.uppercase(),
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            color = LarpColors.AshDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text("·", fontSize = 11.sp, color = LarpColors.AshDim)
                        Text(dueText, fontSize = 11.sp, color = LarpColors.AshDim)
                    }
                }
            }

            Text(
                text = timeTag,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.9.sp,
                color = dueColor
            )
        }
    }
}

@Composable
private fun PriorityMicroBars(level: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(6.dp, 8.dp, 11.dp).forEachIndexed { idx, h ->
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(h)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (level >= idx + 1) color else Color(0x1EFFFFFF))
            )
        }
    }
}

@Composable
private fun GarbageBinIcon(lidAngle: Float, tint: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        rotate(degrees = lidAngle, pivot = Offset(w * 0.78f, h * 0.28f)) {
            drawLine(tint, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.84f, h * 0.28f), stroke.width, StrokeCap.Round)
            val handle = Path().apply {
                moveTo(w * 0.36f, h * 0.28f)
                lineTo(w * 0.36f, h * 0.16f)
                lineTo(w * 0.64f, h * 0.16f)
                lineTo(w * 0.64f, h * 0.28f)
            }
            drawPath(handle, tint, style = stroke)
        }

        val body = Path().apply {
            moveTo(w * 0.25f, h * 0.30f)
            lineTo(w * 0.30f, h * 0.86f)
            lineTo(w * 0.70f, h * 0.86f)
            lineTo(w * 0.75f, h * 0.30f)
        }
        drawPath(body, tint, style = stroke)
        drawLine(tint, Offset(w * 0.42f, h * 0.46f), Offset(w * 0.42f, h * 0.70f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.58f, h * 0.46f), Offset(w * 0.58f, h * 0.70f), stroke.width, StrokeCap.Round)
    }
}

@Composable
private fun SelectorBox(text: String, accent: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF141418))
            .border(1.dp, if (accent) LarpColors.Gold.copy(alpha = 0.4f) else LarpColors.HairlineStrong, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = if (accent) LarpColors.GoldPale else LarpColors.Ivory,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatShortDue(date: LocalDate, today: LocalDate): String {
    return when {
        date == today -> "Today"
        date == today.plusDays(1) -> "Tomorrow"
        else -> date.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))
    }
}
