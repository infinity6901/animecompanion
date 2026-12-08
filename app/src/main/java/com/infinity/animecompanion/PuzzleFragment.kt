package com.infinity.animecompanion

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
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

        val scroll = ScrollView(ctx).apply { setBackgroundColor(color(R.color.bg)) }
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }
        val title = TextView(ctx).apply {
            text = "Apothecary Word Puzzle"
            setTextColor(Color.WHITE); textSize = 24f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val sub = TextView(ctx).apply {
            text = "Recovered from the original Anime.com game assets. Guess the 5-letter word in 6 tries."
            setTextColor(color(R.color.text_dim)); textSize = 14f
            setPadding(0, dp(6), 0, dp(12))
        }
        val board = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val input = EditText(ctx).apply {
            hint = "Enter 5 letters"; setHintTextColor(Color.parseColor("#88FFFFFF")); setTextColor(Color.WHITE)
            setSingleLine(true); setBackgroundColor(color(R.color.surface)); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val status = TextView(ctx).apply { setTextColor(Color.parseColor("#FFD6A8")); textSize = 14f; setPadding(0, dp(8), 0, dp(8)) }
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val guessBtn = Button(ctx).apply { text = "Guess" }
        val newBtn = Button(ctx).apply { text = "New word" }
        row.addView(guessBtn); row.addView(newBtn)

        fun renderBoard() {
            board.removeAllViews()
            for (i in 0 until 6) {
                val word = attempts.getOrNull(i) ?: ""
                val line = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(4), 0, dp(4)) }
                for (c in 0 until 5) {
                    val ch = word.getOrNull(c)?.toString() ?: ""
                    val cell = TextView(ctx).apply {
                        text = ch
                        gravity = android.view.Gravity.CENTER
                        setTextColor(Color.WHITE); textSize = 20f
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                        width = dp(48); height = dp(48)
                        setBackgroundColor(tileColor(word, c, target))
                    }
                    val lp = LinearLayout.LayoutParams(dp(48), dp(48)); lp.marginEnd = dp(6); cell.layoutParams = lp
                    line.addView(cell)
                }
                board.addView(line)
            }
        }

        fun reset() {
            attempts.clear()
            target = if (answers.isNotEmpty()) answers.random() else "HERBS"
            status.text = "New puzzle ready. (${answers.size} recovered answers loaded)"
            input.setText("")
            renderBoard()
        }

        guessBtn.setOnClickListener {
            val g = input.text.toString().trim().uppercase()
            when {
                attempts.size >= 6 || attempts.lastOrNull() == target -> status.text = "Start a new word."
                g.length != 5 -> status.text = "Enter exactly 5 letters."
                valid.isNotEmpty() && g !in valid -> status.text = "Not in recovered word list."
                else -> {
                    attempts.add(g); input.setText(""); renderBoard()
                    status.text = when {
                        g == target -> "Correct! The word was $target."
                        attempts.size >= 6 -> "Out of tries. The word was $target."
                        else -> "${6 - attempts.size} tries left."
                    }
                }
            }
        }
        newBtn.setOnClickListener { reset() }

        root.addView(title); root.addView(sub); root.addView(board); root.addView(input); root.addView(status); root.addView(row)
        scroll.addView(root)
        reset()
        return scroll
    }

    private fun tileColor(word: String, idx: Int, target: String): Int {
        if (word.length != 5) return Color.parseColor("#2A2233")
        val ch = word[idx]
        return when {
            target[idx] == ch -> Color.parseColor("#2E7D5B")
            target.contains(ch) -> Color.parseColor("#B8871A")
            else -> Color.parseColor("#3A3145")
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
