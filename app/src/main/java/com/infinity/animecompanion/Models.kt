package com.infinity.animecompanion

data class GuessCharacter(
    val slug: String = "",
    val name: String = "",
    val franchiseName: String = "",
    val aliases: List<String> = emptyList()
)
