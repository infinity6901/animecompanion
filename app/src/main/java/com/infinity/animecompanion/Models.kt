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
    val averageScore: Int? = null,
    val genres: List<String> = emptyList(),
    val siteUrl: String = ""
)

data class ListEntry(
    val animeId: Int = 0,
    val title: String = "",
    val coverImage: String = "",
    val totalEpisodes: Int? = null,
    val status: String = "PLANNING", // WATCHING, PLANNING, COMPLETED, DROPPED, ON_HOLD
    val progress: Int = 0,
    val score: Int = 0,
    val notes: String = ""
)
