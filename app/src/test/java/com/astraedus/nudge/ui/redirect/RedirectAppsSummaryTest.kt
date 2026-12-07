package com.astraedus.nudge.ui.redirect

import com.astraedus.nudge.testing.en
import com.astraedus.nudge.testing.uk
import com.astraedus.nudge.domain.redirect.RedirectAppPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the Settings "Redirect apps" row says is chosen (#197): one line, no description. */
class RedirectAppsSummaryTest {

    @Test
    fun `none, one name, or the first name and how many more`() {
        assertEquals("None", redirectAppsSummary(emptyList()).en())
        assertEquals("Wikipedia", redirectAppsSummary(listOf("Wikipedia")).en())
        assertEquals("Wikipedia +1", redirectAppsSummary(listOf("Wikipedia", "Tasks")).en())
    }

    @Test
    fun `Ukrainian says none in its own words`() {
        assertEquals("Немає", redirectAppsSummary(emptyList()).uk())
        assertEquals("Wikipedia +1", redirectAppsSummary(listOf("Wikipedia", "Tasks")).uk())
    }

    @Test
    fun `a full list counts every app after the first`() {
        val names = (1..RedirectAppPolicy.MAX_APPS).map { "App $it" }
        assertEquals("App 1 +${RedirectAppPolicy.MAX_APPS - 1}", redirectAppsSummary(names).en())
    }
}
