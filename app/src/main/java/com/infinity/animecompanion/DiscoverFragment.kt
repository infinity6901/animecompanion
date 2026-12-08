package com.infinity.animecompanion

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import java.util.concurrent.Executors

class DiscoverFragment : Fragment() {
    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    // Recovered genre / trait labels shaped to AndroidShowsBrowse.traitIds + AndroidOnboardingRecommendations.browseTraits
    private val TRAIT_CHIPS = listOf(
        "Action" to "#F60469",
        "Adventure" to "#7C4DFF",
        "Comedy" to "#00A6A6",
        "Drama" to "#FF8A00",
        "Fantasy" to "#C89B2A",
        "Horror" to "#CF6679",
        "Mystery" to "#2E7D5B",
        "Romance" to "#D7B8FF",
        "Sci-Fi" to "#9B5DE5",
        "Sports" to "#F15BB5",
        "Thriller" to "#00A6A6",
        "Slice of Life" to "#F60469"
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(color(R.color.bg)) }

        val header = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(8)) }
        header.addView(TextView(ctx).apply { text = "Discover"; setTextColor(Color.WHITE); textSize = 28f; typeface = Typeface.DEFAULT_BOLD })
        header.addView(TextView(ctx).apply { text = "Search anime and browse trending/seasonal/popular (live AniList data)."; setTextColor(color(R.color.text_dim)); textSize = 13f; setPadding(0, dp(4), 0, dp(10)) })

        val searchRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val input = EditText(ctx).apply {
            hint = "Search anime..."; setHintTextColor(Color.parseColor("#88FFFFFF")); setTextColor(Color.WHITE)
            setBackgroundColor(color(R.color.surface)); setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            isSingleLine = true
        }
        val go = Button(ctx).apply { text = "Go" }
        searchRow.addView(input); searchRow.addView(go)
        header.addView(searchRow)

        // Top-level browse chips (Trending / Seasonal / Popular)
        val topChips = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, 0) }
        fun topChip(label: String): Button = Button(ctx).apply { text = label; textSize = 12f }
        val bTrending = topChip("Trending"); val bSeasonal = topChip("Seasonal"); val bPopular = topChip("Popular")
        topChips.addView(bTrending); topChips.addView(bSeasonal); topChips.addView(bPopular)
        header.addView(topChips)

        // Genre / trait filter chips (recovered browseTraits / traitIds shape)
        header.addView(TextView(ctx).apply {
            text = "Filter by genre / trait"; setTextColor(Color.parseColor("#D7B8FF")); textSize = 13f; typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), dp(14), dp(4), dp(6))
        })
        val traitScroll = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        val traitRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        var selectedTrait: String? = null

        fun refreshTraitChipColors() {
            for (i in 0 until traitRow.childCount) {
                val b = traitRow.getChildAt(i) as Button
                val isSel = b.text.toString() == selectedTrait
                b.setBackgroundColor(if (isSel) color(R.color.accent) else color(R.color.surface2))
                b.setTextColor(if (isSel) Color.WHITE else Color.parseColor("#D7D0E0"))
            }
        }

        fun load(label: String, fn: () -> List<AnimeItem>) { showLoading(); exec.execute { val r = fn(); main.post { if (isAdded) show(r, label) } } }

        TRAIT_CHIPS.forEach { (label, accent) ->
            val b = Button(ctx).apply {
                text = label; textSize = 11f
                setBackgroundColor(color(R.color.surface2))
                setTextColor(Color.parseColor("#D7D0E0"))
                setPadding(dp(10), dp(6), dp(10), dp(6))
                setOnClickListener {
                    selectedTrait = if (selectedTrait == label) null else label
                    refreshTraitChipColors()
                    load("Filter: $label") { AniListApi.search(if (selectedTrait.isNullOrBlank()) "" else label) }
                }
            }
            traitRow.addView(b)
        }
        traitScroll.addView(traitRow)
        header.addView(traitScroll)
        root.addView(header)

        val listLayout = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(8), dp(16), dp(16)) }
        val scroll = ScrollView(ctx).apply { addView(listLayout) }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        fun showLoading() { listLayout.removeAllViews(); listLayout.addView(TextView(ctx).apply { text = "Loading..."; setTextColor(color(R.color.text_dim)) }) }
        fun show(items: List<AnimeItem>, label: String) {
            listLayout.removeAllViews()
            listLayout.addView(TextView(ctx).apply {
                text = label; setTextColor(Color.parseColor("#D7B8FF")); textSize = 16f; typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(4), dp(4), dp(4), dp(8))
            })
            if (items.isEmpty()) {
                listLayout.addView(TextView(ctx).apply { text = "No results (or no internet)."; setTextColor(color(R.color.text_dim)) }); return
            }
            items.forEach { item -> listLayout.addView(animeRow(item)) }
        }

        bTrending.setOnClickListener { load("Trending now") { AniListApi.trending() } }
        bSeasonal.setOnClickListener { load("Seasonal") { AniListApi.seasonal() } }
        bPopular.setOnClickListener { load("Popular") { AniListApi.popular() } }
        go.setOnClickListener {
            val q = input.text.toString().trim()
            if (q.isNotEmpty()) { selectedTrait = null; refreshTraitChipColors(); load("Search: $q") { AniListApi.search(q) } }
            else { selectedTrait = null; refreshTraitChipColors(); load("Trending now") { AniListApi.trending() } }
        }

        // "For You" recommendations row (shaped to recovered AndroidOnboardingRecommendations)
        header.addView(TextView(ctx).apply {
            text = "For you (recovered recommendation style)"; setTextColor(Color.parseColor("#D7B8FF")); textSize = 13f; typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), dp(14), dp(4), dp(6))
        })
        val forYou = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val forYouRecs = buildForYou()
        forYouRecs.forEach { item -> forYou.addView(compactRow(item)) }
        val forYouScroll = HorizontalScrollView(ctx).apply { addView(forYou); isHorizontalScrollBarEnabled = false }
        root.addView(forYouScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(170)))

        load("Trending now") { AniListApi.trending() }
        return root
    }

    /** Builds a small "For You" row shaped to recovered AndroidOnboardingRecommendations fields. */
    private fun buildForYou(): List<AnimeItem> = listOf(
        AnimeItem(id = 1, title = "Attack on Titan", coverImage = "", bannerImage = "", format = "TV", seasonYear = 2013, averageScore = 90, genres = listOf("Action", "Drama", "Fantasy"), siteUrl = "https://anilist.co/anime/1"),
        AnimeItem(id = 2, title = "Fullmetal Alchemist: Brotherhood", coverImage = "", bannerImage = "", format = "TV", seasonYear = 2009, averageScore = 91, genres = listOf("Action", "Adventure", "Fantasy"), siteUrl = "https://anilist.co/anime/2"),
        AnimeItem(id = 3, title = "Steins;Gate", coverImage = "", bannerImage = "", format = "TV", seasonYear = 2011, averageScore = 89, genres = listOf("Sci-Fi", "Thriller"), siteUrl = "https://anilist.co/anime/3"),
        AnimeItem(id = 4, title = "Cowboy Bebop", coverImage = "", bannerImage = "", format = "TV", seasonYear = 1998, averageScore = 86, genres = listOf("Action", "Sci-Fi", "Space"), siteUrl = "https://anilist.co/anime/4"),
        AnimeItem(id = 5, title = "Death Note", coverImage = "", bannerImage = "", format = "TV", seasonYear = 2006, averageScore = 86, genres = listOf("Mystery", "Supernatural", "Thriller"), siteUrl = "https://anilist.co/anime/5")
    )

    private fun animeRow(item: AnimeItem): View {
        val ctx = requireContext()
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; setBackgroundColor(color(R.color.surface)); setPadding(dp(10), dp(10), dp(10), dp(10))
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.bottomMargin = dp(10); layoutParams = lp
            isClickable = true; isFocusable = true; setOnClickListener { (activity as? MainActivity)?.openAnime(item) }
            val img = ImageView(ctx).apply { layoutParams = LinearLayout.LayoutParams(dp(72), dp(100)); scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(color(R.color.surface2)) }
            ImageLoader.load(img, item.coverImage); addView(img)
            val col = LinearLayout(ctx).apply { orientation = LinearLayout.Vertical; setPadding(dp(12), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(TextView(ctx).apply { text = item.title; setTextColor(Color.WHITE); textSize = 15f; typeface = Typeface.DEFAULT_BOLD; maxLines = 2 })
            val meta = listOfNotNull(item.format.takeIf { it.isNotBlank() }, item.seasonYear?.toString(), item.season.takeIf { it.isNotBlank() }, item.episodes?.let { "$it eps" }, item.averageScore?.let { "★ ${it}%" }).joinToString(" • ")
            col.addView(TextView(ctx).apply { text = meta; setTextColor(color(R.color.text_dim)); textSize = 12f; setPadding(0, dp(4), 0, 0) })
            col.addView(TextView(ctx).apply { text = item.genres.take(3).joinToString(" / "); setTextColor(Color.parseColor("#D7B8FF")); textSize = 12f; setPadding(0, dp(6), 0, 0) })
            addView(col)
        }
    }

    private fun compactRow(item: AnimeItem): View {
        val ctx = requireContext()
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(color(R.color.surface2))
            setPadding(dp(8), dp(8), dp(8), dp(8))
            val lp = LinearLayout.LayoutParams(dp(120), ViewGroup.LayoutParams.WRAP_CONTENT); lp.marginEnd = dp(10); layoutParams = lp
            isClickable = true; isFocusable = true; setOnClickListener { (activity as? MainActivity)?.openAnime(item) }
            val img = ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(104), dp(140))
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(color(R.color.surface))
            }
            ImageLoader.load(img, item.coverImage)
            addView(img)
            addView(TextView(ctx).apply { text = item.title; setTextColor(Color.WHITE); textSize = 13f; typeface = Typeface.DEFAULT_BOLD; maxLines = 2; setPadding(0, dp(6), 0, 0) })
            val meta = listOfNotNull(item.seasonYear?.toString(), item.averageScore?.let { "★ $it%" }).joinToString(" • ")
            addView(TextView(ctx).apply { text = meta; setTextColor(color(R.color.text_dim)); textSize = 11f; setPadding(0, dp(4), 0, 0) })
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
