package com.infinity.animecompanion

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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

class BlurQuizFragment : Fragment() {
    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private var targetName: String = ""
    private var candidates: List<GuessCharacter> = emptyList()
    private var blurBitmap: Bitmap? = null
    private var score = 0
    private var attempts = 0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(color(R.color.bg)); setPadding(dp(16), dp(16), dp(16), dp(24)) }

        val title = TextView(ctx).apply { text = "Blur Quiz"; setTextColor(Color.WHITE); textSize = 24f; typeface = Typeface.DEFAULT_BOLD }
        val sub = TextView(ctx).apply { text = "Guess the character from a heavily blurred image."; setTextColor(color(R.color.text_dim)); textSize = 14f; setPadding(0, dp(6), 0, dp(12)) }
        val imageView = ImageView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(280))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(color(R.color.surface))
        }
        val status = TextView(ctx).apply { text = "New round ready."; setTextColor(Color.parseColor("#FFD6A8")); textSize = 14f; setPadding(0, dp(8), 0, dp(8)) }
        val input = EditText(ctx).apply {
            hint = "Character name"; setHintTextColor(Color.parseColor("#88FFFFFF")); setTextColor(Color.WHITE)
            setSingleLine(true); setBackgroundColor(color(R.color.surface)); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val btnRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val guessBtn = Button(ctx).apply { text = "Guess" }
        val newBtn = Button(ctx).apply { text = "New blur" }
        btnRow.addView(guessBtn); btnRow.addView(newBtn)

        root.addView(title); root.addView(sub); root.addView(imageView); root.addView(status); root.addView(input); root.addView(btnRow)

        fun newRound() {
            val pool = RecoveredData.guessPool(ctx)
            if (pool.isEmpty()) { status.text = "No recovered characters available."; return }
            val pick = pool.random()
            targetName = pick.name
            candidates = pool.shuffled().take(6).ifEmpty { pool.take(6) }
            blurBitmap = null
            exec.execute {
                val bmp = loadChibiBitmap()
                main.post {
                    if (!isAdded) return@post
                    bmp?.let { b ->
                        blurBitmap = b
                        imageView.setImageBitmap(b)
                    }
                }
            }
            status.text = "Character guess round started."
        }

        fun loadChibiBitmap(): Bitmap? = try {
            ctx.assets.open("spine/chibi_2.png").use { input -> BitmapFactory.decodeStream(input) }
        } catch (e: Exception) { null }

        guessBtn.setOnClickListener {
            val guess = input.text.toString().trim()
            attempts++
            if (guess.isEmpty()) { status.text = "Enter a character name."; return@setOnClickListener }
            val inPool = RecoveredData.guessPool(ctx).any { it.name.equals(guess, ignoreCase = true) || it.aliases.any { a -> a.equals(guess, ignoreCase = true) } }
            if (guess.equals(targetName, ignoreCase = true)) {
                score++
                status.text = "Correct! ${targetName} (${candidates.firstOrNull()?.franchiseName ?: ""})"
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

    private fun loadChibiBitmap(): Bitmap? = try {
        requireContext().assets.open("spine/chibi_2.png").use { input -> BitmapFactory.decodeStream(input) }
    } catch (e: Exception) { null }
}
