package com.astraedus.nudge.ui.nuke

import com.astraedus.nudge.R
import com.astraedus.nudge.domain.nuke.NukeTimer
import com.astraedus.nudge.domain.text.UiText

/**
 * Every string the Nuke timer (#184) shows, as pure functions returning [UiText] so the copy has a
 * JVM test and follows the user's language.
 *
 * The words say what the timer DOES: it locks the code, so the code can't end Nuke yet. Nuke itself
 * does not turn off when it runs out ("Timer" alone read that way on the device, round 1).
 *
 * A custom length (#198) runs up to [NukeTimer.MAX_CHOICE_MINUTES] (7 days), so every line reads
 * days past 24 hours: "Code locked · 2 days 3 h left". All arithmetic is Long.
 */
object NukeTimerCopy {

    /** The picker row's label in the off card, and the title of the custom entry. */
    val PICKER_LABEL: UiText = UiText.of(R.string.nuke_timer_picker_label)

    /** The picker's last item, which opens the hours-and-minutes entry (#198). */
    val CUSTOM_LABEL: UiText = UiText.of(R.string.nuke_timer_custom_label)

    /**
     * "24 min", "1 h 5 min", "11 h 40 min", and past a day "1 day", "2 days 3 h". Rounded UP, so it
     * never says "0 min" while time is left; past a day it rounds up to the hour.
     */
    fun timeLeft(ms: Long): UiText {
        val minutes = roundedUpMinutes(ms)
        if (minutes > MINUTES_PER_DAY) {
            val (days, hours) = daysAndHours(minutes)
            return if (hours == 0L) days(days) else UiText.Joined(listOf(days(days), hoursText(hours)), " ")
        }
        return hoursAndMinutes(minutes / 60, minutes % 60)
    }

    /** What a correct scan gets while the code is locked. */
    fun refusal(waitMs: Long): UiText {
        val minutes = roundedUpMinutes(waitMs)
        if (minutes > MINUTES_PER_DAY) {
            val (days, hours) = daysAndHours(minutes)
            return if (hours > 0) {
                UiText.plural(R.plurals.nuke_timer_refusal_days_hours, days.toInt(), days.toInt(), hours.toInt())
            } else {
                UiText.plural(R.plurals.nuke_timer_refusal_days, days.toInt())
            }
        }
        val hours = minutes / 60
        val rest = minutes % 60
        return when {
            hours == 0L -> UiText.of(R.string.nuke_timer_refusal_minutes, rest.toInt())
            rest == 0L -> UiText.plural(R.plurals.nuke_timer_refusal_hours, hours.toInt())
            else -> UiText.of(R.string.nuke_timer_refusal_hours_minutes, hours.toInt(), rest.toInt())
        }
    }

    /**
     * The status card's line under "Nuke is on" while the code is locked. Null with no timer AND once
     * it has run out: from then on the card is the plain ON card.
     */
    fun statusLine(leftMs: Long?): UiText? =
        if (leftMs == null || leftMs <= 0) null else UiText.of(R.string.nuke_timer_status, timeLeft(leftMs))

    /**
     * The picker's label for a length: a preset in [NukeTimer.CHOICES_MINUTES] or a custom one
     * (#198). Exact, never rounded: "None", "45 min", "1 hour", "12 hours", "1 h 30 min", and past a
     * day "2 days", "1 day 12 h", "1 day 1 h 5 min".
     */
    fun choiceLabel(minutes: Int): UiText {
        if (minutes <= 0) return UiText.of(R.string.nuke_timer_choice_none)
        val total = minutes.toLong()
        if (total > MINUTES_PER_DAY) {
            val days = total / MINUTES_PER_DAY
            val hours = total % MINUTES_PER_DAY / 60
            val rest = total % 60
            return UiText.Joined(
                buildList {
                    add(days(days))
                    if (hours > 0) add(hoursText(hours))
                    if (rest > 0) add(minutesText(rest))
                },
                " "
            )
        }
        val hours = total / 60
        val rest = total % 60
        return when {
            hours == 0L -> UiText.of(R.string.nuke_timer_choice_minutes, rest.toInt())
            rest == 0L -> UiText.plural(R.plurals.nuke_timer_choice_hours, hours.toInt())
            else -> UiText.of(R.string.nuke_timer_left_hours_minutes, hours.toInt(), rest.toInt())
        }
    }

    private const val MINUTES_PER_DAY = 24L * 60

    private fun days(days: Long): UiText = UiText.plural(R.plurals.nuke_timer_days, days.toInt())

    private fun hoursText(hours: Long): UiText = UiText.of(R.string.nuke_timer_left_hours, hours.toInt())

    private fun minutesText(minutes: Long): UiText = UiText.of(R.string.nuke_timer_left_minutes, minutes.toInt())

    private fun hoursAndMinutes(hours: Long, rest: Long): UiText = when {
        hours == 0L -> minutesText(rest)
        rest == 0L -> hoursText(hours)
        else -> UiText.of(R.string.nuke_timer_left_hours_minutes, hours.toInt(), rest.toInt())
    }

    /** Whole minutes, rounded up, at least 1. */
    private fun roundedUpMinutes(ms: Long): Long = ((ms.coerceAtLeast(0) + 59_999) / 60_000).coerceAtLeast(1)

    /** [minutes] rounded UP to the hour, as whole days and the hours left over. */
    private fun daysAndHours(minutes: Long): Pair<Long, Long> {
        val hours = (minutes + 59) / 60
        return hours / 24 to hours % 24
    }
}
