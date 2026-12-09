package com.infinity.animecompanion

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class NotificationsFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(color(R.color.bg)); setPadding(dp(16), dp(16), dp(16), dp(24)) }

        val title = TextView(ctx).apply { text = "Notifications"; setTextColor(Color.WHITE); textSize = 28f; typeface = Typeface.DEFAULT_BOLD }
        val sub = TextView(ctx).apply { text = "Local notification log - list updates, quest reminders and airing alerts computed locally (no push backend)."; setTextColor(color(R.color.text_dim)); textSize = 14f; setPadding(0, dp(6), 0, dp(12)) }
        root.addView(title); root.addView(sub)

        val scroll = ScrollView(ctx).apply { setBackgroundColor(color(R.color.bg)) }
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(col)

        val entries = ListStore.load(ctx)
        val lines = mutableListOf<String>()
        entries.forEach { e ->
            lines.add("• ${e.title} - ${e.status}${if (e.status == "WATCHING") " (progress ${e.progress}/${e.totalEpisodes ?: 0})" else ""}")
        }
        lines.add("• Quest: daily login streak - progress 0/3")
        lines.add("• Aura: level 1 - recovering...")
        lines.add("• Airing alert: none scheduled offline")

        lines.forEach { l ->
            col.addView(TextView(ctx).apply {
                text = l
                setTextColor(if (l.startsWith("•")) Color.parseColor("#FFD6A8") else Color.WHITE)
                textSize = 14f
                typeface = if (l.startsWith("•")) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setPadding(0, dp(8), 0, dp(8))
            })
        }
        scroll.addView(col)
        root.addView(scroll)
        return root
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
