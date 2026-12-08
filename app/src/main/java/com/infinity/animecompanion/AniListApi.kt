package com.infinity.animecompanion

import com.google.gson.Gson
import com.google.gson.JsonParser
import java.net.HttpURLConnection
import java.net.URL

object AniListApi {
    private val gson = Gson()
    private const val ENDPOINT = "https://graphql.anilist.co"

    private fun post(query: String, variables: Map<String, Any?> = emptyMap()): String {
        val body = gson.toJson(mapOf("query" to query, "variables" to variables))
        val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        return stream.bufferedReader().use { it.readText() }
    }

    fun trending(page: Int = 1, perPage: Int = 20): List<AnimeItem> = queryList(
        """
        query (${"$"}page:Int, ${"$"}perPage:Int){
          Page(page:${"$"}page, perPage:${"$"}perPage){
            media(type:ANIME, sort:TRENDING_DESC){
              id title{romaji english}
              coverImage{large extraLarge}
              bannerImage episodes status format seasonYear averageScore genres siteUrl
            }
          }
        }
        """.trimIndent(),
        mapOf("page" to page, "perPage" to perPage)
    )

    fun seasonal(page: Int = 1, perPage: Int = 20): List<AnimeItem> = queryList(
        """
        query (${"$"}page:Int, ${"$"}perPage:Int){
          Page(page:${"$"}page, perPage:${"$"}perPage){
            media(type:ANIME, season:SPRING, seasonYear:2026, sort:POPULARITY_DESC){
              id title{romaji english}
              coverImage{large extraLarge}
              bannerImage episodes status format seasonYear averageScore genres siteUrl
            }
          }
        }
        """.trimIndent(),
        mapOf("page" to page, "perPage" to perPage)
    )

    fun popular(page: Int = 1, perPage: Int = 20): List<AnimeItem> = queryList(
        """
        query (${"$"}page:Int, ${"$"}perPage:Int){
          Page(page:${"$"}page, perPage:${"$"}perPage){
            media(type:ANIME, sort:POPULARITY_DESC){
              id title{romaji english}
              coverImage{large extraLarge}
              bannerImage episodes status format seasonYear averageScore genres siteUrl
            }
          }
        }
        """.trimIndent(),
        mapOf("page" to page, "perPage" to perPage)
    )

    fun search(text: String, page: Int = 1, perPage: Int = 20): List<AnimeItem> = queryList(
        """
        query (${"$"}page:Int, ${"$"}perPage:Int, ${"$"}search:String){
          Page(page:${"$"}page, perPage:${"$"}perPage){
            media(type:ANIME, search:${"$"}search, sort:SEARCH_MATCH){
              id title{romaji english}
              coverImage{large extraLarge}
              bannerImage episodes status format seasonYear averageScore genres siteUrl
            }
          }
        }
        """.trimIndent(),
        mapOf("page" to page, "perPage" to perPage, "search" to text)
    )

    private fun queryList(query: String, variables: Map<String, Any?>): List<AnimeItem> {
        return runCatching {
            val raw = post(query, variables)
            val root = JsonParser.parseString(raw).asJsonObject
            val media = root.getAsJsonObject("data")
                .getAsJsonObject("Page")
                .getAsJsonArray("media")
            media.map { el ->
                val o = el.asJsonObject
                val titleObj = o.getAsJsonObject("title")
                val english = titleObj.get("english")?.takeUnless { it.isJsonNull }?.asString
                val romaji = titleObj.get("romaji")?.takeUnless { it.isJsonNull }?.asString
                val cover = o.getAsJsonObject("coverImage")
                val genres = o.getAsJsonArray("genres")?.map { it.asString } ?: emptyList()
                AnimeItem(
                    id = o.get("id").asInt,
                    title = english?.takeIf { it.isNotBlank() } ?: romaji ?: "Unknown",
                    coverImage = cover.get("extraLarge")?.takeUnless { it.isJsonNull }?.asString
                        ?: cover.get("large")?.takeUnless { it.isJsonNull }?.asString ?: "",
                    bannerImage = o.get("bannerImage")?.takeUnless { it.isJsonNull }?.asString ?: "",
                    episodes = o.get("episodes")?.takeUnless { it.isJsonNull }?.asInt,
                    status = o.get("status")?.takeUnless { it.isJsonNull }?.asString ?: "",
                    format = o.get("format")?.takeUnless { it.isJsonNull }?.asString ?: "",
                    seasonYear = o.get("seasonYear")?.takeUnless { it.isJsonNull }?.asInt,
                    averageScore = o.get("averageScore")?.takeUnless { it.isJsonNull }?.asInt,
                    genres = genres,
                    siteUrl = o.get("siteUrl")?.takeUnless { it.isJsonNull }?.asString ?: ""
                )
            }
        }.getOrElse { emptyList() }
    }
}
