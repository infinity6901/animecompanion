package com.infinity.animecompanion

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

class ListImportersTest {

    // ---- AniList ---------------------------------------------------------------------------------------------

    private val aniListPage = """
    {"data":{"MediaListCollection":{"hasNextChunk":false,"lists":[
      {"entries":[
        {"status":"CURRENT","progress":5,"score":8.5,"repeat":1,"notes":"good",
         "startedAt":{"year":2024,"month":1,"day":2},"completedAt":{"year":null,"month":null,"day":null},
         "media":{"id":101,"isAdult":false,"title":{"romaji":"Shingeki no Kyojin","english":"Attack on Titan"},
                  "coverImage":{"large":"L","extraLarge":"XL"},"bannerImage":null,"episodes":25,
                  "season":"SPRING","seasonYear":2013}},
        {"status":"PAUSED","progress":99,"score":0,"repeat":0,"notes":null,"startedAt":null,"completedAt":null,
         "media":{"id":102,"isAdult":false,"title":{"romaji":"Only Romaji","english":null},
                  "coverImage":{"large":"L2","extraLarge":null},"bannerImage":"B","episodes":12,
                  "season":null,"seasonYear":null}},
        {"status":"PLANNING","progress":0,"score":0,"repeat":0,"notes":"","startedAt":null,"completedAt":null,
         "media":{"id":103,"isAdult":true,"title":{"romaji":"Adult title","english":null},
                  "coverImage":{"large":"x","extraLarge":null},"bannerImage":null,"episodes":1,
                  "season":null,"seasonYear":null}}
      ]},
      {"entries":[
        {"status":"CURRENT","progress":5,"score":8.5,"repeat":1,"notes":"same title in a custom list",
         "startedAt":null,"completedAt":null,
         "media":{"id":101,"isAdult":false,"title":{"romaji":"Shingeki no Kyojin","english":"Attack on Titan"},
                  "coverImage":{"large":"L","extraLarge":"XL"},"bannerImage":null,"episodes":25,
                  "season":"SPRING","seasonYear":2013}}
      ]}
    ]}}}
    """.trimIndent()

    @Test
    fun parsesAniListEntries() {
        val chunk = AniListImporter.parseChunk(aniListPage)
        assertFalse(chunk.hasNext)
        assertEquals(1, chunk.skippedAdult)
        // the adult title is dropped; the repeat of id 101 is still here because collapsing happens in fetch()
        assertEquals(listOf(101, 102, 101), chunk.entries.map { it.animeId })

        val first = chunk.entries[0]
        assertEquals("Attack on Titan", first.title) // English preferred over romaji
        assertEquals("XL", first.coverImage)
        assertEquals("WATCHING", first.status)
        assertEquals(5, first.progress)
        assertEquals(25, first.totalEpisodes)
        assertEquals(9, first.score) // 8.5 rounds to 9
        assertEquals("good", first.notes)
        assertEquals("2024-01-02", first.startedAt)
        assertEquals("", first.finishedAt) // partial date is dropped
        assertEquals(1, first.rewatchCount)
        assertEquals("SPRING", first.season)
        assertEquals(2013, first.seasonYear)

        val second = chunk.entries[1]
        assertEquals("Only Romaji", second.title)
        assertEquals("L2", second.coverImage) // falls back to the large cover
        assertEquals("B", second.bannerImage)
        assertEquals("ON_HOLD", second.status)
        assertEquals(12, second.progress) // 99 is clamped to the episode count
        assertEquals("", second.notes)
    }

    @Test
    fun readsTheNextChunkFlag() {
        val json = """{"data":{"MediaListCollection":{"hasNextChunk":true,"lists":[]}}}"""
        val chunk = AniListImporter.parseChunk(json)
        assertTrue(chunk.hasNext)
        assertTrue(chunk.entries.isEmpty())
    }

    @Test
    fun missingOrPrivateUserGivesAFriendlyError() {
        val json = """{"errors":[{"message":"User not found","status":404}],"data":{"MediaListCollection":null}}"""
        val e = assertThrows(ImportException::class.java) { AniListImporter.parseChunk(json) }
        assertTrue(e.message!!.contains("No AniList user"))
        assertThrows(ImportException::class.java) { AniListImporter.parseChunk("<html>bad gateway</html>") }
    }

    @Test
    fun mapsAniListStatuses() {
        assertEquals("WATCHING", AniListImporter.statusFromAniList("CURRENT"))
        assertEquals("WATCHING", AniListImporter.statusFromAniList("REPEATING"))
        assertEquals("PLANNING", AniListImporter.statusFromAniList("PLANNING"))
        assertEquals("COMPLETED", AniListImporter.statusFromAniList("COMPLETED"))
        assertEquals("ON_HOLD", AniListImporter.statusFromAniList("PAUSED"))
        assertEquals("DROPPED", AniListImporter.statusFromAniList("DROPPED"))
        assertEquals("PLANNING", AniListImporter.statusFromAniList(null))
    }

    @Test
    fun buildsIsoDatesOnlyFromCompleteParts() {
        fun date(json: String) = AniListImporter.isoDate(JsonParser.parseString(json).asJsonObject)
        assertEquals("2024-03-05", date("""{"year":2024,"month":3,"day":5}"""))
        assertEquals("", date("""{"year":2024,"month":3,"day":null}"""))
        assertEquals("", date("""{"year":2024,"month":13,"day":5}"""))
        assertEquals("", AniListImporter.isoDate(null))
    }

    // ---- MyAnimeList -----------------------------------------------------------------------------------------

    private val malXml = """
    <?xml version="1.0" encoding="UTF-8" ?>
    <myanimelist>
      <myinfo><user_id>1</user_id></myinfo>
      <anime>
        <series_animedb_id>16498</series_animedb_id>
        <series_title><![CDATA[Shingeki no Kyojin]]></series_title>
        <series_episodes>25</series_episodes>
        <my_watched_episodes>25</my_watched_episodes>
        <my_start_date>2013-04-07</my_start_date>
        <my_finish_date>0000-00-00</my_finish_date>
        <my_score>9</my_score>
        <my_status>Completed</my_status>
        <my_comments><![CDATA[great]]></my_comments>
      </anime>
      <anime>
        <series_animedb_id>1</series_animedb_id>
        <series_title><![CDATA[Cowboy Bebop]]></series_title>
        <series_episodes>26</series_episodes>
        <my_watched_episodes>30</my_watched_episodes>
        <my_start_date>0000-00-00</my_start_date>
        <my_finish_date>0000-00-00</my_finish_date>
        <my_score>0</my_score>
        <my_status>6</my_status>
        <my_comments></my_comments>
      </anime>
    </myanimelist>
    """.trimIndent()

    @Test
    fun parsesMalExport() {
        val rows = MalXmlImporter.parse(ByteArrayInputStream(malXml.toByteArray(Charsets.UTF_8)))
        assertEquals(2, rows.size)
        val aot = rows[0]
        assertEquals(16498, aot.malId)
        assertEquals("Shingeki no Kyojin", aot.title)
        assertEquals(25, aot.episodes)
        assertEquals(25, aot.watched)
        assertEquals("COMPLETED", aot.status)
        assertEquals(9, aot.score)
        assertEquals("2013-04-07", aot.start)
        assertEquals("", aot.finish)
        assertEquals("great", aot.comments)
        assertEquals("PLANNING", rows[1].status) // numeric status 6
    }

    @Test
    fun parsesGzippedMalExport() {
        val bytes = ByteArrayOutputStream().also { out ->
            GZIPOutputStream(out).use { it.write(malXml.toByteArray(Charsets.UTF_8)) }
        }.toByteArray()
        assertEquals(2, MalXmlImporter.parse(ByteArrayInputStream(bytes)).size)
    }

    @Test
    fun rejectsDoctypeAndNonXml() {
        val withDoctype = """<?xml version="1.0"?><!DOCTYPE foo [<!ENTITY x "y">]>""" +
            "<myanimelist><anime><series_animedb_id>1</series_animedb_id></anime></myanimelist>"
        assertThrows(ImportException::class.java) {
            MalXmlImporter.parse(ByteArrayInputStream(withDoctype.toByteArray(Charsets.UTF_8)))
        }
        assertThrows(ImportException::class.java) {
            MalXmlImporter.parse(ByteArrayInputStream("not xml at all".toByteArray(Charsets.UTF_8)))
        }
    }

    @Test
    fun mapsMalStatusesAndDates() {
        assertEquals("WATCHING", MalXmlImporter.statusFromMal("Watching"))
        assertEquals("WATCHING", MalXmlImporter.statusFromMal("1"))
        assertEquals("COMPLETED", MalXmlImporter.statusFromMal("2"))
        assertEquals("ON_HOLD", MalXmlImporter.statusFromMal("On-Hold"))
        assertEquals("DROPPED", MalXmlImporter.statusFromMal("Dropped"))
        assertEquals("PLANNING", MalXmlImporter.statusFromMal("Plan to Watch"))
        assertEquals("PLANNING", MalXmlImporter.statusFromMal("something else"))

        assertEquals("2024-05-06", MalXmlImporter.malDate("2024-05-06"))
        assertEquals("", MalXmlImporter.malDate("0000-00-00"))
        assertEquals("", MalXmlImporter.malDate("2024-00-06"))
        assertEquals("", MalXmlImporter.malDate("2024-05-00"))
        assertEquals("", MalXmlImporter.malDate(""))
        assertEquals("", MalXmlImporter.malDate("May 6th"))
    }

    @Test
    fun matchedTitlesUseTheAniListIdAndData() {
        val row = MalRow(16498, "Shingeki no Kyojin", 25, 30, "COMPLETED", 9, "2013-04-07", "", "great")
        val media = AniListMedia(9999, 16498, "Attack on Titan", "cover", "banner", 25, "SPRING", 2013, false)
        val e = MalXmlImporter.toEntry(row, media)
        assertEquals(9999, e.animeId)
        assertEquals("Attack on Titan", e.title)
        assertEquals("cover", e.coverImage)
        assertEquals(25, e.totalEpisodes)
        assertEquals(25, e.progress) // 30 watched is clamped to 25
        assertEquals(2013, e.seasonYear)
    }

    @Test
    fun unmatchedTitlesGetAStableNegativeId() {
        val row = MalRow(1, "Cowboy Bebop", 26, 30, "PLANNING", 0, "", "", "")
        val e = MalXmlImporter.toEntry(row, null)
        assertEquals(-1, e.animeId) // can never collide with a positive AniList id
        assertEquals("Cowboy Bebop", e.title)
        assertEquals("", e.coverImage)
        assertEquals(26, e.totalEpisodes)
        assertEquals(26, e.progress)
    }

    @Test
    fun parsesAniListLookupResponses() {
        val json = """{"data":{"Page":{"media":[
          {"id":9999,"idMal":16498,"isAdult":false,"title":{"romaji":"R","english":"E"},
           "coverImage":{"large":"L","extraLarge":null},"bannerImage":null,"episodes":0,"season":null,"seasonYear":null},
          {"id":5,"idMal":null,"isAdult":false,"title":{"romaji":"No MAL id","english":null},
           "coverImage":{"large":"L","extraLarge":null},"bannerImage":null,"episodes":3,"season":null,"seasonYear":null}
        ]}}}"""
        val media = MalXmlImporter.parseLookup(json)
        assertEquals(1, media.size) // the row without a MAL id cannot be matched, so it is ignored
        val m = media[0]
        assertEquals(9999, m.id)
        assertEquals(16498, m.idMal)
        assertEquals("E", m.title)
        assertEquals("L", m.cover)
        assertNull(m.episodes) // 0 means unknown
    }
}
