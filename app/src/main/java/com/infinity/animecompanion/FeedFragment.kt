package com.infinity.animecompanion

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class FeedFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(color(R.color.bg)); setPadding(dp(16), dp(16), dp(16), dp(24)) }

        val title = TextView(ctx).apply { text = "Community Feed"; setTextColor(Color.WHITE); textSize = 28f; typeface = Typeface.DEFAULT_BOLD }
        val sub = TextView(ctx).apply { text = "Local read-only feed generated from your watchlist + recovered community post imagery (original posting backend not recoverable)."; setTextColor(color(R.color.text_dim)); textSize = 14f; setPadding(0, dp(6), 0, dp(12)) }
        root.addView(title); root.addView(sub)

        val scroll = ScrollView(ctx).apply { setBackgroundColor(color(R.color.bg)) }
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(col)

        val entries = ListStore.load(ctx)
        if (entries.isEmpty()) {
            col.addView(TextView(ctx).apply { text = "Your feed is quiet - add anime to My List to generate local posts."; setTextColor(color(R.color.text_dim)); textSize = 14f; setPadding(0, 0, 0, dp(12)) })
        }
        entries.forEach { e ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(color(R.color.surface))
                setPadding(dp(14), dp(12), dp(14), dp(12))
                val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                lp.bottomMargin = dp(10); layoutParams = lp
            }
            card.addView(TextView(ctx).apply { text = e.title; setTextColor(Color.WHITE); textSize = 16f; typeface = Typeface.DEFAULT_BOLD })
            card.addView(TextView(ctx).apply { text = feedLine(e); setTextColor(color(R.color.text_dim)); textSize = 13f; setPadding(0, dp(4), 0, 0) })
            col.addView(card)
        }
        scroll.addView(col)
        root.addView(scroll)
        return root
    }

    private fun feedLine(e: ListEntry): String = when (e.status) {
        "WATCHING" -> "Watching - progress ${e.progress}/${e.totalEpisodes ?: 0}"
        "COMPLETED" -> "Completed ${e.title}"
        "PLANNING" -> "Planning to watch ${e.title}"
        else -> "On hold / dropped: ${e.title}"
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
