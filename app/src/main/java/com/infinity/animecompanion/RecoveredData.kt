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

object ListStore {
    private const val PREF = "anime_list"
    private const val KEY = "entries"
    private val gson = Gson()

    fun load(context: Context): MutableList<ListEntry> {
        val sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY, null) ?: return mutableListOf()
        return runCatching {
            val type = object : TypeToken<MutableList<ListEntry>>() {}.type
            gson.fromJson<MutableList<ListEntry>>(raw, type) ?: mutableListOf()
        }.getOrElse { mutableListOf() }
    }

    fun save(context: Context, items: List<ListEntry>) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, gson.toJson(items)).apply()
    }

    fun upsert(context: Context, entry: ListEntry) {
        val list = load(context)
        val idx = list.indexOfFirst { it.animeId == entry.animeId }
        if (idx >= 0) list[idx] = entry else list.add(0, entry)
        save(context, list)
    }

    fun importEntries(context: Context, entries: List<ListEntry>) {
        val list = load(context)
        for (entry in entries) {
            val idx = list.indexOfFirst { it.animeId == entry.animeId }
            if (idx >= 0) list[idx] = entry else list.add(0, entry)
        }
        save(context, list)
    }

    fun remove(context: Context, animeId: Int) {
        val list = load(context).filter { it.animeId != animeId }
        save(context, list)
    }

    fun get(context: Context, animeId: Int): ListEntry? = load(context).firstOrNull { it.animeId == animeId }
}
