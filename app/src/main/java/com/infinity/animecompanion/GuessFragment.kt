package com.infinity.animecompanion

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class GuessFragment : Fragment() {
    private var all: List<GuessCharacter> = emptyList()
    private lateinit var adapter: GuessAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        all = RecoveredData.guessPool(ctx)
        adapter = GuessAdapter(all)

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.bg))
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        val title = TextView(ctx).apply {
            text = "Character Guess"
            setTextColor(Color.WHITE); textSize = 24f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        val hintLabel = TextView(ctx).apply {
            text = "Recovered guess pool (${all.size} characters). Search by name, alias, or franchise."
            setTextColor(ContextCompat.getColor(ctx, R.color.text_dim)); textSize = 14f
            setPadding(dp(4), 0, dp(4), dp(10))
        }
        val search = EditText(ctx).apply {
            hint = "Search character / franchise..."
            setHintTextColor(Color.parseColor("#88FFFFFF")); setTextColor(Color.WHITE)
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.surface)); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val count = TextView(ctx).apply { setTextColor(Color.parseColor("#D7B8FF")); textSize = 12f; setPadding(dp(4), dp(8), dp(4), dp(8)) }
        fun updateCount() { count.text = "Showing ${adapter.itemCount} of ${all.size}" }
        updateCount()

        val list = RecyclerView(ctx).apply {
            layoutManager = LinearLayoutManager(ctx)
            adapter = this@GuessFragment.adapter
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim()?.lowercase().orEmpty()
                val filtered = if (q.isEmpty()) all else all.filter {
                    it.name.lowercase().contains(q) || it.franchiseName.lowercase().contains(q) || it.aliases.any { a -> a.lowercase().contains(q) }
                }
                adapter.submit(filtered)
                updateCount()
            }
        })

        root.addView(title)
        root.addView(hintLabel)
        root.addView(search)
        root.addView(count)
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return root
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private class GuessAdapter(private var items: List<GuessCharacter>) : RecyclerView.Adapter<GuessVH>() {
        fun submit(list: List<GuessCharacter>) { items = list; notifyDataSetChanged() }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GuessVH {
            val ctx = parent.context
            val box = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24, 20, 24, 20)
                setBackgroundColor(Color.parseColor("#1A1A1A"))
            }
            val name = TextView(ctx).apply { setTextColor(Color.WHITE); textSize = 16f; typeface = android.graphics.Typeface.DEFAULT_BOLD }
            val meta = TextView(ctx).apply { setTextColor(Color.parseColor("#D7D0E0")); textSize = 13f }
            box.addView(name); box.addView(meta)
            val lp = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = 12; box.layoutParams = lp
            return GuessVH(box, name, meta)
        }
        override fun getItemCount(): Int = items.size
        override fun onBindViewHolder(holder: GuessVH, position: Int) {
            val item = items[position]
            holder.name.text = item.name
            val alias = if (item.aliases.isEmpty()) "" else "\nAliases: ${item.aliases.take(3).joinToString(", ")}"
            holder.meta.text = item.franchiseName + alias
        }
    }

    private class GuessVH(v: View, val name: TextView, val meta: TextView) : RecyclerView.ViewHolder(v)
}
