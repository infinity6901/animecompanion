package com.infinity.animecompanion

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment

class HomeFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
            setBackgroundColor(Color.parseColor("#0F0A16"))
        }
        val hero = ImageView(ctx).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageDrawable(null)
            val poster = RecoveredData.authPosters(ctx).firstOrNull()
            if (poster != null) {
                runCatching { ctx.assets.open("auth_landing/$poster").use { input -> setImageBitmap(android.graphics.BitmapFactory.decodeStream(input)) } }
            } else {
                setImageResource(R.drawable.app_icon)
            }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(260))
        }
        val title = TextView(ctx).apply {
            text = getString(R.string.about_title)
            setTextColor(Color.WHITE)
            textSize = 24f
            gravity = Gravity.START
            setPadding(0, dp(16), 0, dp(8))
        }
        val body = TextView(ctx).apply {
            text = getString(R.string.about_body)
            setTextColor(Color.parseColor("#D7D0E0"))
            textSize = 15f
        }
        val stats = TextView(ctx).apply {
            val pool = RecoveredData.guessPool(ctx).size
            val answers = RecoveredData.puzzleAnswers(ctx).size
            val guesses = RecoveredData.puzzleGuesses(ctx).size
            val posters = RecoveredData.authPosters(ctx).size
            text = "Recovered content\n\n• Guess-pool characters: $pool\n• Word puzzle answers: $answers\n• Valid puzzle guesses: $guesses\n• Auth landing posters: $posters\n\nSource package: com.anime.dotcom (v1.8.0, recovered via jadx)."
            setTextColor(Color.parseColor("#F0EAF8"))
            textSize = 15f
            setPadding(0, dp(20), 0, 0)
        }
        root.addView(hero)
        root.addView(title)
        root.addView(body)
        root.addView(stats)
        return android.widget.ScrollView(ctx).apply { addView(root) }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
