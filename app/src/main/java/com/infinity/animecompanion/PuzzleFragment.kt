package com.infinity.animecompanion

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment

class PuzzleFragment : Fragment() {
    private var answers: List<String> = emptyList()
    private var valid: Set<String> = emptySet()
    private var target: String = "HERBS"
    private var attempts: MutableList<String> = mutableListOf()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        answers = RecoveredData.puzzleAnswers(ctx)
        valid = RecoveredData.puzzleGuesses(ctx).toMutableSet().also { set -> answers.forEach { set.add(it) } }
        target = answers.firstOrNull() ?: "HERBS"

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F0A16"))
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }
        val title = TextView(ctx).apply {
            text = "Apothecary Word Puzzle"
            setTextColor(Color.WHITE); textSize = 22f
        }
        val subtitle = TextView(ctx).apply {
            text = "Recovered puzzle data from Anime.com. Guess the 5-letter word."
            setTextColor(Color.parseColor("#D7D0E0")); textSize = 14f
            setPadding(0, dp(6), 0, dp(12))
        }
        val status = TextView(ctx).apply {
            setTextColor(Color.parseColor("#F0EAF8")); textSize = 14f
            setPadding(0, 0, 0, dp(8))
        }
        val grid = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val input = EditText(ctx).apply {
            hint = "Enter 5 letters"; setHintTextColor(Color.parseColor("#88FFFFFF"))
            setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#221A2E"))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            filters = arrayOf(android.text.InputFilter.LengthFilter(5))
            isSingleLine = true
        }
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val submit = Button(ctx).apply { text = "Guess" }
        val newBtn = Button(ctx).apply { text = "New Word" }
        val reveal = Button(ctx).apply { text = "Reveal" }
        row.addView(submit)
        row.addView(newBtn)
        row.addView(reveal)

        fun refreshGrid() {
            grid.removeAllViews()
            for (word in attempts) {
                val line = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_HORIZONTAL }
                for (i in 0 until 5) {
                    val ch = word[i].toString()
                    val tv = TextView(ctx).apply {
                        text = ch
                        gravity = Gravity.CENTER
                        textSize = 20f
                        setTextColor(Color.WHITE)
                        setPadding(0, dp(10), 0, dp(10))
                        layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }
                        setBackgroundColor(when {
                            target[i] == word[i] -> Color.parseColor("#2E7D5B")
                            target.contains(word[i]) -> Color.parseColor("#A07A1A")
                            else -> Color.parseColor("#3A3147")
                        })
                    }
                    line.addView(tv)
                }
                grid.addView(line)
            }
            status.text = "Attempts: ${attempts.size}/6  •  Answer pool: ${answers.size} words"
        }

        fun reset(newTarget: String? = null) {
            attempts.clear()
            target = newTarget ?: (answers.randomOrNull() ?: "HERBS")
            input.setText("")
            status.text = "Attempts: 0/6  •  Answer pool: ${answers.size} words"
            refreshGrid()
        }

        submit.setOnClickListener {
            val guess = input.text.toString().trim().uppercase()
            if (guess.length != 5) { Toast.makeText(ctx, "Enter a 5-letter word", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            if (attempts.size >= 6) { Toast.makeText(ctx, "No more tries. Start a new word.", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            if (valid.isNotEmpty() && !valid.contains(guess)) { Toast.makeText(ctx, "Not in recovered word list", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            attempts.add(guess)
            input.setText("")
            refreshGrid()
            when {
                guess == target -> Toast.makeText(ctx, "Correct! $target", Toast.LENGTH_LONG).show()
                attempts.size >= 6 -> Toast.makeText(ctx, "Out of tries. Word was $target", Toast.LENGTH_LONG).show()
            }
        }
        newBtn.setOnClickListener { reset() }
        reveal.setOnClickListener { Toast.makeText(ctx, "Answer: $target", Toast.LENGTH_SHORT).show() }

        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(grid)
        root.addView(input, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        root.addView(row)
        reset(target)
        return android.widget.ScrollView(ctx).apply { addView(root) }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

