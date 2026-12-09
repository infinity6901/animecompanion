package com.infinity.animecompanion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryStatsTest {
    private fun e(id: Int, status: String, progress: Int, total: Int?, score: Int) =
        ListEntry(animeId = id, title = "T$id", status = status, progress = progress, totalEpisodes = total, score = score)

    @Test
    fun computesTotalsRemainingAndScores() {
        val s = StatsCalculator.compute(
            listOf(
                e(1, "WATCHING", 3, 12, 8),
                e(2, "PLANNING", 0, 24, 0),
                e(3, "COMPLETED", 12, 12, 10),
                e(4, "DROPPED", 2, null, 5)
            )
        )
        assertEquals(4, s.total)
        assertEquals(mapOf("WATCHING" to 1, "PLANNING" to 1, "COMPLETED" to 1, "ON_HOLD" to 0, "DROPPED" to 1), s.byStatus)
        assertEquals(17, s.episodesWatched)
        assertEquals(17L * StatsCalculator.MINUTES_PER_EPISODE, s.watchMinutes)
        // Only Watching and Planning count: (12 - 3) + (24 - 0)
        assertEquals(33, s.remainingEpisodes)
        assertEquals(33L * StatsCalculator.MINUTES_PER_EPISODE, s.remainingMinutes)
        assertEquals(23.0 / 3.0, s.averageScore!!, 0.0001)
        assertEquals(1, s.scoreHistogram[8])
        assertEquals(1, s.scoreHistogram[10])
        assertEquals(1, s.scoreHistogram[5])
        assertEquals(0, s.scoreHistogram[0])
    }

    @Test
    fun emptyListGivesZerosAndNoAverage() {
        val s = StatsCalculator.compute(emptyList())
        assertEquals(0, s.total)
        assertEquals(StatsCalculator.STATUS_ORDER.toSet(), s.byStatus.keys)
        assertEquals(0, s.episodesWatched)
        assertEquals(0, s.remainingEpisodes)
        assertNull(s.averageScore)
    }

    @Test
    fun remainingNeverGoesNegative() {
        val s = StatsCalculator.compute(listOf(e(1, "WATCHING", 30, 12, 0)))
        assertEquals(0, s.remainingEpisodes)
        assertNull(s.averageScore) // score 0 means unrated
    }

    @Test
    fun formatsDurations() {
        assertEquals("0m", StatsCalculator.formatDuration(0))
        assertEquals("45m", StatsCalculator.formatDuration(45))
        assertEquals("5h 20m", StatsCalculator.formatDuration(320))
        assertEquals("3d 4h", StatsCalculator.formatDuration(3L * 24 * 60 + 4 * 60))
    }
}
