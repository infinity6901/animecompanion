package com.infinity.animecompanion

data class LibraryStats(
    val total: Int,
    /** Count per status key (WATCHING, PLANNING, COMPLETED, ON_HOLD, DROPPED), always all five keys. */
    val byStatus: Map<String, Int>,
    val episodesWatched: Int,
    /** An estimate: episodes watched times [StatsCalculator.MINUTES_PER_EPISODE]. */
    val watchMinutes: Long,
    /** Episodes left in Watching and Planning titles whose episode count is known. */
    val remainingEpisodes: Int,
    val remainingMinutes: Long,
    /** Mean of the user's own scores over scored entries; null when nothing is scored. */
    val averageScore: Double?,
    /** Index 1..10 holds how many entries got that score; index 0 is unused. */
    val scoreHistogram: List<Int>
)

object StatsCalculator {
    /** Typical runtime of one episode. The list has no per-title duration, so all time figures are estimates. */
    const val MINUTES_PER_EPISODE = 24

    val STATUS_ORDER = listOf("WATCHING", "PLANNING", "COMPLETED", "ON_HOLD", "DROPPED")

    fun compute(entries: List<ListEntry>): LibraryStats {
        val scored = entries.filter { it.score in 1..10 }
        val histogram = MutableList(11) { 0 }
        for (e in scored) histogram[e.score]++

        val remaining = entries
            .filter { (it.status == "WATCHING" || it.status == "PLANNING") && (it.totalEpisodes ?: 0) > 0 }
            .sumOf { ((it.totalEpisodes ?: 0) - it.progress).coerceAtLeast(0) }

        val episodes = entries.sumOf { it.progress.coerceAtLeast(0) }

        return LibraryStats(
            total = entries.size,
            byStatus = STATUS_ORDER.associateWith { s -> entries.count { it.status == s } },
            episodesWatched = episodes,
            watchMinutes = episodes.toLong() * MINUTES_PER_EPISODE,
            remainingEpisodes = remaining,
            remainingMinutes = remaining.toLong() * MINUTES_PER_EPISODE,
            averageScore = if (scored.isEmpty()) null else scored.sumOf { it.score }.toDouble() / scored.size,
            scoreHistogram = histogram
        )
    }

    /** "45m", "5h 20m" or "3d 4h". */
    fun formatDuration(minutes: Long): String {
        if (minutes <= 0) return "0m"
        val days = minutes / (60 * 24)
        val hours = (minutes % (60 * 24)) / 60
        val mins = minutes % 60
        return when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${mins}m"
            else -> "${mins}m"
        }
    }
}
