package com.infinity.animecompanion

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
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
            setBackgroundColor(Color.parseColor("#0F0A16"))
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        val hintLabel = TextView(ctx).apply {
            text = "Recovered guess pool (${all.size} characters). Search by name, alias, or franchise."
            setTextColor(Color.parseColor("#D7D0E0"))
            textSize = 14f
            setPadding(dp(4), dp(4), dp(4), dp(10))
        }
        val search = EditText(ctx).apply {
            hint = "Search character..."
            setHintTextColor(Color.parseColor("#88FFFFFF"))
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#221A2E"))
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        val list = RecyclerView(ctx).apply {
            layoutManager = LinearLayoutManager(ctx)
            adapter = this@GuessFragment.adapter
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim()?.lowercase().orEmpty()
                val filtered = if (q.isEmpty()) all else all.filter { c ->
                    c.name.lowercase().contains(q) || c.franchiseName.lowercase().contains(q) || c.slug.contains(q) || c.aliases.any { it.lowercase().contains(q) }
                }
                adapter.submit(filtered)
            }
        })
        root.addView(hintLabel)
        root.addView(search, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return root
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

class GuessAdapter(private var items: List<GuessCharacter>) : RecyclerView.Adapter<GuessVH>() {
    fun submit(list: List<GuessCharacter>) { items = list; notifyDataSetChanged() }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GuessVH {
        val ctx = parent.context
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx,12), dp(ctx,10), dp(ctx,12), dp(ctx,10))
            setBackgroundColor(Color.parseColor("#1A1324"))
            val lp = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = dp(ctx,8); layoutParams = lp
        }
        val name = TextView(ctx).apply { setTextColor(Color.WHITE); textSize = 17f; id = View.generateViewId() }
        val meta = TextView(ctx).apply { setTextColor(Color.parseColor("#C9BED8")); textSize = 13f; id = View.generateViewId() }
        card.addView(name); card.addView(meta)
        return GuessVH(card, name, meta)
    }
    override fun getItemCount() = items.size
    override fun onBindViewHolder(holder: GuessVH, position: Int) {
        val c = items[position]
        holder.name.text = c.name
        val alias = if (c.aliases.isEmpty()) "" else " • Aliases: ${c.aliases.joinToString(", ")}"
        holder.meta.text = "${c.franchiseName} (${c.slug})$alias"
    }
    private fun dp(ctx: android.content.Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()
}
class GuessVH(v: View, val name: TextView, val meta: TextView) : RecyclerView.ViewHolder(v)

