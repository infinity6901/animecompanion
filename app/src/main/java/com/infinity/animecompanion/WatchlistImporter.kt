package com.infinity.animecompanion

import android.content.Context

/**
 * Parses AniList/MAL-style plain text into local [ListEntry]s.
 *
 * Expected format (one entry per line):
 *   Title - Status - Progress/Total - Score
 *
 * Example:
 *   Attack on Titan - Watching - 25/25 - 10
 *   Naruto - Planning - 0/220 - 0
 *
 * Status values: Watching, Planning, Completed, On Hold, Dropped
 */
object WatchlistImporter {

    private val STATUS_MAP = mapOf(
        "WATCHING" to "WATCHING",
        "W" to "WATCHING",
        "PLANNING" to "PLANNING",
        "P" to "PLANNING",
        "COMPLETED" to "COMPLETED",
        "C" to "COMPLETED",
        "ON_HOLD" to "ON_HOLD",
        "HOLD" to "ON_HOLD",
        "H" to "ON_HOLD",
        "DROPPED" to "DROPPED",
        "D" to "DROPPED"
    )

    data class ImportResult(
        val imported: Int,
        val failed: Int,
        val entries: List<ListEntry>,
        val errors: List<String>
    )

    fun importText(context: Context, text: String): ImportResult {
        val lines = text.lineSequence()
        var imported = 0
        var failed = 0
        val entries = mutableListOf<ListEntry>()
        val errors = mutableListOf<String>()

        lines.forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.isBlank()) return@forEachIndexed

            try {
                val parts = line.split("-").map { it.trim() }
                if (parts.size < 2) {
                    failed++
                    errors.add("Line ${index + 1}: missing status separator '-'\n$line")
                    return@forEachIndexed
                }

                val title = parts[0]
                val statusRaw = parts[1]
                val status = STATUS_MAP[statusRaw.uppercase()] ?: "PLANNING"

                var progress = 0
                var total: Int? = null
                var score = 0

                if (parts.size >= 3) {
                    val progPart = parts[2].trim()
                    val slashIdx = progPart.indexOf('/')
                    if (slashIdx >= 0) {
                        progress = progPart.substring(0, slashIdx).toIntOrNull() ?: 0
                        total = progPart.substring(slashIdx + 1).toIntOrNull()
                    } else {
                        progress = progPart.toIntOrNull() ?: 0
                    }
                }

                if (parts.size >= 4) {
                    score = parts[3].trim().toIntOrNull()?.coerceIn(0, 10) ?: 0
                }

                entries.add(
                    ListEntry(
                        animeId = hashId(title),
                        title = title,
                        coverImage = "",
                        totalEpisodes = total,
                        status = status,
                        progress = progress,
                        score = score
                    )
                )
                imported++
            } catch (e: Exception) {
                failed++
                errors.add("Line ${index + 1}: ${e.message}\n$line")
            }
        }

        return ImportResult(imported, failed, entries, errors)
    }

    private fun hashId(title: String): Int {
        // Deterministic stable id from title for local-only tracking.
        var hash = 0
        for (i in title.indices) {
            hash = 31 * hash + title[i].code
        }
        return if (hash == 0) 1 else hash
    }
}
