package com.astraedus.nudge.ui.nuke

import com.astraedus.nudge.domain.nuke.NukeTimer
import com.astraedus.nudge.testing.en
import com.astraedus.nudge.testing.uk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** L1: every line the Nuke timer (#184) shows. */
class NukeTimerCopyTest {

    private val minute = 60_000L

    @Test
    fun `time left rounds up, so it never says 0 while time is left`() {
        assertEquals("1 min", NukeTimerCopy.timeLeft(1).en())
        assertEquals("1 min", NukeTimerCopy.timeLeft(minute).en())
        assertEquals("2 min", NukeTimerCopy.timeLeft(minute + 1).en())
        assertEquals("24 min", NukeTimerCopy.timeLeft(23 * minute + 30_000).en())
        assertEquals("1 h", NukeTimerCopy.timeLeft(60 * minute).en())
        assertEquals("1 h 5 min", NukeTimerCopy.timeLeft(65 * minute).en())
        assertEquals("2 h", NukeTimerCopy.timeLeft(120 * minute).en())
    }

    /** #198: a long lock reads in hours, and in days past 24 hours, rounded up to the hour. */
    @Test
    fun `time left for a long lock reads in hours, then days`() {
        val hour = 60 * minute
        val day = 24 * hour
        assertEquals("11 h 40 min", NukeTimerCopy.timeLeft(11 * hour + 40 * minute).en())
        assertEquals("16 h", NukeTimerCopy.timeLeft(16 * hour).en())
        assertEquals("24 h", NukeTimerCopy.timeLeft(day).en())
        assertEquals("rounds up to the hour past a day", "1 day 1 h", NukeTimerCopy.timeLeft(day + 1).en())
        assertEquals("1 day 1 h", NukeTimerCopy.timeLeft(day + hour).en())
        assertEquals("2 days", NukeTimerCopy.timeLeft(2 * day).en())
        assertEquals("2 days 3 h", NukeTimerCopy.timeLeft(2 * day + 2 * hour + 40 * minute).en())
        assertEquals("never says 3 days while a minute is left over", "3 days", NukeTimerCopy.timeLeft(2 * day + 23 * hour + 1).en())
        assertEquals("7 days", NukeTimerCopy.timeLeft(7 * day).en())
    }

    @Test
    fun `the status line and the refusal read in days for a long lock`() {
        val hour = 60 * minute
        val day = 24 * hour
        assertEquals("Code locked \u00b7 11 h 40 min left", NukeTimerCopy.statusLine(11 * hour + 40 * minute)!!.en())
        assertEquals("Code locked \u00b7 2 days 3 h left", NukeTimerCopy.statusLine(2 * day + 3 * hour)!!.en())
        assertEquals("Your code is locked for 1 day 3 h more. Scan again after that.", NukeTimerCopy.refusal(day + 3 * hour).en())
        assertEquals("Your code is locked for 2 more days. Scan again after that.", NukeTimerCopy.refusal(2 * day).en())
        assertEquals("Your code is locked for 7 more days. Scan again after that.", NukeTimerCopy.refusal(7 * day).en())
        assertEquals("Your code is locked for 24 more hours. Scan again after that.", NukeTimerCopy.refusal(day).en())
        assertEquals("Your code is locked for 11 h 40 min more. Scan again after that.", NukeTimerCopy.refusal(11 * hour + 40 * minute).en())
    }

    @Test
    fun `a custom choice has its own exact label`() {
        val labels = mapOf(
            NukeTimer.MIN_CHOICE_MINUTES to "1 min",
            17 to "17 min",
            90 to "1 h 30 min",
            12 * 60 to "12 hours",
            16 * 60 to "16 hours",
            24 * 60 to "24 hours",
            24 * 60 + 5 to "1 day 5 min",
            36 * 60 to "1 day 12 h",
            25 * 60 + 5 to "1 day 1 h 5 min",
            2 * 24 * 60 to "2 days",
            NukeTimer.MAX_CHOICE_MINUTES to "7 days"
        )
        labels.forEach { (minutes, label) -> assertEquals("$minutes min", label, NukeTimerCopy.choiceLabel(minutes).en()) }
    }

    @Test
    fun `the refusal says the code is locked, for how long, and what to do`() {
        assertEquals(
            "Your code is locked for 15 more min. Scan again after that.",
            NukeTimerCopy.refusal(15 * minute).en()
        )
        assertEquals("Your code is locked for 1 more hour. Scan again after that.", NukeTimerCopy.refusal(60 * minute).en())
        assertEquals("Your code is locked for 2 more hours. Scan again after that.", NukeTimerCopy.refusal(120 * minute).en())
        assertEquals("Your code is locked for 1 h 5 min more. Scan again after that.", NukeTimerCopy.refusal(65 * minute).en())
        assertEquals("rounds up", "Your code is locked for 1 more min. Scan again after that.", NukeTimerCopy.refusal(1).en())
    }

    @Test
    fun `the status line counts down while the code is locked, and is gone once it runs out`() {
        assertNull(NukeTimerCopy.statusLine(null))
        assertEquals("Code locked \u00b7 15 min left", NukeTimerCopy.statusLine(15 * minute)!!.en())
        assertEquals("Code locked \u00b7 1 h 5 min left", NukeTimerCopy.statusLine(65 * minute)!!.en())
        // Round 1: no "Timer done". A run-out lock leaves the plain ON card.
        assertNull(NukeTimerCopy.statusLine(0))
        assertNull(NukeTimerCopy.statusLine(-1))
    }

    @Test
    fun `no line calls it a timer, since it locks the code and never ends Nuke`() {
        val lines = listOf(
            NukeTimerCopy.PICKER_LABEL,
            NukeTimerCopy.refusal(15 * minute),
            NukeTimerCopy.statusLine(15 * minute)!!,
            NukeTimerCopy.CUSTOM_LABEL,
            NukeCustomDuration.BOUND_TEXT,
            NukeTimerCopy.statusLine(3 * 24 * 60 * minute)!!,
            NukeTimerCopy.refusal(3 * 24 * 60 * minute)
        ) + NukeTimer.CHOICES_MINUTES.map(NukeTimerCopy::choiceLabel)
        lines.forEach { line -> assertFalse(line.en(), line.en().contains("timer", ignoreCase = true)) }
        assertEquals("Lock code for", NukeTimerCopy.PICKER_LABEL.en())
    }

    @Test
    fun `every picker choice has its own plain label`() {
        assertEquals(
            listOf("None", "15 min", "30 min", "45 min", "1 hour", "2 hours"),
            NukeTimer.CHOICES_MINUTES.map { NukeTimerCopy.choiceLabel(it).en() }
        )
    }

    @Test
    fun `Ukrainian counts days in the right plural form`() {
        val hour = 60 * minute
        val day = 24 * hour
        assertEquals("2 дні 3 год", NukeTimerCopy.timeLeft(2 * day + 3 * hour).uk())
        assertEquals("5 днів", NukeTimerCopy.timeLeft(5 * day).uk())
        assertEquals("Код заблоковано · ще 3 дні", NukeTimerCopy.statusLine(3 * day)!!.uk())
        assertEquals("Код заблоковано ще на 1 день 3 год. Скануйте ще раз, коли цей час мине.", NukeTimerCopy.refusal(day + 3 * hour).uk())
        assertEquals("Код заблоковано ще на 7 днів. Скануйте ще раз, коли цей час мине.", NukeTimerCopy.refusal(7 * day).uk())
        assertEquals("1 день 12 год", NukeTimerCopy.choiceLabel(36 * 60).uk())
        assertEquals("До 7 днів", NukeCustomDuration.BOUND_TEXT.uk())
    }

    @Test
    fun `Ukrainian counts hours in the right plural form and keeps the numbers`() {
        assertEquals("Код заблоковано ще на 15 хв. Скануйте ще раз, коли цей час мине.", NukeTimerCopy.refusal(15 * minute).uk())
        assertEquals("Код заблоковано ще на 1 годину. Скануйте ще раз, коли цей час мине.", NukeTimerCopy.refusal(60 * minute).uk())
        assertEquals("Код заблоковано ще на 2 години. Скануйте ще раз, коли цей час мине.", NukeTimerCopy.refusal(120 * minute).uk())
        assertEquals("Код заблоковано ще на 1 год 5 хв. Скануйте ще раз, коли цей час мине.", NukeTimerCopy.refusal(65 * minute).uk())
        assertEquals("Код заблоковано · ще 1 год 5 хв", NukeTimerCopy.statusLine(65 * minute)!!.uk())
        assertEquals(
            listOf("Без блокування", "15 хв", "30 хв", "45 хв", "1 година", "2 години"),
            NukeTimer.CHOICES_MINUTES.map { NukeTimerCopy.choiceLabel(it).uk() }
        )
    }
}
