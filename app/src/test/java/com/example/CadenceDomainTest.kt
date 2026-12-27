package com.example

import com.example.core.DateUtils
import com.example.data.DifficultyLevel
import com.example.data.PriorityLevel
import com.example.data.StudyTask
import com.example.data.StudyWindow
import com.example.data.TaskStatus
import com.example.data.TaskType
import com.example.data.UserProfile
import com.example.domain.GamificationEngine
import com.example.domain.SmartSchedulerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CadenceDomainTest {

    @Test
    fun `smart scheduler avoids school hours and prioritizes exams`() {
        val profile = UserProfile(
            dailyGoalMinutes = 120L,
            schoolStartHour = 8L,
            schoolEndHour = 15L,
            preferredStudyWindow = StudyWindow.MORNING.name
        )
        val tasks = listOf(
            StudyTask(
                id = "t1",
                title = "Routine notes",
                taskType = TaskType.TASK.name,
                priority = PriorityLevel.LOW.name,
                difficulty = DifficultyLevel.EASY.name,
                estimatedMinutes = 30L,
                status = TaskStatus.PENDING.name
            ),
            StudyTask(
                id = "t2",
                title = "Calculus midterm prep",
                taskType = TaskType.EXAM.name,
                priority = PriorityLevel.HIGH.name,
                difficulty = DifficultyLevel.HARD.name,
                estimatedMinutes = 60L,
                dueDate = DateUtils.offsetDateKey(1),
                status = TaskStatus.PENDING.name
            )
        )
        val slots = SmartSchedulerEngine.generateSchedule(profile, tasks, horizonDays = 3)
        assertEquals(2, slots.size)
        assertEquals("t2", slots.first().task.id)
        slots.forEach { slot ->
            val end = slot.startMinutes + slot.durationMinutes
            val overlapsSchool = slot.startMinutes < 15 * 60 && end > 8 * 60
            assertTrue("Slot should not overlap school hours: $slot", !overlapsSchool)
        }
    }

    @Test
    fun `gamification enforces healthy daily XP cap and uses streak freeze`() {
        val profile = UserProfile(
            xpTotal = 100L,
            level = 1L,
            currentStreak = 4L,
            longestStreak = 4L,
            streakFreezesAvailable = 2L,
            lastActiveDate = DateUtils.offsetDateKey(-2)
        )
        val result = GamificationEngine.computeFocusReward(
            profile = profile,
            minutesFocused = 60,
            xpAlreadyEarnedToday = GamificationEngine.DAILY_HEALTHY_XP_CAP - 20
        )
        assertEquals(20, result.grantedXp)
        assertTrue(result.capped)
        assertEquals(1L, result.freezesUsed)
        assertEquals(1L, result.remainingFreezes)
        assertEquals(5L, result.newStreak)
    }

    @Test
    fun `generateStampCode formats year and four-digit suffix`() {
        val code = DateUtils.generateStampCode("2026-12-23", seed = 42)
        assertTrue("Expected CD-YYYY-XXXX format, got $code", code.matches(Regex("^CD-2026-\\d{4}$")))
        val negativeSeedCode = DateUtils.generateStampCode("2026-01-05", seed = -5)
        assertTrue("Expected CD-YYYY-XXXX format, got $negativeSeedCode", negativeSeedCode.matches(Regex("^CD-2026-\\d{4}$")))
    }

    @Test
    fun `monthCalendarGrid returns valid week rows and ISO weekday mapping`() {
        val grid = DateUtils.monthCalendarGrid(0)
        assertTrue("Grid should be 5 or 6 full weeks", grid.size == 35 || grid.size == 42)
        assertEquals(0, grid.size % 7)
        assertEquals(1, grid.count { it.isToday })
        // 2026-12-23 is a Wednesday -> ISO 3
        assertEquals(3L, DateUtils.isoDayOfWeek("2026-12-23"))
        // 2026-12-21 is a Monday -> ISO 1
        assertEquals(1L, DateUtils.isoDayOfWeek("2026-12-21"))
        // 2026-12-27 is a Sunday -> ISO 7
        assertEquals(7L, DateUtils.isoDayOfWeek("2026-12-27"))
    }

    @Test
    fun `default activity categories include expected base entries`() {
        val base = com.example.data.DefaultActivityCategories.BASE
        assertTrue(base.isNotEmpty())
        assertTrue(base.contains("Study"))
        assertTrue(base.contains("Work"))
        assertTrue(base.contains("Reading"))
        assertTrue(base.contains("Other"))
    }
}
