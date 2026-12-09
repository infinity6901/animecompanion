package com.infinity.animecompanion

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.w3c.dom.Element
import java.io.BufferedInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.roundToInt

/** A problem the user can act on (private list, unknown user, rate limit, bad file). The message is safe to show. */
class ImportException(message: String) : Exception(message)

/**
 * Result of reading a list from another service.
 * @param entries entries ready to be added to My List
 * @param skippedAdult titles AniList flags as adult; this app has no adult section, so they are left out
 * @param unmatched entries that could not be matched to an AniList title (MAL import only); they are kept
 *   with a local negative id and no cover
 */
data class ImportOutcome(
    val entries: List<ListEntry>,
    val skippedAdult: Int = 0,
    val unmatched: Int = 0
)

private fun JsonObject.obj(name: String): JsonObject? =
    get(name)?.takeIf { it.isJsonObject }?.asJsonObject

private fun JsonObject.arr(name: String): JsonArray? =
    get(name)?.takeIf { it.isJsonArray }?.asJsonArray

private fun JsonObject.str(name: String): String? =
    get(name)?.takeIf { it.isJsonPrimitive }?.asString

private fun JsonObject.int(name: String): Int? =
    get(name)?.takeIf { it.isJsonPrimitive }?.asInt

private fun JsonObject.dbl(name: String): Double? =
    get(name)?.takeIf { it.isJsonPrimitive }?.asDouble

private fun bestTitle(title: JsonObject?): String {
    val english = title?.str("english")
    val romaji = title?.str("romaji")
    return english?.takeIf { it.isNotBlank() } ?: romaji?.takeIf { it.isNotBlank() } ?: ""
}

private fun bestCover(cover: JsonObject?): String =
    cover?.str("extraLarge")?.takeIf { it.isNotBlank() } ?: cover?.str("large") ?: ""

/** Minimal AniList GraphQL client for the import flows. Public data only, no login. */
internal object AniListHttp {
    private val gson = Gson()
    private const val ENDPOINT = "https://graphql.anilist.co"

    fun post(query: String, variables: Map<String, Any?>): String {
        val body = gson.toJson(mapOf("query" to query, "variables" to variables))
        val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code == 429) {
                throw ImportException("AniList is rate limiting requests. Wait a minute and try again.")
            }
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            return stream.bufferedReader().use { it.readText() }
        } catch (e: ImportException) {
            throw e
        } catch (e: Exception) {
            throw ImportException("Could not reach AniList. Check your connection and try again.")
        } finally {
            conn.disconnect()
        }
    }

    /** Throws an [ImportException] carrying AniList's own message when the response is an error. */
    fun requireData(root: JsonObject) {
        val errors = root.arr("errors")
        if (errors != null && errors.size() > 0) {
            val first = errors[0]
            val msg = if (first.isJsonObject) first.asJsonObject.str("message") else null
            val status = if (first.isJsonObject) first.asJsonObject.int("status") else null
            if (status == 404 || (msg != null && msg.contains("not found", ignoreCase = true))) {
                throw ImportException("No AniList user with that name, or the list is private.")
            }
            throw ImportException("AniList returned an error: ${msg ?: "unknown"}")
        }
    }
}

/** Import a public AniList anime list by username. */
object AniListImporter {
    private const val PER_CHUNK = 500
    private const val MAX_CHUNKS = 20 // 10,000 entries, a hard stop against a runaway loop

    private const val QUERY =
        "query (\$userName: String, \$chunk: Int, \$perChunk: Int) {" +
            " MediaListCollection(userName: \$userName, type: ANIME, chunk: \$chunk, perChunk: \$perChunk) {" +
            " hasNextChunk" +
            " lists { entries {" +
            " status progress score(format: POINT_10) repeat notes" +
            " startedAt { year month day } completedAt { year month day }" +
            " media { id isAdult title { romaji english } coverImage { large extraLarge }" +
            " bannerImage episodes season seasonYear }" +
            " } }" +
            " } }"

    data class Chunk(val entries: List<ListEntry>, val skippedAdult: Int, val hasNext: Boolean)

    fun statusFromAniList(raw: String?): String = when (raw) {
        "CURRENT", "REPEATING" -> "WATCHING"
        "PLANNING" -> "PLANNING"
        "COMPLETED" -> "COMPLETED"
        "PAUSED" -> "ON_HOLD"
        "DROPPED" -> "DROPPED"
        else -> "PLANNING"
    }

    /** AniList dates arrive as year/month/day parts, any of which may be missing. */
    fun isoDate(d: JsonObject?): String {
        if (d == null) return ""
        val y = d.int("year") ?: return ""
        val m = d.int("month") ?: return ""
        val day = d.int("day") ?: return ""
        if (y <= 0 || m !in 1..12 || day !in 1..31) return ""
        // Locale.US keeps ASCII digits whatever language the phone is set to.
        return String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m, day)
    }

    /** Parses one response page. Throws [ImportException] for AniList errors. Pure, so it is unit-tested. */
    fun parseChunk(json: String): Chunk {
        val root = try {
            JsonParser.parseString(json).asJsonObject
        } catch (e: Exception) {
            throw ImportException("AniList sent a response that could not be read.")
        }
        AniListHttp.requireData(root)
        val collection = root.obj("data")?.obj("MediaListCollection")
            ?: throw ImportException("No AniList user with that name, or the list is private.")

        val out = ArrayList<ListEntry>()
        var adult = 0
        val lists = collection.arr("lists")
        if (lists != null) {
            for (listEl in lists) {
                val entries = (if (listEl.isJsonObject) listEl.asJsonObject.arr("entries") else null) ?: continue
                for (el in entries) {
                    if (!el.isJsonObject) continue
                    val o = el.asJsonObject
                    val media = o.obj("media") ?: continue
                    val id = media.int("id") ?: continue
                    if (media.get("isAdult")?.takeIf { it.isJsonPrimitive }?.asBoolean == true) {
                        adult++
                        continue
                    }
                    val title = bestTitle(media.obj("title"))
                    if (title.isBlank()) continue
                    val total = media.int("episodes")?.takeIf { it > 0 }
                    val status = statusFromAniList(o.str("status"))
                    val rawProgress = (o.int("progress") ?: 0).coerceAtLeast(0)
                    out.add(
                        ListEntry(
                            animeId = id,
                            title = title,
                            coverImage = bestCover(media.obj("coverImage")),
                            bannerImage = media.str("bannerImage") ?: "",
                            totalEpisodes = total,
                            status = status,
                            progress = if (total != null) rawProgress.coerceAtMost(total) else rawProgress,
                            score = (o.dbl("score") ?: 0.0).roundToInt().coerceIn(0, 10),
                            notes = o.str("notes") ?: "",
                            startedAt = isoDate(o.obj("startedAt")),
                            finishedAt = isoDate(o.obj("completedAt")),
                            rewatchCount = (o.int("repeat") ?: 0).coerceAtLeast(0),
                            seasonYear = media.int("seasonYear"),
                            season = media.str("season") ?: ""
                        )
                    )
                }
            }
        }
        val hasNext = collection.get("hasNextChunk")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false
        return Chunk(out, adult, hasNext)
    }

    /** Fetches the whole list. Entries that sit in several custom lists are collapsed to one. */
    fun fetch(username: String): ImportOutcome {
        val name = username.trim().removePrefix("@")
        if (name.isEmpty()) throw ImportException("Enter an AniList username.")
        val all = LinkedHashMap<Int, ListEntry>()
        var adult = 0
        var chunk = 1
        while (chunk <= MAX_CHUNKS) {
            val raw = AniListHttp.post(QUERY, mapOf("userName" to name, "chunk" to chunk, "perChunk" to PER_CHUNK))
            val parsed = parseChunk(raw)
            adult += parsed.skippedAdult
            for (e in parsed.entries) all.putIfAbsent(e.animeId, e)
            if (!parsed.hasNext) break
            chunk++
        }
        return ImportOutcome(all.values.toList(), skippedAdult = adult)
    }
}

/** One <anime> row from a MyAnimeList export (https://myanimelist.net/panel.php?go=export). */
data class MalRow(
    val malId: Int,
    val title: String,
    val episodes: Int,
    val watched: Int,
    val status: String,
    val score: Int,
    val start: String,
    val finish: String,
    val comments: String
)

/** The few AniList fields needed to turn a MAL id into a proper entry. */
data class AniListMedia(
    val id: Int,
    val idMal: Int,
    val title: String,
    val cover: String,
    val banner: String,
    val episodes: Int?,
    val season: String,
    val seasonYear: Int?,
    val isAdult: Boolean
)

/** Import a MyAnimeList XML export (plain or gzip). MAL ids are matched to AniList ids so covers and ids line up. */
object MalXmlImporter {
    private const val BATCH = 50
    private const val BATCH_PAUSE_MS = 1000L

    private const val LOOKUP_QUERY =
        "query (\$ids: [Int], \$perPage: Int) {" +
            " Page(page: 1, perPage: \$perPage) {" +
            " media(idMal_in: \$ids, type: ANIME) {" +
            " id idMal isAdult title { romaji english } coverImage { large extraLarge }" +
            " bannerImage episodes season seasonYear" +
            " } } }"

    /** MAL writes the status as text, or as a number in some exports. */
    fun statusFromMal(raw: String): String = when (raw.trim().lowercase()) {
        "1", "watching", "currently watching" -> "WATCHING"
        "2", "completed" -> "COMPLETED"
        "3", "on-hold", "on hold", "onhold" -> "ON_HOLD"
        "4", "dropped" -> "DROPPED"
        "6", "plan to watch", "plantowatch", "plan_to_watch" -> "PLANNING"
        else -> "PLANNING"
    }

    /** MAL writes unset dates as 0000-00-00. */
    fun malDate(raw: String): String {
        val t = raw.trim()
        if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(t)) return ""
        return if (t.startsWith("0000") || t.substring(5, 7) == "00" || t.substring(8, 10) == "00") "" else t
    }

    /** Accepts plain XML or gzip, which is how MAL serves its export. */
    private fun open(raw: InputStream): InputStream {
        val b = BufferedInputStream(raw)
        b.mark(2)
        val first = b.read()
        val second = b.read()
        b.reset()
        return if (first == 0x1f && second == 0x8b) GZIPInputStream(b) else b
    }

    /** Parses the export. The file is untrusted, so DTDs and external entities are switched off. */
    fun parse(input: InputStream): List<MalRow> {
        val factory = DocumentBuilderFactory.newInstance()
        runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        runCatching { factory.isXIncludeAware = false }
        runCatching { factory.isExpandEntityReferences = false }
        val doc = try {
            factory.newDocumentBuilder().parse(open(input))
        } catch (e: Exception) {
            throw ImportException("This file is not a readable MyAnimeList export.")
        }
        val nodes = doc.getElementsByTagName("anime")
        val rows = ArrayList<MalRow>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as? Element ?: continue
            fun text(tag: String): String = el.getElementsByTagName(tag).item(0)?.textContent?.trim().orEmpty()
            val id = text("series_animedb_id").toIntOrNull() ?: continue
            val episodes = (text("series_episodes").toIntOrNull() ?: 0).coerceAtLeast(0)
            rows.add(
                MalRow(
                    malId = id,
                    title = text("series_title"),
                    episodes = episodes,
                    watched = (text("my_watched_episodes").toIntOrNull() ?: 0).coerceAtLeast(0),
                    status = statusFromMal(text("my_status")),
                    score = (text("my_score").toIntOrNull() ?: 0).coerceIn(0, 10),
                    start = malDate(text("my_start_date")),
                    finish = malDate(text("my_finish_date")),
                    comments = text("my_comments")
                )
            )
        }
        return rows
    }

    /** Combines a MAL row with the AniList title it matches, or builds a local-only entry when there is none. */
    fun toEntry(row: MalRow, media: AniListMedia?): ListEntry {
        val total = (media?.episodes ?: row.episodes).takeIf { it > 0 }
        val watched = if (total != null) row.watched.coerceAtMost(total) else row.watched
        return ListEntry(
            // AniList ids are positive; a negative id can never collide with one and stays stable across re-imports.
            animeId = media?.id ?: -row.malId,
            title = media?.title?.takeIf { it.isNotBlank() } ?: row.title,
            coverImage = media?.cover ?: "",
            bannerImage = media?.banner ?: "",
            totalEpisodes = total,
            status = row.status,
            progress = watched,
            score = row.score,
            notes = row.comments,
            startedAt = row.start,
            finishedAt = row.finish,
            seasonYear = media?.seasonYear,
            season = media?.season ?: ""
        )
    }

    fun parseLookup(json: String): List<AniListMedia> {
        val root = try {
            JsonParser.parseString(json).asJsonObject
        } catch (e: Exception) {
            throw ImportException("AniList sent a response that could not be read.")
        }
        AniListHttp.requireData(root)
        val media = root.obj("data")?.obj("Page")?.arr("media") ?: return emptyList()
        val out = ArrayList<AniListMedia>()
        for (el in media) {
            if (!el.isJsonObject) continue
            val o = el.asJsonObject
            val id = o.int("id") ?: continue
            val idMal = o.int("idMal") ?: continue
            out.add(
                AniListMedia(
                    id = id,
                    idMal = idMal,
                    title = bestTitle(o.obj("title")),
                    cover = bestCover(o.obj("coverImage")),
                    banner = o.str("bannerImage") ?: "",
                    episodes = o.int("episodes")?.takeIf { it > 0 },
                    season = o.str("season") ?: "",
                    seasonYear = o.int("seasonYear"),
                    isAdult = o.get("isAdult")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false
                )
            )
        }
        return out
    }

    /**
     * Looks MAL ids up on AniList, 50 per request. If AniList starts refusing requests the remaining ids simply stay
     * unmatched; the import still completes.
     */
    private fun lookup(malIds: List<Int>): Map<Int, AniListMedia> {
        val found = HashMap<Int, AniListMedia>()
        val batches = malIds.distinct().chunked(BATCH)
        for ((index, batch) in batches.withIndex()) {
            try {
                val raw = AniListHttp.post(LOOKUP_QUERY, mapOf("ids" to batch, "perPage" to BATCH))
                for (m in parseLookup(raw)) found[m.idMal] = m
            } catch (e: ImportException) {
                break
            }
            if (index < batches.size - 1) Thread.sleep(BATCH_PAUSE_MS)
        }
        return found
    }

    /** Reads the export and matches titles. Network access; call off the main thread. */
    fun import(input: InputStream): ImportOutcome {
        val rows = parse(input)
        if (rows.isEmpty()) throw ImportException("No anime found in this file. Is it an anime export from MyAnimeList?")
        val media = lookup(rows.map { it.malId })
        val entries = ArrayList<ListEntry>()
        var adult = 0
        var unmatched = 0
        for (row in rows) {
            val m = media[row.malId]
            if (m != null && m.isAdult) {
                adult++
                continue
            }
            if (m == null) unmatched++
            entries.add(toEntry(row, m))
        }
        // Collapse duplicate rows for the same title, keeping the first.
        val unique = LinkedHashMap<Int, ListEntry>()
        for (e in entries) unique.putIfAbsent(e.animeId, e)
        return ImportOutcome(unique.values.toList(), skippedAdult = adult, unmatched = unmatched)
    }
}
