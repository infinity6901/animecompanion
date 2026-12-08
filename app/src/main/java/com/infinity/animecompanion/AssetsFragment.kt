package com.infinity.animecompanion

import android.app.AlertDialog
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment

class AssetsFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F0A16"))
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        val title = TextView(ctx).apply {
            text = "Recovered assets"
            setTextColor(Color.WHITE); textSize = 22f
            setPadding(dp(4), dp(4), dp(4), dp(6))
        }
        val hint = TextView(ctx).apply {
            text = "Browse files recovered from the original APK/XAPK. Tap an item to preview."
            setTextColor(Color.parseColor("#D7D0E0")); textSize = 14f
            setPadding(dp(4), 0, dp(4), dp(10))
        }
        val list = ListView(ctx)
        val items = mutableListOf<Pair<String, String>>() // label, assetPath
        fun addFolder(folder: String) {
            val files = RecoveredData.assetFiles(ctx, folder)
            for (f in files) items.add("$folder/$f" to "$folder/$f")
        }
        // root-level recovered files
        val rootFiles = listOf(
            "guess-pool.json",
            "ApothecaryWordPuzzleDailyOrder.json",
            "ApothecaryWordPuzzleValidGuesses.json",
            "recovered-manifest.json",
            "recovered-AndroidManifest.xml",
            "profile-reel.html",
            "posthog-meta.properties",
            "datadog.buildId"
        ).filter { runCatching { ctx.assets.open(it).close(); true }.getOrDefault(false) }
        rootFiles.forEach { items.add(it to it) }
        listOf("auth_landing", "chibi", "spine", "font-licenses", "dexopt").forEach { addFolder(it) }

        val labels = items.map { it.first }
        list.adapter = ArrayAdapter(ctx, android.R.layout.simple_list_item_1, labels).also { a ->
            // style text color via simple hook by overriding getView
        }
        list.adapter = object : ArrayAdapter<String>(ctx, android.R.layout.simple_list_item_1, labels) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.setTextColor(Color.parseColor("#F0EAF8"))
                v.textSize = 14f
                return v
            }
        }
        list.setOnItemClickListener { _, _, position, _ ->
            val (label, path) = items[position]
            showAsset(label, path)
        }

        root.addView(title)
        root.addView(hint)
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return root
    }

    private fun showAsset(label: String, path: String) {
        val ctx = requireContext()
        val lower = path.lowercase()
        try {
            when {
                lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> {
                    val bmp = ctx.assets.open(path).use { BitmapFactory.decodeStream(it) }
                    val iv = ImageView(ctx).apply {
                        adjustViewBounds = true
                        setImageBitmap(bmp)
                        setBackgroundColor(Color.parseColor("#111111"))
                        setPadding(dp(8), dp(8), dp(8), dp(8))
                    }
                    AlertDialog.Builder(ctx).setTitle(label).setView(android.widget.ScrollView(ctx).apply { addView(iv) }).setPositiveButton("Close", null).show()
                }
                lower.endsWith(".mp4") || lower.endsWith(".skel") || lower.endsWith(".atlas") || lower.endsWith(".list") || lower.endsWith(".prof") || lower.endsWith(".profm") -> {
                    val size = runCatching { ctx.assets.open(path).use { it.available() } }.getOrDefault(-1)
                    AlertDialog.Builder(ctx).setTitle(label)
                        .setMessage("Binary asset recovered.\n\nPath: $path\nSize (approx): $size bytes\n\nThis file is bundled in assets for reference.")
                        .setPositiveButton("Close", null).show()
                }
                else -> {
                    val text = ctx.assets.open(path).bufferedReader().use { it.readText() }
                    val textContent = if (text.length > 12000) text.take(12000) + "\n\n... (truncated)" else text
                    val tv = TextView(ctx).apply {
                        this.text = textContent
                        setTextColor(Color.parseColor("#F0EAF8"))
                        setBackgroundColor(Color.parseColor("#16101D"))
                        textSize = 12f
                        setPadding(dp(12), dp(12), dp(12), dp(12))
                        setTextIsSelectable(true)
                    }
                    AlertDialog.Builder(ctx).setTitle(label).setView(android.widget.ScrollView(ctx).apply { addView(tv) }).setPositiveButton("Close", null).show()
                }
            }
        } catch (e: Exception) {
            Toast.makeText(ctx, "Could not open: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}


