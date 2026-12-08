package com.infinity.animecompanion

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class MyListFragment : Fragment() {
    private lateinit var listLayout: LinearLayout
    private lateinit var summary: TextView
    private var filter: String = "ALL"

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(color(R.color.bg)) }
        val header = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(8)) }
        header.addView(TextView(ctx).apply { text = "My List"; setTextColor(Color.WHITE); textSize = 28f; typeface = Typeface.DEFAULT_BOLD })
        summary = TextView(ctx).apply { setTextColor(color(R.color.text_dim)); textSize = 13f; setPadding(0, dp(4), 0, dp(10)) }
        header.addView(summary)

        val chips = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        val chipRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val filters = listOf("ALL" to "All", "WATCHING" to "Watching", "PLANNING" to "Planning", "COMPLETED" to "Completed", "ON_HOLD" to "On Hold", "DROPPED" to "Dropped")
        filters.forEach { (key, label) ->
            val b = Button(ctx).apply {
                text = label; textSize = 12f
                setOnClickListener { filter = key; render() }
            }
            chipRow.addView(b)
        }
        chips.addView(chipRow)
        header.addView(chips)
        root.addView(header)

        listLayout = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(8), dp(16), dp(16)) }
        val scroll = ScrollView(ctx).apply { addView(listLayout) }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return root
    }

    override fun onResume() { super.onResume(); render() }

    private fun render() {
        val ctx = requireContext()
        val all = ListStore.load(ctx)
        val watching = all.count { it.status == "WATCHING" }
        val completed = all.count { it.status == "COMPLETED" }
        val eps = all.sumOf { it.progress }
        summary.text = "${all.size} anime • $watching watching • $completed completed • $eps episodes logged"

        val shown = if (filter == "ALL") all else all.filter { it.status == filter }
        listLayout.removeAllViews()
        if (shown.isEmpty()) {
            listLayout.addView(TextView(ctx).apply {
                text = if (all.isEmpty()) "Your list is empty.\n\nGo to Discover, open an anime, and tap \"Add to My List\"." else "No anime in this filter."
                setTextColor(color(R.color.text_dim)); textSize = 15f; setPadding(0, dp(24), 0, 0)
            })
            return
        }
        shown.forEach { entry -> listLayout.addView(row(entry)) }
    }

    private fun row(entry: ListEntry): View {
        val ctx = requireContext()
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; setBackgroundColor(color(R.color.surface)); setPadding(dp(10), dp(10), dp(10), dp(10))
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.bottomMargin = dp(10); layoutParams = lp
            isClickable = true; isFocusable = true
            setOnClickListener {
                (activity as? MainActivity)?.openAnime(AnimeItem(id = entry.animeId, title = entry.title, coverImage = entry.coverImage, episodes = entry.totalEpisodes))
            }
            val img = ImageView(ctx).apply { layoutParams = LinearLayout.LayoutParams(dp(64), dp(92)); scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(color(R.color.surface2)) }
            ImageLoader.load(img, entry.coverImage); addView(img)

            val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(TextView(ctx).apply { text = entry.title; setTextColor(Color.WHITE); textSize = 15f; typeface = Typeface.DEFAULT_BOLD; maxLines = 2 })
            val statusLabel = entry.status.replace("_", " ")
            val prog = if (entry.totalEpisodes != null) "${entry.progress}/${entry.totalEpisodes} eps" else "${entry.progress} eps"
            col.addView(TextView(ctx).apply { text = "$statusLabel • $prog" + if (entry.score > 0) " • ★ ${entry.score}" else ""; setTextColor(color(R.color.text_dim)); textSize = 12f; setPadding(0, dp(4), 0, 0) })

            val btns = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, 0) }
            val plus = Button(ctx).apply { text = "+1 ep"; textSize = 12f; setOnClickListener {
                val next = entry.copy(progress = entry.progress + 1, status = if (entry.status == "PLANNING") "WATCHING" else entry.status)
                ListStore.upsert(ctx, next); render()
            } }
            val del = Button(ctx).apply { text = "Remove"; textSize = 12f; setOnClickListener { ListStore.remove(ctx, entry.animeId); render() } }
            btns.addView(plus); btns.addView(del)
            col.addView(btns)
            addView(col)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
