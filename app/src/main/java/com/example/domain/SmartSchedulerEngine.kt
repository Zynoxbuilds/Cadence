package com.example.domain

import com.example.core.DateUtils
import com.example.data.DifficultyLevel
import com.example.data.PriorityLevel
import com.example.data.StudyTask
import com.example.data.StudyWindow
import com.example.data.TaskStatus
import com.example.data.TaskType
import com.example.data.UserProfile

data class ProposedSlot(
    val task: StudyTask,
    val scheduledDate: String,
    val startMinutes: Int,
    val durationMinutes: Int,
    val reason: String
)

object SmartSchedulerEngine {
    private const val BREAK_BUFFER_MINUTES = 10
    private const val MAX_SINGLE_BLOCK_MINUTES = 90
    private const val DAY_HARD_END_MINUTES = 22 * 60 + 30 // 10:30 PM

    /**
     * Generates a realistic, non-overloaded study schedule considering:
     * - School / busy hours
     * - Preferred study window
     * - Daily goal cap (never schedules absurd marathons)
     * - Task priority, difficulty, exam urgency, and due date
     * - Short recovery breaks between blocks
     */
    fun generateSchedule(
        profile: UserProfile,
        tasks: List<StudyTask>,
        horizonDays: Int = 5
    ): List<ProposedSlot> {
        val pending = tasks
            .filter {
                val st = TaskStatus.safeParse(it.status)
                st == TaskStatus.PENDING || st == TaskStatus.MISSED
            }
            .sortedWith(
                compareByDescending<StudyTask> { urgencyScore(it) }
                    .thenBy { it.dueDate.ifBlank { "9999-12-31" } }
            )

        if (pending.isEmpty()) return emptyList()

        val preferred = StudyWindow.safeParse(profile.preferredStudyWindow)
        val dailyCapMinutes = (profile.dailyGoalMinutes.toInt().coerceIn(45, 360) + 30)
            .coerceAtMost(360)
        val schoolStart = profile.schoolStartHour.toInt().coerceIn(0, 23) * 60
        val schoolEnd = profile.schoolEndHour.toInt().coerceIn(0, 23) * 60

        val dayKeys = (0 until horizonDays).map { DateUtils.offsetDateKey(it) }
        val dayUsedMinutes = dayKeys.associateWith { 0 }.toMutableMap()
        val dayCursorMinutes = dayKeys.associateWith {
            computeFirstFreeSlot(preferred, schoolStart, schoolEnd)
        }.toMutableMap()

        val proposals = mutableListOf<ProposedSlot>()
        for (task in pending) {
            val blockDuration = task.estimatedMinutes.toInt().coerceIn(15, MAX_SINGLE_BLOCK_MINUTES)
            var assigned = false

            for (dayKey in dayKeys) {
                val used = dayUsedMinutes[dayKey] ?: 0
                val cursor = dayCursorMinutes[dayKey] ?: (17 * 60)
                if (used + blockDuration > dailyCapMinutes) continue
                if (cursor + blockDuration > DAY_HARD_END_MINUTES) continue

                val adjustedStart = avoidSchoolHours(cursor, blockDuration, schoolStart, schoolEnd)
                if (adjustedStart + blockDuration > DAY_HARD_END_MINUTES) continue

                val reason = buildReason(task, dayKey, used == 0)
                proposals.add(
                    ProposedSlot(
                        task = task,
                        scheduledDate = dayKey,
                        startMinutes = adjustedStart,
                        durationMinutes = blockDuration,
                        reason = reason
                    )
                )
                dayUsedMinutes[dayKey] = used + blockDuration
                dayCursorMinutes[dayKey] = adjustedStart + blockDuration + BREAK_BUFFER_MINUTES
                assigned = true
                break
            }

            // If all days are full, leave task unscheduled rather than creating an unhealthy overload
            if (!assigned) continue
        }

        return proposals
    }

    /**
     * Builds quick reschedule suggestions for missed or overdue pending tasks.
     */
    fun suggestRescheduleForMissed(
        profile: UserProfile,
        tasks: List<StudyTask>
    ): List<ProposedSlot> {
        val today = DateUtils.todayKey()
        val missedOrOverdue = tasks.filter {
            val status = TaskStatus.safeParse(it.status)
            status == TaskStatus.MISSED || (status == TaskStatus.PENDING && it.scheduledDate.isNotBlank() && it.scheduledDate < today)
        }
        if (missedOrOverdue.isEmpty()) return emptyList()
        return generateSchedule(profile, missedOrOverdue, horizonDays = 3)
    }

    private fun urgencyScore(task: StudyTask): Int {
        val priority = PriorityLevel.safeParse(task.priority).weight * 20
        val difficulty = DifficultyLevel.safeParse(task.difficulty).weight * 5
        val typeBonus = when (TaskType.safeParse(task.taskType)) {
            TaskType.EXAM -> 30
            TaskType.ASSIGNMENT -> 15
            TaskType.TASK -> 5
        }
        val missedBonus = if (TaskStatus.safeParse(task.status) == TaskStatus.MISSED) 25 else 0
        val dueUrgency = when {
            task.dueDate.isBlank() -> 0
            task.dueDate <= DateUtils.todayKey() -> 35
            task.dueDate <= DateUtils.offsetDateKey(2) -> 20
            task.dueDate <= DateUtils.offsetDateKey(5) -> 10
            else -> 0
        }
        return priority + difficulty + typeBonus + missedBonus + dueUrgency
    }

    private fun computeFirstFreeSlot(window: StudyWindow, schoolStart: Int, schoolEnd: Int): Int {
        val base = when (window) {
            StudyWindow.MORNING -> 6 * 60 + 30
            StudyWindow.AFTERNOON -> 14 * 60
            StudyWindow.EVENING -> 17 * 60
            StudyWindow.FLEXIBLE -> 9 * 60
        }
        return avoidSchoolHours(base, 30, schoolStart, schoolEnd)
    }

    private fun avoidSchoolHours(start: Int, duration: Int, schoolStart: Int, schoolEnd: Int): Int {
        if (schoolEnd <= schoolStart) return start
        val end = start + duration
        val overlaps = start < schoolEnd && end > schoolStart
        return if (overlaps) schoolEnd + 30 else start
    }

    private fun buildReason(task: StudyTask, dayKey: String, firstOfDay: Boolean): String {
        val today = DateUtils.todayKey()
        return when {
            TaskStatus.safeParse(task.status) == TaskStatus.MISSED -> "Rescheduled missed block"
            TaskType.safeParse(task.taskType) == TaskType.EXAM -> "Exam prep priority"
            task.dueDate.isNotBlank() && task.dueDate <= today -> "Due today"
            firstOfDay && PriorityLevel.safeParse(task.priority) == PriorityLevel.HIGH -> "High priority · fresh energy"
            else -> "Balanced daily load"
        }
    }
}
