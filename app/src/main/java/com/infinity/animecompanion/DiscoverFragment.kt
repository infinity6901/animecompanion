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

        val chips = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, 0) }
        fun chip(label: String): Button = Button(ctx).apply { text = label; textSize = 12f }
        val bTrending = chip("Trending"); val bSeasonal = chip("Seasonal"); val bPopular = chip("Popular")
        chips.addView(bTrending); chips.addView(bSeasonal); chips.addView(bPopular)
        header.addView(chips)
        root.addView(header)

        val listLayout = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(8), dp(16), dp(16)) }
        val scroll = ScrollView(ctx).apply { addView(listLayout) }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        fun showLoading() { listLayout.removeAllViews(); listLayout.addView(TextView(ctx).apply { text = "Loading..."; setTextColor(color(R.color.text_dim)) }) }
        fun show(items: List<AnimeItem>) {
            listLayout.removeAllViews()
            if (items.isEmpty()) { listLayout.addView(TextView(ctx).apply { text = "No results (or no internet)."; setTextColor(color(R.color.text_dim)) }); return }
            items.forEach { item -> listLayout.addView(animeRow(item)) }
        }
        fun load(fn: () -> List<AnimeItem>) { showLoading(); exec.execute { val r = fn(); main.post { if (isAdded) show(r) } } }

        bTrending.setOnClickListener { load { AniListApi.trending() } }
        bSeasonal.setOnClickListener { load { AniListApi.seasonal() } }
        bPopular.setOnClickListener { load { AniListApi.popular() } }
        go.setOnClickListener { val q = input.text.toString().trim(); if (q.isNotEmpty()) load { AniListApi.search(q) } }

        load { AniListApi.trending() }
        return root
    }

    private fun animeRow(item: AnimeItem): View {
        val ctx = requireContext()
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; setBackgroundColor(color(R.color.surface)); setPadding(dp(10), dp(10), dp(10), dp(10))
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.bottomMargin = dp(10); layoutParams = lp
            isClickable = true; isFocusable = true; setOnClickListener { (activity as? MainActivity)?.openAnime(item) }
            val img = ImageView(ctx).apply { layoutParams = LinearLayout.LayoutParams(dp(72), dp(100)); scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(color(R.color.surface2)) }
            ImageLoader.load(img, item.coverImage); addView(img)
            val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(TextView(ctx).apply { text = item.title; setTextColor(Color.WHITE); textSize = 15f; typeface = Typeface.DEFAULT_BOLD; maxLines = 2 })
            val meta = listOfNotNull(item.format.takeIf { it.isNotBlank() }, item.seasonYear?.toString(), item.episodes?.let { "$it eps" }, item.averageScore?.let { "★ ${it}%" }).joinToString(" • ")
            col.addView(TextView(ctx).apply { text = meta; setTextColor(color(R.color.text_dim)); textSize = 12f; setPadding(0, dp(4), 0, 0) })
            col.addView(TextView(ctx).apply { text = item.genres.take(3).joinToString(" / "); setTextColor(Color.parseColor("#D7B8FF")); textSize = 12f; setPadding(0, dp(6), 0, 0) })
            addView(col)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
