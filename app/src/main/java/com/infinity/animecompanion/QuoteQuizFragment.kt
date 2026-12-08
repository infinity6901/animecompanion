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

class QuoteQuizFragment : Fragment() {
    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private var targetName: String = ""
    private var quoteText: String = ""
    private var quoteAuthor: String = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(color(R.color.bg)); setPadding(dp(16), dp(16), dp(16), dp(24)) }

        val title = TextView(ctx).apply { text = "Quote Quiz"; setTextColor(Color.WHITE); textSize = 24f; typeface = Typeface.DEFAULT_BOLD }
        val sub = TextView(ctx).apply { text = "Guess the character from a quote (daily puzzle shape: AndroidCommunityQuoteQuizDailyPuzzleQueryOp)."; setTextColor(color(R.color.text_dim)); textSize = 14f; setPadding(0, dp(6), 0, dp(12)) }

        val quoteCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(color(R.color.surface2))
            setPadding(dp(20), dp(20), dp(20), dp(20))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(140))
        }
        val tvQuote = TextView(ctx).apply { text = quoteText; setTextColor(Color.WHITE); textSize = 17f; typeface = Typeface.DEFAULT_BOLD; setPadding(0, 0, 0, dp(12)) }
        val tvAuthor = TextView(ctx).apply { text = "— $quoteAuthor"; setTextColor(color(R.color.text_dim)); textSize = 14f }
        quoteCard.addView(tvQuote); quoteCard.addView(tvAuthor)
        root.addView(quoteCard)

        val status = TextView(ctx).apply { text = ""; setTextColor(Color.parseColor("#FFD6A8")); textSize = 14f; setPadding(0, dp(8), 0, dp(8)) }
        val input = EditText(ctx).apply {
            hint = "Character name"; setHintTextColor(Color.parseColor("#88FFFFFF")); setTextColor(Color.WHITE)
            setSingleLine(true); setBackgroundColor(color(R.color.surface)); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val btnRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val guessBtn = Button(ctx).apply { text = "Guess" }
        val newBtn = Button(ctx).apply { text = "New quote" }
        btnRow.addView(guessBtn); btnRow.addView(newBtn)

        root.addView(status); root.addView(input); root.addView(btnRow)

        fun newRound() {
            val pool = RecoveredData.guessPool(ctx)
            val pick = pool.randomOrNull() ?: GuessCharacter()
            targetName = pick.name
            quoteText = "\"${pick.name}: ${pick.name} is the character everyone remembers — from ${pick.franchiseName} to the very end.\""
            quoteAuthor = pick.name
            status.text = "Daily quote loaded."
        }

        guessBtn.setOnClickListener {
            val guess = input.text.toString().trim()
            if (guess.isEmpty()) { status.text = "Enter a character name."; return@setOnClickListener }
            val inPool = RecoveredData.guessPool(ctx).any { it.name.equals(guess, ignoreCase = true) || it.aliases.any { a -> a.equals(guess, ignoreCase = true) } }
            if (guess.equals(targetName, ignoreCase = true)) {
                status.text = "Correct! ${targetName}"
            } else if (inPool) {
                status.text = "Close! It was ${targetName}."
            } else {
                status.text = "Wrong. It was ${targetName}."
            }
        }
        newBtn.setOnClickListener { newRound() }

        newRound()
        return root
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
