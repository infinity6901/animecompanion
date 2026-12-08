package com.infinity.animecompanion

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class ProfileFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(color(R.color.bg)); setPadding(dp(16), dp(16), dp(16), dp(24)) }

        val title = TextView(ctx).apply { text = "Profile"; setTextColor(Color.WHITE); textSize = 28f; typeface = Typeface.DEFAULT_BOLD }
        val sub = TextView(ctx).apply { text = "Your recovered companion profile - avatar dress-up + watch stats + aura."; setTextColor(color(R.color.text_dim)); textSize = 14f; setPadding(0, dp(6), 0, dp(12)) }

        val avatarCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(color(R.color.surface2))
            setPadding(dp(20), dp(20), dp(20), dp(20))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(300))
        }
        val avatarImg = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(120), dp(120))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.BLACK)
        }
        avatarImg.setImageResource(R.drawable.avatar_category_full_outfit)
        val avatarName = TextView(ctx).apply { text = "You"; setTextColor(Color.WHITE); textSize = 20f; typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(10), 0, 0) }
        avatarCard.addView(avatarImg); avatarCard.addView(avatarName)
        root.addView(avatarCard)

        val stats = TextView(ctx).apply {
            text = buildStatsText(ctx)
            setTextColor(Color.WHITE); textSize = 16f; typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(14), 0, 0)
        }
        root.addView(stats)

        val aura = TextView(ctx).apply {
            text = "Aura level 1 - recovering... (mock progression from AuraLevelSnapshot)"
            setTextColor(Color.parseColor("#FFD6A8")); textSize = 14f
            setPadding(0, dp(6), 0, dp(12))
        }
        root.addView(aura)

        val taste = TextView(ctx).apply {
            text = "Taste axes: recovering..."
            setTextColor(color(R.color.text_dim)); textSize = 14f
            setPadding(0, dp(6), 0, dp(12))
        }
        root.addView(taste)

        val btn = Button(ctx).apply { text = "Dress up avatar" }
        btn.setOnClickListener {
            // Cycle through full-outfit presets
            val presets = listOf(R.drawable.avatar_category_full_outfit, R.drawable.avatar_category_full_outfit)
            avatarImg.setImageResource(presets[0])
        }
        root.addView(btn)

        return root
    }

    private fun buildStatsText(ctx: Context): String {
        val entries = ListStore.load(ctx)
        val watching = entries.count { it.status == "WATCHING" }
        val completed = entries.count { it.status == "COMPLETED" }
        val eps = entries.sumOf { it.progress }
        return "${entries.size} entries • $watching watching • $completed completed • $eps episodes logged"
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
