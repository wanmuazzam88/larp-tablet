package com.larp.tablet.data

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Serializable
enum class HabitIcon {
    SUNRISE,
    WORKOUT,
    STUDY,
    PLAN,
    RUNNING,
    SLEEP,
    CODE,
    BOOK,
    WATER,
    BUDGET,
    SOLAT,
    QURAN,
    ZIKIR,
    SUNNAH
}

@Serializable
data class Habit(
    val id: String,
    val name: String,
    val icon: HabitIcon
)

@Serializable
data class Assignment(
    val id: String,
    val title: String,
    val course: String,
    val priority: Int, // 3 = High, 2 = Medium, 1 = Low
    val dueDateIso: String, // YYYY-MM-DD
    val done: Boolean = false
) {
    fun daysLeft(today: LocalDate = LocalDate.now()): Long {
        val due = runCatching { LocalDate.parse(dueDateIso) }.getOrDefault(today)
        return ChronoUnit.DAYS.between(today, due)
    }
}

@Serializable
data class MentalEntry(
    val dateIso: String,
    val mood: Int,  // 1..10
    val drive: Int  // 1..10
)

@Serializable
data class JournalTask(
    val id: String,
    val text: String,
    val done: Boolean = false
)

@Serializable
data class JournalDay(
    val dateIso: String,
    val tasks: List<JournalTask> = emptyList(),
    val note: String = ""
)

@Serializable
data class DeenDay(
    val dateIso: String,
    val prayers: Set<String> = emptySet(),
    val quranPages: Int = 0,
    val adhkar: Set<String> = emptySet(),
    val sunnah: Set<String> = emptySet()
)

@Serializable
data class LarpState(
    val habits: List<Habit> = defaultHabits(),
    // Map of "YYYY-MM-DD" -> set of completed habit IDs
    val completions: Map<String, Set<String>> = emptyMap(),
    val assignments: List<Assignment> = defaultAssignments(),
    val courses: List<String> = defaultCourses(),
    // Map of "YYYY-MM-DD" -> MentalEntry
    val mentalLog: Map<String, MentalEntry> = emptyMap(),
    // Map of "YYYY-MM-DD" -> JournalDay (in-app only)
    val journal: Map<String, JournalDay> = emptyMap(),
    // Map of "YYYY-MM-DD" -> DeenDay (legacy)
    val deenLog: Map<String, DeenDay> = emptyMap(),
    val quranDailyGoal: Int = 4,
    // Weekly Deen ledger (Solat, Quran, Zikir, Sunnah)
    val deenItems: List<Habit> = defaultDeenItems(),
    val deenCompletions: Map<String, Set<String>> = emptyMap(),
    val useSmokedGlass: Boolean = false
) {
    companion object {
        fun defaultDeenItems(): List<Habit> = listOf(
            Habit("d_solat", "Solat", HabitIcon.SOLAT),
            Habit("d_quran", "Quran", HabitIcon.QURAN),
            Habit("d_zikir", "Zikir", HabitIcon.ZIKIR),
            Habit("d_sunnah", "Sunnah", HabitIcon.SUNNAH)
        )

        fun defaultCourses(): List<String> = listOf(
            "Math",
            "Digital Logic",
            "Fundamental Programming Concept",
            "Aspirasi",
            "Database"
        )

        fun defaultHabits(): List<Habit> = listOf(
            Habit("h_rise", "06:00 Rise", HabitIcon.SUNRISE),
            Habit("h_workout", "Workout", HabitIcon.WORKOUT),
            Habit("h_study", "Study", HabitIcon.STUDY),
            Habit("h_plan", "Daily Plan", HabitIcon.PLAN),
            Habit("h_running", "Running", HabitIcon.RUNNING)
        )

        fun defaultAssignments(today: LocalDate = LocalDate.now()): List<Assignment> = listOf(
            Assignment(
                id = "a_1",
                title = "ERD & Normalization Schema",
                course = "Database",
                priority = 3,
                dueDateIso = today.toString()
            ),
            Assignment(
                id = "a_2",
                title = "Karnaugh Map & Flip-Flop Lab",
                course = "Digital Logic",
                priority = 3,
                dueDateIso = today.plusDays(2).toString()
            ),
            Assignment(
                id = "a_3",
                title = "Loops & Recursion Exercise",
                course = "Fundamental Programming Concept",
                priority = 2,
                dueDateIso = today.plusDays(1).toString()
            ),
            Assignment(
                id = "a_4",
                title = "Calculus Problem Set 4",
                course = "Math",
                priority = 2,
                dueDateIso = today.plusDays(5).toString()
            ),
            Assignment(
                id = "a_5",
                title = "Reflection Essay Draft",
                course = "Aspirasi",
                priority = 1,
                dueDateIso = today.plusDays(9).toString()
            )
        )
    }
}
