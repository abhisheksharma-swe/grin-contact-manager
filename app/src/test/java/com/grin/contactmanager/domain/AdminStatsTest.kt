package com.grin.contactmanager.domain

import com.grin.contactmanager.domain.model.AdminStats
import com.grin.contactmanager.domain.model.SyncEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdminStatsTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 100 * day

    @Test
    fun cumulativeCountsUpToTheEndOfEachSlice() {
        val times = listOf(now - 30 * day, now - 6 * day, now - 3 * day, now)
        assertEquals(listOf(2, 2, 2, 3, 3, 3, 4), AdminStats.cumulative(times, days = 7, now = now))
    }

    @Test
    fun cumulativeOfNothingIsFlat() {
        assertEquals(List(7) { 0 }, AdminStats.cumulative(emptyList(), 30, now))
    }

    @Test
    fun countSinceExcludesOlderItems() {
        val times = listOf(now - 40 * day, now - 10 * day, now - day)
        assertEquals(1, AdminStats.countSince(times, 7, now))
        assertEquals(2, AdminStats.countSince(times, 30, now))
        assertEquals(3, AdminStats.countSince(times, 90, now))
    }

    @Test
    fun successRate() {
        fun event(ok: Boolean) = SyncEvent("x", "u", ok, 1, now)
        assertEquals(75, AdminStats.successRate(listOf(event(true), event(true), event(true), event(false))))
        assertNull(AdminStats.successRate(emptyList()))
    }
}
