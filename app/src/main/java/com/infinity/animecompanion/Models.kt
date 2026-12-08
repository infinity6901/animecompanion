package com.infinity.animecompanion

data class GuessCharacter(
    val slug: String = "",
    val name: String = "",
    val franchiseName: String = "",
    val aliases: List<String> = emptyList()
)

data class AnimeItem(
    val id: Int = 0,
    val title: String = "",
    val coverImage: String = "",
    val bannerImage: String = "",
    val episodes: Int? = null,
    val status: String = "",
    val format: String = "",
    val seasonYear: Int? = null,
    val season: String = "",
    val averageScore: Int? = null,
    val genres: List<String> = emptyList(),
    val siteUrl: String = "",
    val nextAiringEpisode: String = ""
)

data class ListEntry(
    val animeId: Int = 0,
    val title: String = "",
    val coverImage: String = "",
    val bannerImage: String = "",
    val totalEpisodes: Int? = null,
    val status: String = "PLANNING", // WATCHING, PLANNING, COMPLETED, ON_HOLD, DROPPED
    val progress: Int = 0,
    val score: Int = 0,
    val notes: String = "",
    val startedAt: String = "",
    val finishedAt: String = "",
    val rewatchCount: Int = 0,
    val priority: Int = 0, // 0 = normal, 1 = high, 2 = low
    val hidden: Boolean = false,
    val seasonYear: Int? = null,
    val season: String = ""
)
