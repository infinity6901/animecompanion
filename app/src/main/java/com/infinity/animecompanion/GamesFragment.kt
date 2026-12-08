package com.infinity.animecompanion

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class GamesFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(color(R.color.bg)) }

        val header = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(8)) }
        header.addView(TextView(ctx).apply { text = "Games"; setTextColor(Color.WHITE); textSize = 28f; typeface = Typeface.DEFAULT_BOLD })
        header.addView(TextView(ctx).apply { text = "Playable games built from real recovered Anime.com data."; setTextColor(color(R.color.text_dim)); textSize = 13f; setPadding(0, dp(4), 0, dp(10)) })
        root.addView(header)

        val tabs = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(16), 0, dp(16), dp(8)) }
        val bPuzzle = Button(ctx).apply { text = "Word Puzzle" }
        val bGuess = Button(ctx).apply { text = "Character Guess" }
        val bBlur = Button(ctx).apply { text = "Blur Quiz" }
        val bQuote = Button(ctx).apply { text = "Quote Quiz" }
        val bReel = Button(ctx).apply { text = "Reel / Posters" }
        tabs.addView(bPuzzle); tabs.addView(bGuess); tabs.addView(bBlur); tabs.addView(bQuote); tabs.addView(bReel)
        root.addView(tabs)

        val container = FrameLayout(ctx)
        val containerId = View.generateViewId()
        container.id = containerId
        container.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        root.addView(container)

        fun show(child: Fragment) {
            childFragmentManager.beginTransaction().replace(containerId, child).commit()
        }
        bPuzzle.setOnClickListener { show(PuzzleFragment()) }
        bGuess.setOnClickListener { show(GuessFragment()) }
        bBlur.setOnClickListener { show(BlurQuizFragment()) }
        bQuote.setOnClickListener { show(QuoteQuizFragment()) }
        bReel.setOnClickListener { show(ReelsFragment()) }

        if (savedInstanceState == null) show(PuzzleFragment())
        return root
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
