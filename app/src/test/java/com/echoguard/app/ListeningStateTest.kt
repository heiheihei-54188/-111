package com.echoguard.app

import com.echoguard.app.core.domain.AlertEvent
import com.echoguard.app.core.domain.MatchLevel
import com.echoguard.app.core.domain.TaskCategory
import com.echoguard.app.core.domain.WatchTask
import com.echoguard.app.state.EchoGuardRepository.ScenarioControlState
import com.echoguard.app.ui.screens.formatDeadline
import com.echoguard.app.ui.screens.listeningTargets
import com.echoguard.app.ui.screens.playbackRemainingMs
import com.echoguard.app.ui.screens.remainingMinutesForEditor
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningStateTest {
    private val number = WatchTask("n", "A38", TaskCategory.QUEUE_NUMBER, expiresAtMs = 2000)
    private val name = WatchTask("p", "小明", TaskCategory.PERSONAL_NAME, expiresAtMs = null)

    @Test fun hidesPausedAndExpiredTargets() {
        val targets = listeningTargets(listOf(number, name.copy(isActive = false)),
            ScenarioControlState(enablePersonalName = false), 2000)
        assertEquals(emptyList<WatchTask>(), targets.active)
        assertEquals(emptyList<WatchTask>(), targets.blocked)
    }

    @Test fun disabledCategoriesAreNotAdvertisedAsListening() {
        val gate = number.copy(id = "g", keyword = "12B", category = TaskCategory.STATION_GATE)
        val custom = name.copy(id = "c", category = TaskCategory.CUSTOM)
        val targets = listeningTargets(listOf(number, name, gate, custom),
            ScenarioControlState(enableQueueAndStation = false), 1000)
        assertEquals(listOf(name, custom), targets.active)
        assertEquals(listOf(number, gate), targets.blocked)
    }

    @Test fun keepsReviewOnlyTargetsAndRespectsNameSwitch() {
        val review = number.copy(manualReviewOnly = true)
        val targets = listeningTargets(listOf(name, review), ScenarioControlState(enablePersonalName = false), 1000)
        assertEquals(listOf(review), targets.active)
        assertEquals(listOf(name), targets.blocked)
    }

    @Test fun audioExpiresOrMayBeEvictedEarly() {
        val event = AlertEvent("e", "A38", "n", "A38", "A38", 1f, MatchLevel.HIGH_CONFIDENCE, timestampMs = 1000)
        assertEquals(15000L, event.playbackRemainingMs(900))
        assertEquals(1L, event.playbackRemainingMs(15999))
        assertEquals(0L, event.playbackRemainingMs(16000))
        assertEquals(0L, event.copy(hasCachedAudio = false).playbackRemainingMs(1500))
    }

    @Test fun showsNextDayWhenTaskSpansMidnight() {
        val zone = ZoneId.of("Asia/Shanghai")
        val date = LocalDate.of(2026, 12, 31)
        val midnight = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        assertEquals("23:59 结束", formatDeadline(midnight - 1L, zone, date))
        assertEquals("明天 00:00 结束", formatDeadline(midnight, zone, date))
    }

    @Test fun editingNeverRoundsTheLastMinuteDownToZero() {
        assertEquals(1, remainingMinutesForEditor(1100L, 1000L))
        assertEquals(60, remainingMinutesForEditor(3600000L, 3000L))
        assertEquals(1440, remainingMinutesForEditor(86400000L, 0L))
    }
}
