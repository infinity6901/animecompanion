package com.infinity.animecompanion

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import java.util.concurrent.Executors

class HomeFragment : Fragment() {
    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val scroll = ScrollView(ctx).apply { setBackgroundColor(color(R.color.bg)) }
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(28))
        }

        root.addView(TextView(ctx).apply {
            text = "anime.com"; setTextColor(Color.WHITE); textSize = 34f; typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(ctx).apply {
            text = "Track anime, play games, discover what's trending."
            setTextColor(color(R.color.text_dim)); textSize = 14f; setPadding(0, dp(4), 0, dp(16))
        })

        // Hero poster carousel (recovered assets)
        val hero = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(420))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(color(R.color.surface))
        }
        root.addView(hero)
        val posters = RecoveredData.authPosters(ctx)
        var idx = 0
        fun showPoster() {
            if (posters.isEmpty()) { hero.setImageResource(R.drawable.app_icon); return }
            val name = posters[idx % posters.size]
            runCatching { ctx.assets.open("auth_landing/$name").use { hero.setImageBitmap(android.graphics.BitmapFactory.decodeStream(it)) } }
        }
        showPoster()
        hero.setOnClickListener { idx++; showPoster() }
        root.addView(TextView(ctx).apply { text = "Tap poster to cycle recovered Anime.com art"; setTextColor(color(R.color.text_dim)); textSize = 12f; setPadding(0, dp(8), 0, dp(8)) })

        // Quick actions
        root.addView(section("Quick actions"))
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(quickAction("My List", "#F60469") { (activity as? MainActivity)?.openTab(R.id.nav_mylist) }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(spaceW(), LinearLayout.LayoutParams(dp(10), 1))
        row.addView(quickAction("Games", "#7C4DFF") { (activity as? MainActivity)?.openTab(R.id.nav_games) }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(row)
        val row2 = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, 0) }
        row2.addView(quickAction("Discover", "#00A6A6") { (activity as? MainActivity)?.openTab(R.id.nav_discover) }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row2.addView(spaceW(), LinearLayout.LayoutParams(dp(10), 1))
        row2.addView(quickAction("Browse site", "#FF8A00") { parentFragmentManager.beginTransaction().replace(R.id.content, BrowseFragment()).addToBackStack(null).commit() }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(row2)

        // Trending (live from AniList public API)
        root.addView(section("Trending now"))
        val trendingWrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val loading = TextView(ctx).apply { text = "Loading trending anime..."; setTextColor(color(R.color.text_dim)); textSize = 14f }
        trendingWrap.addView(loading)
        root.addView(trendingWrap)

        exec.execute {
            val list = AniListApi.trending(1, 10)
            main.post {
                if (!isAdded) return@post
                trendingWrap.removeAllViews()
                if (list.isEmpty()) {
                    trendingWrap.addView(TextView(ctx).apply { text = "Couldn't load trending (check internet). You can still use My List and Games offline."; setTextColor(color(R.color.text_dim)); textSize = 14f })
                } else {
                    list.forEach { anime -> trendingWrap.addView(animeRow(anime)) }
                }
            }
        }

        // Recovered content summary
        root.addView(section("From the recovered app"))
        val pool = RecoveredData.guessPool(ctx).size
        val answers = RecoveredData.puzzleAnswers(ctx).size
        root.addView(infoCard("Recovered assets included",
            "• ${posters.size} original landing posters\n• $pool character-guess entries\n• $answers Apothecary word-puzzle answers\n• Profile reel HTML + chibi/spine assets\n• Recovered manifest/resources from com.anime.dotcom v1.8.0"))

        scroll.addView(root)
        return scroll
    }

    private fun animeRow(item: AnimeItem): View {
        val ctx = requireContext()
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(color(R.color.surface))
            setPadding(dp(10), dp(10), dp(10), dp(10))
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = dp(10); layoutParams = lp
            isClickable = true; isFocusable = true
            setOnClickListener { (activity as? MainActivity)?.openAnime(item) }

            val img = ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(72), dp(100))
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(color(R.color.surface2))
            }
            ImageLoader.load(img, item.coverImage)
            addView(img)

            val col = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            col.addView(TextView(ctx).apply { text = item.title; setTextColor(Color.WHITE); textSize = 15f; typeface = Typeface.DEFAULT_BOLD; maxLines = 2 })
            val meta = listOfNotNull(item.format.takeIf { it.isNotBlank() }, item.seasonYear?.toString(), item.episodes?.let { "$it eps" }, item.averageScore?.let { "★ ${it}%" }).joinToString(" • ")
            col.addView(TextView(ctx).apply { text = meta; setTextColor(color(R.color.text_dim)); textSize = 12f; setPadding(0, dp(4), 0, 0) })
            col.addView(TextView(ctx).apply { text = item.genres.take(3).joinToString(" / "); setTextColor(Color.parseColor("#D7B8FF")); textSize = 12f; setPadding(0, dp(6), 0, 0) })
            addView(col)
        }
    }

    private fun section(t: String) = TextView(requireContext()).apply {
        text = t; setTextColor(Color.WHITE); textSize = 20f; typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(18), 0, dp(10))
    }
    private fun infoCard(title: String, body: String) = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL; setBackgroundColor(color(R.color.surface2)); setPadding(dp(16), dp(14), dp(16), dp(14))
        addView(TextView(context).apply { text = title; setTextColor(Color.WHITE); textSize = 15f; typeface = Typeface.DEFAULT_BOLD })
        addView(TextView(context).apply { text = body; setTextColor(color(R.color.text_dim)); textSize = 13f; setPadding(0, dp(6), 0, 0) })
    }
    private fun quickAction(label: String, accent: String, onClick: () -> Unit) = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(color(R.color.surface))
        setPadding(dp(12), dp(18), dp(12), dp(18)); isClickable = true; isFocusable = true; setOnClickListener { onClick() }
        addView(TextView(context).apply { text = label; setTextColor(Color.parseColor(accent)); textSize = 15f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER })
    }
    private fun spaceW() = android.widget.Space(requireContext())
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}

