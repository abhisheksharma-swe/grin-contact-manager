package com.grin.contactmanager.domain.model

object AdminStats {
    private const val DAY_MILLIS = 24L * 60 * 60 * 1000

    /**
     * Running total at the end of each of [points] equal slices of the last [days] days. Items with
     * an unknown time (0) count as having always existed.
     */
    fun cumulative(times: List<Long>, days: Int, now: Long, points: Int = 7): List<Int> {
        val start = now - days * DAY_MILLIS
        val step = (now - start).toDouble() / points
        return (1..points).map { slice ->
            val end = if (slice == points) now else start + (step * slice).toLong()
            times.count { it <= end }
        }
    }

    fun countSince(times: List<Long>, days: Int, now: Long): Int = times.count { it > now - days * DAY_MILLIS }

    fun successRate(events: List<SyncEvent>): Int? =
        if (events.isEmpty()) null else events.count { it.success } * 100 / events.size
}
