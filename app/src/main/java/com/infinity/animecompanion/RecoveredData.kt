package com.infinity.animecompanion

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object RecoveredData {
    private val gson = Gson()

    fun guessPool(context: Context): List<GuessCharacter> {
        return runCatching {
            context.assets.open("guess-pool.json").bufferedReader().use { r ->
                val type = object : TypeToken<List<GuessCharacter>>() {}.type
                gson.fromJson<List<GuessCharacter>>(r, type) ?: emptyList()
            }
        }.getOrElse { emptyList() }
    }

    fun puzzleAnswers(context: Context): List<String> {
        return runCatching {
            context.assets.open("ApothecaryWordPuzzleDailyOrder.json").bufferedReader().use { r ->
                val type = object : TypeToken<List<String>>() {}.type
                (gson.fromJson<List<String>>(r, type) ?: emptyList()).map { it.trim().uppercase() }.filter { it.length == 5 }
            }
        }.getOrElse { emptyList() }
    }

    fun puzzleGuesses(context: Context): Set<String> {
        return runCatching {
            context.assets.open("ApothecaryWordPuzzleValidGuesses.json").bufferedReader().use { r ->
                val type = object : TypeToken<List<String>>() {}.type
                (gson.fromJson<List<String>>(r, type) ?: emptyList()).map { it.trim().uppercase() }.filter { it.length == 5 }.toSet()
            }
        }.getOrElse { emptySet() }
    }

    fun authPosters(context: Context): List<String> {
        return runCatching {
            context.assets.list("auth_landing")?.filter { it.endsWith(".webp") || it.endsWith(".png") || it.endsWith(".jpg") }?.sorted() ?: emptyList()
        }.getOrElse { emptyList() }
    }

    fun assetFiles(context: Context, folder: String): List<String> {
        return runCatching { context.assets.list(folder)?.sorted()?.toList() ?: emptyList() }.getOrElse { emptyList() }
    }
}
