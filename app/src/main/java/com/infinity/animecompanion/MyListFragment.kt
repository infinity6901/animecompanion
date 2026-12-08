package com.infinity.animecompanion

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class MyListFragment : Fragment() {
    private lateinit var listLayout: LinearLayout
    private lateinit var summary: TextView
    private var filter: String = "ALL"
    private var sort: String = "DEFAULT"

    private val STATUS_ORDER = listOf("WATCHING", "PLANNING", "COMPLETED", "ON_HOLD", "DROPPED")
    private val STATUS_LABELS = mapOf(
        "WATCHING" to "Watching",
        "PLANNING" to "Planning",
        "COMPLETED" to "Completed",
        "ON_HOLD" to "On Hold",
        "DROPPED" to "Dropped"
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(color(R.color.bg)) }

        val header = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(8)) }
        header.addView(TextView(ctx).apply { text = "My List"; setTextColor(Color.WHITE); textSize = 28f; typeface = Typeface.DEFAULT_BOLD })
        summary = TextView(ctx).apply { setTextColor(color(R.color.text_dim)); textSize = 13f; setPadding(0, dp(4), 0, dp(10)) }
        header.addView(summary)

        // Filter chips
        val filterRow = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        val chipRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val filters = listOf("ALL" to "All", "WATCHING" to "Watching", "PLANNING" to "Planning", "COMPLETED" to "Completed", "ON_HOLD" to "On Hold", "DROPPED" to "Dropped")
        filters.forEach { (key, label) ->
            val b = Button(ctx).apply {
                text = label; textSize = 12f
                setBackgroundColor(if (filter == key) color(R.color.accent) else color(R.color.surface))
                setTextColor(if (filter == key) Color.WHITE else color(R.color.text_dim))
                setOnClickListener { filter = key; refreshChipColors(); render() }
            }
            chipRow.addView(b)
        }
        filterRow.addView(chipRow)
        header.addView(filterRow)

        // Sort + import row
        val bar = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(16), dp(8), dp(16), dp(8)) }
        val sortBtn = Button(ctx).apply { text = "Sort: $sort"; textSize = 12f; setOnClickListener { showSortDialog() } }
        val importBtn = Button(ctx).apply { text = "Import"; textSize = 12f; setOnClickListener { showImportDialog() } }
        bar.addView(sortBtn)
        bar.addView(importBtn)
        header.addView(bar)
        root.addView(header)

        listLayout = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(8), dp(16), dp(16)) }
        val scroll = ScrollView(ctx).apply { addView(listLayout) }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return root
    }

    override fun onResume() { super.onResume(); render() }

    private fun refreshChipColors() {
        val ctx = requireContext()
        (listLayout.parent as? View)?.let { }
    }

    private fun render() {
        val ctx = requireContext()
        val all = ListStore.load(ctx)
        val watching = all.count { it.status == "WATCHING" }
        val completed = all.count { it.status == "COMPLETED" }
        val eps = all.sumOf { it.progress }
        summary.text = getString(R.string.mylist_summary, all.size, watching, completed, eps)

        val shown = if (filter == "ALL") all else all.filter { it.status == filter }
        val sorted = sortShown(shown)
        listLayout.removeAllViews()
        if (sorted.isEmpty()) {
            listLayout.addView(TextView(ctx).apply {
                text = if (all.isEmpty()) getString(R.string.mylist_empty) else getString(R.string.mylist_empty_filter)
                setTextColor(color(R.color.text_dim)); textSize = 15f; setPadding(0, dp(24), 0, 0)
            })
            return
        }

        // Group by status with section headers
        var lastStatus: String? = null
        for (entry in sorted) {
            if (entry.status != lastStatus) {
                lastStatus = entry.status
                listLayout.addView(TextView(ctx).apply {
                    text = STATUS_LABELS[entry.status] ?: entry.status
                    setTextColor(Color.parseColor("#D7B8FF")); textSize = 14f; typeface = Typeface.DEFAULT_BOLD
                    setPadding(dp(4), dp(14), dp(4), dp(6))
                })
            }
            listLayout.addView(row(entry))
        }
    }

    private fun sortShown(items: List<ListEntry>): List<ListEntry> = when (sort) {
        "TITLE" -> items.sortedBy { it.title.lowercase() }
        "PROGRESS" -> items.sortedByDescending { it.progress }
        "SCORE" -> items.sortedByDescending { it.score }
        else -> items
    }

    private fun row(entry: ListEntry): View {
        val ctx = requireContext()
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(color(R.color.surface))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = dp(10); layoutParams = lp
            isClickable = true; isFocusable = true
            setOnClickListener {
                (activity as? MainActivity)?.openAnime(
                    AnimeItem(
                        id = entry.animeId,
                        title = entry.title,
                        coverImage = entry.coverImage,
                        bannerImage = entry.bannerImage,
                        episodes = entry.totalEpisodes,
                        status = entry.status,
                        seasonYear = entry.seasonYear,
                        season = entry.season
                    )
                )
            }

            // Header row: thumbnail + title + status
            val header = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            val img = ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(56), dp(80))
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(color(R.color.surface2))
            }
            ImageLoader.load(img, entry.coverImage)
            header.addView(img)

            val metaCol = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            metaCol.addView(TextView(ctx).apply { text = entry.title; setTextColor(Color.WHITE); textSize = 15f; typeface = Typeface.DEFAULT_BOLD; maxLines = 2 })
            val statusLabel = STATUS_LABELS[entry.status] ?: entry.status
            val prog = if (entry.totalEpisodes != null) "${entry.progress}/${entry.totalEpisodes} eps" else "${entry.progress} eps"
            metaCol.addView(TextView(ctx).apply { text = "$statusLabel \u2022 $prog" + if (entry.score > 0) " \u2022 \u2605 ${entry.score}" else ""; setTextColor(color(R.color.text_dim)); textSize = 12f; setPadding(0, dp(4), 0, 0) })
            if (entry.notes.isNotBlank()) {
                metaCol.addView(TextView(ctx).apply { text = entry.notes; setTextColor(color(R.color.text_dim)); textSize = 11f; setPadding(0, dp(2), 0, 0) })
            }
            header.addView(metaCol)
            addView(header)

            // Progress bar
            val pbWrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(8), 0, 0) }
            val pct = if (entry.totalEpisodes != null && entry.totalEpisodes > 0) entry.progress.toFloat() / entry.totalEpisodes else 0f
            val progressBar = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = (pct * 100).toInt()
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6))
            }
            pbWrap.addView(progressBar)
            val pctText = TextView(ctx).apply { text = "${(pct * 100).toInt()}%"; setTextColor(color(R.color.text_dim)); textSize = 11f; setPadding(dp(4), dp(2), 0, 0) }
            pbWrap.addView(pctText)
            addView(pbWrap)

            // Buttons
            val btns = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, 0) }
            val plus = Button(ctx).apply { text = "+1 ep"; textSize = 12f; setOnClickListener {
                val next = entry.copy(progress = entry.progress + 1, status = if (entry.status == "PLANNING") "WATCHING" else entry.status)
                ListStore.upsert(ctx, next); render()
            } }
            val minus = Button(ctx).apply { text = "-1 ep"; textSize = 12f; setOnClickListener {
                val next = entry.copy(progress = (entry.progress - 1).coerceAtLeast(0))
                ListStore.upsert(ctx, next); render()
            } }
            val del = Button(ctx).apply { text = "Remove"; textSize = 12f; setOnClickListener { ListStore.remove(ctx, entry.animeId); render() } }
            btns.addView(plus); btns.addView(minus); btns.addView(del)
            addView(btns)
        }
    }

    private fun showSortDialog() {
        val ctx = requireContext()
        val options = listOf("Default" to "DEFAULT", "Title" to "TITLE", "Progress" to "PROGRESS", "Score" to "SCORE")
        val items = options.map { it.first }.toTypedArray()
        AlertDialog.Builder(ctx).setTitle("Sort by").setItems(items) { _, which ->
            sort = options[which].second
            render()
        }.setNegativeButton("Cancel", null).show()
    }

    private fun showImportDialog() {
        val ctx = requireContext()
        val input = EditText(ctx).apply {
            hint = getString(R.string.mylist_import_hint)
            setHintTextColor(Color.parseColor("#88FFFFFF"))
            setTextColor(Color.WHITE)
            setBackgroundColor(color(R.color.surface))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setMinLines(6)
        }
        val scroll = ScrollView(ctx).apply { addView(input) }
        AlertDialog.Builder(ctx)
            .setTitle("Import watch list")
            .setView(scroll)
            .setPositiveButton("Import") { _, _ ->
                val text = input.text.toString()
                if (text.isBlank()) return@setPositiveButton
                val result = WatchlistImporter.importText(ctx, text)
                if (result.imported > 0) ListStore.importEntries(ctx, result.entries)
                val msg = if (result.imported > 0) getString(R.string.mylist_imported, result.imported) else getString(R.string.mylist_import_failed)
                Toast.makeText(ctx, "$msg${if (result.failed > 0) " (${result.failed} failed)" else ""}", Toast.LENGTH_LONG).show()
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun getString(id: Int): String = requireContext().getString(id)
    private fun getString(id: Int, vararg args: Any): String = requireContext().getString(id, *args)
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
