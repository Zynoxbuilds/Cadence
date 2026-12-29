package com.example

import com.example.data.AppBlocklist
import com.example.data.StudySchedule
import com.example.data.StudyTask
import com.example.data.TaskStatus
import com.example.domain.AlertActionType
import com.example.domain.AlertRecord
import com.example.domain.DeliveryDecision
import com.example.domain.NotificationCategory
import com.example.domain.NotificationPolicyEngine
import com.example.domain.NotificationPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class NotificationPolicyEngineTest {

    @Test
    fun quietHoursWrapAcrossMidnightProperly() {
        // Default 22:00 (1320) -> 07:00 (420)
        assertTrue(NotificationPolicyEngine.isInQuietHours(22 * 60, 22 * 60, 7 * 60, enabled = true))
        assertTrue(NotificationPolicyEngine.isInQuietHours(23 * 60 + 30, 22 * 60, 7 * 60, enabled = true))
        assertTrue(NotificationPolicyEngine.isInQuietHours(0, 22 * 60, 7 * 60, enabled = true))
        assertTrue(NotificationPolicyEngine.isInQuietHours(6 * 60 + 59, 22 * 60, 7 * 60, enabled = true))
        assertFalse(NotificationPolicyEngine.isInQuietHours(7 * 60, 22 * 60, 7 * 60, enabled = true))
        assertFalse(NotificationPolicyEngine.isInQuietHours(14 * 60, 22 * 60, 7 * 60, enabled = true))
        assertFalse(NotificationPolicyEngine.isInQuietHours(23 * 60, 22 * 60, 7 * 60, enabled = false))
    }

    @Test
    fun evaluateDeliveryEnforcesMasterCategoryQuietCapAndFocusSuppression() {
        val base = NotificationPreferences(
            dailyCap = 3,
            sentTodayCount = 0,
            sentTodayDateKey = "2026-12-28"
        )

        // Master off suppresses even timer bypass
        assertEquals(
            DeliveryDecision.SUPPRESSED_MASTER_OFF,
            NotificationPolicyEngine.evaluateDelivery(
                prefs = base.copy(masterEnabled = false),
                category = NotificationCategory.FOCUS,
                todayKey = "2026-12-28",
                minuteOfDay = 12 * 60,
                isFocusSessionActive = false,
                bypassQuietAndCap = true
            )
        )

        // Quiet hours suppresses proactive nudges but allows timer completion bypass
        assertEquals(
            DeliveryDecision.SUPPRESSED_QUIET_HOURS,
            NotificationPolicyEngine.evaluateDelivery(
                prefs = base,
                category = NotificationCategory.TASKS_SCHEDULES,
                todayKey = "2026-12-28",
                minuteOfDay = 23 * 60,
                isFocusSessionActive = false
            )
        )
        assertEquals(
            DeliveryDecision.ALLOW,
            NotificationPolicyEngine.evaluateDelivery(
                prefs = base,
                category = NotificationCategory.FOCUS,
                todayKey = "2026-12-28",
                minuteOfDay = 23 * 60,
                isFocusSessionActive = false,
                bypassQuietAndCap = true
            )
        )

        // Active focus suppresses non-focus nudges
        assertEquals(
            DeliveryDecision.SUPPRESSED_ACTIVE_FOCUS,
            NotificationPolicyEngine.evaluateDelivery(
                prefs = base,
                category = NotificationCategory.SHIELD_LIMITS,
                todayKey = "2026-12-28",
                minuteOfDay = 14 * 60,
                isFocusSessionActive = true
            )
        )

        // Daily cap suppresses once reached, resets next day
        val capped = base.copy(sentTodayCount = 3, sentTodayDateKey = "2026-12-28")
        assertEquals(
            DeliveryDecision.SUPPRESSED_DAILY_CAP,
            NotificationPolicyEngine.evaluateDelivery(
                prefs = capped,
                category = NotificationCategory.STREAK_WILLPOWER,
                todayKey = "2026-12-28",
                minuteOfDay = 16 * 60,
                isFocusSessionActive = false
            )
        )
        assertEquals(
            DeliveryDecision.ALLOW,
            NotificationPolicyEngine.evaluateDelivery(
                prefs = capped,
                category = NotificationCategory.STREAK_WILLPOWER,
                todayKey = "2026-12-29",
                minuteOfDay = 16 * 60,
                isFocusSessionActive = false
            )
        )
    }

    @Test
    fun appQuotaWarningsTriggerOncePerTierAt80And100Percent() {
        val list = AppBlocklist(
            id = "social_1",
            name = "Social",
            packageNames = listOf("com.ig", "com.tt"),
            dailyLimitMinutes = 60L,
            active = true
        )

        // Below 80% -> none
        assertTrue(
            NotificationPolicyEngine.evaluateAppQuotaWarnings(
                blocklists = listOf(list),
                usageMinutesByPkg = mapOf("com.ig" to 30, "com.tt" to 10),
                todayKey = "2026-12-28",
                existingDedupKeys = emptySet()
            ).isEmpty()
        )

        // 80% -> one warning
        val warn80 = NotificationPolicyEngine.evaluateAppQuotaWarnings(
            blocklists = listOf(list),
            usageMinutesByPkg = mapOf("com.ig" to 35, "com.tt" to 15),
            todayKey = "2026-12-28",
            existingDedupKeys = emptySet()
        )
        assertEquals(1, warn80.size)
        assertFalse(warn80.first().isReached)

        // Duplicate 80% suppressed
        assertTrue(
            NotificationPolicyEngine.evaluateAppQuotaWarnings(
                blocklists = listOf(list),
                usageMinutesByPkg = mapOf("com.ig" to 35, "com.tt" to 15),
                todayKey = "2026-12-28",
                existingDedupKeys = setOf(warn80.first().dedupKey)
            ).isEmpty()
        )

        // 100% -> reached alert fires even after 80% was already sent
        val reached = NotificationPolicyEngine.evaluateAppQuotaWarnings(
            blocklists = listOf(list),
            usageMinutesByPkg = mapOf("com.ig" to 40, "com.tt" to 25),
            todayKey = "2026-12-28",
            existingDedupKeys = setOf(warn80.first().dedupKey)
        )
        assertEquals(1, reached.size)
        assertTrue(reached.first().isReached)
    }

    @Test
    fun streakProtectionRespectsThresholdAndActiveStreak() {
        assertTrue(
            NotificationPolicyEngine.shouldSendStreakProtection(
                currentStreakDays = 4,
                todayFocusedMinutes = 5,
                qualifyingThresholdMinutes = 10,
                alreadySentToday = false
            )
        )
        assertFalse(
            NotificationPolicyEngine.shouldSendStreakProtection(
                currentStreakDays = 4,
                todayFocusedMinutes = 10,
                qualifyingThresholdMinutes = 10,
                alreadySentToday = false
            )
        )
        assertFalse(
            NotificationPolicyEngine.shouldSendStreakProtection(
                currentStreakDays = 0,
                todayFocusedMinutes = 0,
                qualifyingThresholdMinutes = 10,
                alreadySentToday = false
            )
        )
        assertFalse(
            NotificationPolicyEngine.shouldSendStreakProtection(
                currentStreakDays = 4,
                todayFocusedMinutes = 0,
                qualifyingThresholdMinutes = 10,
                alreadySentToday = true
            )
        )
    }

    @Test
    fun nextTaskOrScheduleReminderPicksEarliestFuturePendingItem() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMs = cal.timeInMillis
        val todayKey = "2026-12-28"
        val doneTask = StudyTask(
            id = "t_done",
            title = "Completed",
            scheduledDate = todayKey,
            scheduledStartMinutes = 10 * 60 + 15,
            status = TaskStatus.COMPLETED.name
        )
        val task = StudyTask(
            id = "t_math",
            title = "Calculus review",
            scheduledDate = todayKey,
            scheduledStartMinutes = 11 * 60,
            reminderMinutesBefore = 10,
            estimatedMinutes = 45,
            status = TaskStatus.PENDING.name
        )
        val sched = StudySchedule(
            id = "s_eve",
            title = "Evening deep work",
            daysOfWeek = listOf(1L),
            startMinutes = 18 * 60,
            durationMinutes = 60,
            enabled = true
        )

        val next = NotificationPolicyEngine.nextTaskOrScheduleReminder(
            tasks = listOf(doneTask, task),
            schedules = listOf(sched),
            nowEpochMs = nowMs,
            todayKey = todayKey,
            todayIsoDayOfWeek = 1
        )
        assertNotNull(next)
        assertEquals("Calculus review", next!!.title)
        assertEquals("t_math", next.taskId)

        // Past items return null
        val laterCal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 22)
        }
        val noneLeft = NotificationPolicyEngine.nextTaskOrScheduleReminder(
            tasks = listOf(task),
            schedules = listOf(sched),
            nowEpochMs = laterCal.timeInMillis,
            todayKey = todayKey,
            todayIsoDayOfWeek = 1
        )
        assertNull(noneLeft)
    }

    @Test
    fun alertHistoryIsBoundedAndPrependingLatestFirst() {
        var history = emptyList<AlertRecord>()
        for (i in 1..60) {
            history = NotificationPolicyEngine.appendAlert(
                history = history,
                record = AlertRecord(
                    id = "a_$i",
                    category = NotificationCategory.FOCUS,
                    title = "Alert $i",
                    body = "Body $i",
                    createdAtEpochMs = i.toLong(),
                    primaryAction = AlertActionType.OPEN_FOCUS
                )
            )
        }
        assertEquals(NotificationPolicyEngine.MAX_ALERT_HISTORY, history.size)
        assertEquals("a_60", history.first().id)
        assertEquals("a_11", history.last().id)
    }
}
