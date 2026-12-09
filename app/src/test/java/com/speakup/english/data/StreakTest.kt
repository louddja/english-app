package com.speakup.english.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakTest {
    private val today = LocalDate.of(2026, 12, 9)

    @Test
    fun `aucune activite`() {
        assertEquals(0, ProgressStore.computeStreak(emptySet(), today))
    }

    @Test
    fun `serie qui inclut aujourd'hui`() {
        val days = setOf(today, today.minusDays(1), today.minusDays(2), today.minusDays(4))
        assertEquals(3, ProgressStore.computeStreak(days, today))
    }

    @Test
    fun `serie encore active si derniere lecon hier`() {
        assertEquals(2, ProgressStore.computeStreak(setOf(today.minusDays(1), today.minusDays(2)), today))
    }

    @Test
    fun `serie cassee`() {
        assertEquals(0, ProgressStore.computeStreak(setOf(today.minusDays(2)), today))
    }
}
