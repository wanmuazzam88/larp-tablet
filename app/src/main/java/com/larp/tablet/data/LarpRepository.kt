package com.larp.tablet.data

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.larp.tablet.widgets.LarpAssignmentsWidget
import com.larp.tablet.widgets.LarpConsistencyWidget
import com.larp.tablet.widgets.LarpDeenWidget
import com.larp.tablet.widgets.LarpHabitWidget
import com.larp.tablet.widgets.LarpMentalWidget
import com.larp.tablet.widgets.WidgetSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.UUID

object LarpRepository {
    private const val PREFS_NAME = "larp_tablet_prefs"
    private const val KEY_STATE = "larp_state_v1"

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _state = MutableStateFlow<LarpState?>(null)
    val stateFlow: StateFlow<LarpState?> = _state.asStateFlow()

    fun load(context: Context): LarpState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_STATE, null)
        val loaded = if (raw != null) {
            runCatching { json.decodeFromString<LarpState>(raw) }.getOrElse { LarpState() }
        } else {
            val initial = seedInitialState()
            saveInternal(context, initial)
            initial
        }
        _state.value = loaded
        return loaded
    }

    private fun seedInitialState(): LarpState {
        val today = LocalDate.now()
        val mental = mutableMapOf<String, MentalEntry>()
        val sampleMoods = listOf(6, 7, 7, 8, 6, 8, 8)
        val sampleDrives = listOf(5, 7, 8, 7, 7, 9, 8)
        for (i in 0..6) {
            val d = today.minusDays((6 - i).toLong()).toString()
            mental[d] = MentalEntry(d, sampleMoods[i], sampleDrives[i])
        }
        return LarpState(
            habits = LarpState.defaultHabits(),
            completions = emptyMap(),
            assignments = LarpState.defaultAssignments(today),
            courses = LarpState.defaultCourses(),
            mentalLog = mental
        )
    }

    private fun saveInternal(context: Context, state: LarpState) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // commit() guarantees disk persistence immediately before widget updates read it
        prefs.edit().putString(KEY_STATE, json.encodeToString(state)).commit()
        _state.value = state
    }

    fun update(context: Context, triggerWidgetRefresh: Boolean = true, transform: (LarpState) -> LarpState): LarpState {
        val current = _state.value ?: load(context)
        val updated = transform(current)
        saveInternal(context, updated)
        if (triggerWidgetRefresh) {
            refreshAllWidgets(context.applicationContext)
        }
        return updated
    }

    fun toggleTodayHabit(context: Context, habitId: String, triggerWidgetRefresh: Boolean = true): LarpState {
        val todayIso = LocalDate.now().toString()
        return update(context, triggerWidgetRefresh) { s ->
            val currentSet = s.completions[todayIso].orEmpty()
            val nextSet = if (habitId in currentSet) currentSet - habitId else currentSet + habitId
            s.copy(completions = s.completions + (todayIso to nextSet))
        }
    }

    fun addHabit(context: Context, name: String, icon: HabitIcon): LarpState {
        val clean = name.trim()
        if (clean.isEmpty()) return load(context)
        return update(context) { s ->
            s.copy(habits = s.habits + Habit("h_${UUID.randomUUID().toString().take(8)}", clean, icon))
        }
    }

    fun updateHabit(context: Context, habitId: String, name: String, icon: HabitIcon): LarpState {
        val clean = name.trim()
        if (clean.isEmpty()) return load(context)
        return update(context) { s ->
            s.copy(habits = s.habits.map { if (it.id == habitId) it.copy(name = clean, icon = icon) else it })
        }
    }

    fun deleteHabit(context: Context, habitId: String): LarpState {
        return update(context) { s ->
            s.copy(habits = s.habits.filterNot { it.id == habitId })
        }
    }

    fun addAssignment(
        context: Context,
        title: String,
        course: String,
        priority: Int,
        dueDate: LocalDate
    ): LarpState {
        val clean = title.trim()
        if (clean.isEmpty()) return load(context)
        return update(context) { s ->
            val newItem = Assignment(
                id = "a_${UUID.randomUUID().toString().take(8)}",
                title = clean,
                course = course,
                priority = priority.coerceIn(1, 3),
                dueDateIso = dueDate.toString(),
                done = false
            )
            s.copy(assignments = s.assignments + newItem)
        }
    }

    fun setAssignmentDone(context: Context, id: String, done: Boolean, triggerWidgetRefresh: Boolean = true): LarpState {
        return update(context, triggerWidgetRefresh) { s ->
            s.copy(assignments = s.assignments.map { if (it.id == id) it.copy(done = done) else it })
        }
    }

    fun setTodayMental(context: Context, mood: Int? = null, drive: Int? = null, triggerWidgetRefresh: Boolean = true): LarpState {
        val todayIso = LocalDate.now().toString()
        return update(context, triggerWidgetRefresh) { s ->
            val prev = s.mentalLog[todayIso] ?: MentalEntry(todayIso, 8, 8)
            val next = prev.copy(
                mood = (mood ?: prev.mood).coerceIn(1, 10),
                drive = (drive ?: prev.drive).coerceIn(1, 10)
            )
            s.copy(mentalLog = s.mentalLog + (todayIso to next))
        }
    }

    fun setSurfaceSmoked(context: Context, smoked: Boolean): LarpState {
        return update(context) { it.copy(useSmokedGlass = smoked) }
    }

    // In-app Journal operations (no widget refresh needed)
    fun addJournalTask(context: Context, dateIso: String, text: String): LarpState {
        val clean = text.trim()
        if (clean.isEmpty()) return load(context)
        return update(context, triggerWidgetRefresh = false) { s ->
            val day = s.journal[dateIso] ?: JournalDay(dateIso)
            val newTask = JournalTask("jt_${UUID.randomUUID().toString().take(8)}", clean, false)
            s.copy(journal = s.journal + (dateIso to day.copy(tasks = day.tasks + newTask)))
        }
    }

    fun toggleJournalTask(context: Context, dateIso: String, taskId: String): LarpState {
        return update(context, triggerWidgetRefresh = false) { s ->
            val day = s.journal[dateIso] ?: return@update s
            val updated = day.tasks.map { if (it.id == taskId) it.copy(done = !it.done) else it }
            s.copy(journal = s.journal + (dateIso to day.copy(tasks = updated)))
        }
    }

    fun deleteJournalTask(context: Context, dateIso: String, taskId: String): LarpState {
        return update(context, triggerWidgetRefresh = false) { s ->
            val day = s.journal[dateIso] ?: return@update s
            val updated = day.tasks.filterNot { it.id == taskId }
            s.copy(journal = s.journal + (dateIso to day.copy(tasks = updated)))
        }
    }

    fun setJournalNote(context: Context, dateIso: String, note: String): LarpState {
        return update(context, triggerWidgetRefresh = false) { s ->
            val day = s.journal[dateIso] ?: JournalDay(dateIso)
            s.copy(journal = s.journal + (dateIso to day.copy(note = note)))
        }
    }

    fun toggleTodayDeenItem(context: Context, itemId: String, triggerWidgetRefresh: Boolean = true): LarpState {
        val todayIso = LocalDate.now().toString()
        return update(context, triggerWidgetRefresh) { s ->
            val currentSet = s.deenCompletions[todayIso].orEmpty()
            val nextSet = if (itemId in currentSet) currentSet - itemId else currentSet + itemId
            s.copy(deenCompletions = s.deenCompletions + (todayIso to nextSet))
        }
    }

    fun deenWeekCompletionPct(state: LarpState, dates: List<LocalDate>): Int {
        val total = (state.deenItems.size * dates.size).coerceAtLeast(1)
        val done = dates.sumOf { d ->
            state.deenCompletions[d.toString()].orEmpty().count { id -> state.deenItems.any { it.id == id } }
        }
        return ((done * 100f) / total).toInt()
    }

    // Deen tracker operations (legacy)
    fun todayDeen(state: LarpState, today: LocalDate = LocalDate.now()): DeenDay {
        val iso = today.toString()
        return state.deenLog[iso] ?: DeenDay(iso)
    }

    fun toggleDeenPrayer(context: Context, prayer: String, triggerWidgetRefresh: Boolean = true): LarpState {
        val iso = LocalDate.now().toString()
        return update(context, triggerWidgetRefresh) { s ->
            val day = s.deenLog[iso] ?: DeenDay(iso)
            val next = if (prayer in day.prayers) day.prayers - prayer else day.prayers + prayer
            s.copy(deenLog = s.deenLog + (iso to day.copy(prayers = next)))
        }
    }

    fun adjustQuranPages(context: Context, delta: Int, triggerWidgetRefresh: Boolean = true): LarpState {
        val iso = LocalDate.now().toString()
        return update(context, triggerWidgetRefresh) { s ->
            val day = s.deenLog[iso] ?: DeenDay(iso)
            val nextPages = (day.quranPages + delta).coerceIn(0, 604)
            s.copy(deenLog = s.deenLog + (iso to day.copy(quranPages = nextPages)))
        }
    }

    fun toggleDeenAdhkar(context: Context, slot: String, triggerWidgetRefresh: Boolean = true): LarpState {
        val iso = LocalDate.now().toString()
        return update(context, triggerWidgetRefresh) { s ->
            val day = s.deenLog[iso] ?: DeenDay(iso)
            val next = if (slot in day.adhkar) day.adhkar - slot else day.adhkar + slot
            s.copy(deenLog = s.deenLog + (iso to day.copy(adhkar = next)))
        }
    }

    fun toggleDeenSunnah(context: Context, name: String, triggerWidgetRefresh: Boolean = true): LarpState {
        val iso = LocalDate.now().toString()
        return update(context, triggerWidgetRefresh) { s ->
            val day = s.deenLog[iso] ?: DeenDay(iso)
            val next = if (name in day.sunnah) day.sunnah - name else day.sunnah + name
            s.copy(deenLog = s.deenLog + (iso to day.copy(sunnah = next)))
        }
    }

    fun refreshAllWidgets(context: Context) {
        val appCtx = context.applicationContext
        ioScope.launch {
            refreshAllWidgetsSuspend(appCtx)
        }
    }

    suspend fun refreshAllWidgetsSuspend(context: Context) {
        val appCtx = context.applicationContext
        val manager = GlanceAppWidgetManager(appCtx)
        updateWidgetClass(appCtx, manager, LarpHabitWidget::class.java) { LarpHabitWidget() }
        updateWidgetClass(appCtx, manager, LarpAssignmentsWidget::class.java) { LarpAssignmentsWidget() }
        updateWidgetClass(appCtx, manager, LarpConsistencyWidget::class.java) { LarpConsistencyWidget() }
        updateWidgetClass(appCtx, manager, LarpMentalWidget::class.java) { LarpMentalWidget() }
        updateWidgetClass(appCtx, manager, LarpDeenWidget::class.java) { LarpDeenWidget() }
    }

    private suspend fun <T : GlanceAppWidget> updateWidgetClass(
        context: Context,
        manager: GlanceAppWidgetManager,
        clazz: Class<T>,
        factory: () -> T
    ) {
        runCatching {
            val ids = manager.getGlanceIds(clazz)
            if (ids.isEmpty()) return
            val widget = factory()
            ids.forEach { glanceId ->
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[WidgetSync.REV_KEY] = (prefs[WidgetSync.REV_KEY] ?: 0) + 1
                }
                widget.update(context, glanceId)
            }
        }
    }

    fun weekDatesForMonth(year: Int, month: Int, weekIndex: Int): List<LocalDate> {
        val firstOfMonth = LocalDate.of(year, month, 1)
        val firstMonday = firstOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val start = firstMonday.plusWeeks(weekIndex.toLong())
        return (0..6).map { start.plusDays(it.toLong()) }
    }

    fun weeksCountInMonth(year: Int, month: Int): Int {
        val firstOfMonth = LocalDate.of(year, month, 1)
        val lastOfMonth = firstOfMonth.withDayOfMonth(firstOfMonth.lengthOfMonth())
        val firstMonday = firstOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val days = java.time.temporal.ChronoUnit.DAYS.between(firstMonday, lastOfMonth).toInt()
        return (days / 7) + 1
    }

    fun currentWeekIndexInMonth(today: LocalDate = LocalDate.now()): Int {
        val firstOfMonth = today.withDayOfMonth(1)
        val firstMonday = firstOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val days = java.time.temporal.ChronoUnit.DAYS.between(firstMonday, today).toInt()
        val maxIdx = (weeksCountInMonth(today.year, today.monthValue) - 1).coerceAtLeast(0)
        return (days / 7).coerceIn(0, maxIdx)
    }

    fun sortedActiveAssignments(state: LarpState, today: LocalDate = LocalDate.now()): List<Assignment> {
        return state.assignments
            .filter { !it.done }
            .sortedWith(compareByDescending<Assignment> { it.priority }.thenBy { it.daysLeft(today) })
    }

    fun dailyCompletionPcts(state: LarpState, dates: List<LocalDate>): List<Int> {
        val total = state.habits.size.coerceAtLeast(1)
        return dates.map { d ->
            val done = state.completions[d.toString()].orEmpty().count { id -> state.habits.any { it.id == id } }
            ((done * 100f) / total).toInt()
        }
    }

    fun weekCompletionPct(state: LarpState, dates: List<LocalDate>): Int {
        val total = (state.habits.size * dates.size).coerceAtLeast(1)
        val done = dates.sumOf { d ->
            state.completions[d.toString()].orEmpty().count { id -> state.habits.any { it.id == id } }
        }
        return ((done * 100f) / total).toInt()
    }

    fun topHabitsForMonth(state: LarpState, today: LocalDate = LocalDate.now()): List<Pair<Habit, Int>> {
        val elapsed = today.dayOfMonth.coerceAtLeast(1)
        val dates = (1..elapsed).map { today.withDayOfMonth(it) }
        return state.habits.map { habit ->
            val done = dates.count { d -> habit.id in state.completions[d.toString()].orEmpty() }
            habit to ((done * 100f) / elapsed).toInt()
        }.sortedByDescending { it.second }.take(3)
    }

    fun last7Mental(state: LarpState, today: LocalDate = LocalDate.now()): List<MentalEntry> {
        return (6 downTo 0).map { offset ->
            val iso = today.minusDays(offset.toLong()).toString()
            state.mentalLog[iso] ?: MentalEntry(iso, 7, 7)
        }
    }
}
