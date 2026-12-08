package com.infinity.animecompanion

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import com.google.gson.Gson

class AnimeDetailFragment : DialogFragment() {

    companion object {
        private const val ARG_ITEM = "item"
        fun newInstance(item: AnimeItem): AnimeDetailFragment {
            return AnimeDetailFragment().apply { arguments = Bundle().apply { putString(ARG_ITEM, Gson().toJson(item)) } }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val d = Dialog(requireContext(), R.style.DialogWindowTheme)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        return d
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val item = runCatching { Gson().fromJson(requireArguments().getString(ARG_ITEM), AnimeItem::class.java) }.getOrNull() ?: AnimeItem()
        val scroll = ScrollView(ctx).apply { setBackgroundColor(ContextCompat.getColor(ctx, R.color.bg)) }
        val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

        val banner = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.surface))
        }
        val imgUrl = item.bannerImage.takeIf { it.isNotBlank() } ?: item.coverImage
        ImageLoader.load(banner, imgUrl)
        root.addView(banner)

        val content = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }

        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val cover = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(110), dp(160))
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        ImageLoader.load(cover, item.coverImage)
        row.addView(cover)
        val metaCol = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        metaCol.addView(TextView(ctx).apply { text = item.title; setTextColor(Color.WHITE); textSize = 22f; typeface = Typeface.DEFAULT_BOLD })
        val meta = listOfNotNull(item.format.takeIf { it.isNotBlank() }, item.status.replace("_", " ").takeIf { it.isNotBlank() }, item.seasonYear?.toString(), item.season.takeIf { it.isNotBlank() }, item.episodes?.let { "$it eps" }).joinToString(" \u2022 ")
        metaCol.addView(TextView(ctx).apply { text = meta; setTextColor(ContextCompat.getColor(ctx, R.color.text_dim)); textSize = 13f; setPadding(0, dp(6), 0, 0) })
        if (item.averageScore != null) metaCol.addView(TextView(ctx).apply { text = "Score: ${item.averageScore}%"; setTextColor(Color.parseColor("#7CFFB2")); textSize = 14f; setPadding(0, dp(6), 0, 0) })
        metaCol.addView(TextView(ctx).apply { text = item.genres.joinToString(" \u2022 "); setTextColor(Color.parseColor("#D7B8FF")); textSize = 13f; setPadding(0, dp(8), 0, 0) })
        if (item.nextAiringEpisode.isNotBlank()) {
            metaCol.addView(TextView(ctx).apply { text = "Next: ${item.nextAiringEpisode}"; setTextColor(Color.parseColor("#FFB300")); textSize = 13f; setPadding(0, dp(6), 0, 0) })
        }
        if (item.seasonYear != null || item.season.isNotBlank()) {
            metaCol.addView(TextView(ctx).apply { text = "Season ${item.season.takeIf { it.isNotBlank() } ?: item.seasonYear?.toString()}"; setTextColor(Color.parseColor("#D7B8FF")); textSize = 13f; setPadding(0, dp(6), 0, 0) })
        }
        row.addView(metaCol)
        content.addView(row)

        // Season / episode rail (shaped to AndroidShowsBrowse season fields)
        content.addView(TextView(ctx).apply { text = "Seasons & episodes"; setTextColor(Color.WHITE); textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(20), 0, dp(10)) })
        val seasonRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(10)) }
        val seasonCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(color(R.color.surface))
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        seasonCard.addView(TextView(ctx).apply { text = "Seasons"; setTextColor(color(R.color.text_dim)); textSize = 12f; setPadding(0, 0, 0, dp(4)) })
        seasonCard.addView(TextView(ctx).apply { text = item.seasonYear?.toString() ?: "—"; setTextColor(Color.WHITE); textSize = 20f; typeface = Typeface.DEFAULT_BOLD })
        seasonCard.addView(TextView(ctx).apply { text = if (item.episodes != null) "${item.episodes} episodes" else "—"; setTextColor(color(R.color.text_dim)); textSize = 13f; setPadding(0, dp(4), 0, 0) })
        seasonRow.addView(seasonCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val voteCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(color(R.color.surface))
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        voteCard.addView(TextView(ctx).apply { text = "User score"; setTextColor(color(R.color.text_dim)); textSize = 12f; setPadding(0, 0, 0, dp(4)) })
        voteCard.addView(TextView(ctx).apply { text = item.averageScore?.let { "$it%" } ?: "—"; setTextColor(Color.parseColor("#7CFFB2")); textSize = 20f; typeface = Typeface.DEFAULT_BOLD })
        voteCard.addView(TextView(ctx).apply { text = "AniList community score"; setTextColor(color(R.color.text_dim)); textSize = 12f; setPadding(0, dp(4), 0, 0) })
        seasonRow.addView(voteCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(seasonRow)

        // Three-by-three character grid placeholder (shaped to recovered AndroidThreeByThreeCharacterShows)
        content.addView(TextView(ctx).apply { text = "Three by three"; setTextColor(Color.WHITE); textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(20), 0, dp(10)) })
        val threeByThree = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        repeat(3) { i ->
            val cell = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(color(R.color.surface2))
                setPadding(dp(8), dp(8), dp(8), dp(8))
                val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); lp.marginEnd = dp(8); layoutParams = lp
            }
            cell.addView(ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(100))
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(color(R.color.surface))
                setImageResource(R.drawable.ic_tab_home)
            })
            cell.addView(TextView(ctx).apply { text = "Character ${i + 1}"; setTextColor(Color.WHITE); textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(6), 0, 0) })
            cell.addView(TextView(ctx).apply { text = "Recovered slot"; setTextColor(color(R.color.text_dim)); textSize = 11f; setPadding(0, dp(2), 0, 0) })
            threeByThree.addView(cell)
        }
        content.addView(threeByThree)
        content.addView(TextView(ctx).apply { text = "Character grid shows the three shows most associated with each character (recovered AndroidThreeByThreeCharacterShows shape). Full data requires the original backend."; setTextColor(color(R.color.text_dim)); textSize = 11f; setPadding(0, dp(6), 0, dp(8)) })

        // List controls
        content.addView(TextView(ctx).apply { text = "Your list"; setTextColor(Color.WHITE); textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(20), 0, dp(10)) })
        val existing = ListStore.get(ctx, item.id)
        val statusSpinner = Spinner(ctx)
        val statuses = listOf("WATCHING", "PLANNING", "COMPLETED", "ON_HOLD", "DROPPED")
        val labels = listOf("Watching", "Planning", "Completed", "On Hold", "Dropped")
        statusSpinner.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, labels)
        val sel = statuses.indexOf(existing?.status ?: "PLANNING").let { if (it >= 0) it else 1 }
        statusSpinner.setSelection(sel)

        val progressInput = EditText(ctx).apply {
            hint = "Episodes watched"; setHintTextColor(Color.parseColor("#88FFFFFF")); setTextColor(Color.WHITE)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText((existing?.progress ?: 0).toString())
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.surface))
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val scoreInput = EditText(ctx).apply {
            hint = "Score (0-10)"; setHintTextColor(Color.parseColor("#88FFFFFF")); setTextColor(Color.WHITE)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText((existing?.score ?: 0).toString())
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.surface))
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val notesInput = EditText(ctx).apply {
            hint = "Notes"; setHintTextColor(Color.parseColor("#88FFFFFF")); setTextColor(Color.WHITE)
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.surface))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setText(existing?.notes ?: "")
        }

        content.addView(label("Status")); content.addView(statusSpinner)
        content.addView(label("Progress")); content.addView(progressInput)
        content.addView(label("Score")); content.addView(scoreInput)
        content.addView(label("Notes")); content.addView(notesInput)

        val btnRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(14), 0, 0) }
        val save = Button(ctx).apply { text = if (existing == null) "Add to My List" else "Save" }
        val remove = Button(ctx).apply { text = "Remove"; visibility = if (existing == null) View.GONE else View.VISIBLE }
        val openWeb = Button(ctx).apply { text = "AniList page" }
        val openSite = Button(ctx).apply { text = "anime.com site" }
        btnRow.addView(save); btnRow.addView(remove); btnRow.addView(openWeb); btnRow.addView(openSite)
        content.addView(btnRow)

        save.setOnClickListener {
            val entry = ListEntry(
                animeId = item.id,
                title = item.title,
                coverImage = item.coverImage,
                bannerImage = item.bannerImage,
                totalEpisodes = item.episodes,
                status = statuses[statusSpinner.selectedItemPosition],
                progress = progressInput.text.toString().toIntOrNull() ?: 0,
                score = scoreInput.text.toString().toIntOrNull()?.coerceIn(0, 10) ?: 0,
                notes = notesInput.text.toString()
            )
            ListStore.upsert(ctx, entry)
            Toast.makeText(ctx, "Saved to My List", Toast.LENGTH_SHORT).show()
            dismiss()
        }
        remove.setOnClickListener {
            ListStore.remove(ctx, item.id)
            Toast.makeText(ctx, "Removed from My List", Toast.LENGTH_SHORT).show()
            dismiss()
        }
        openWeb.setOnClickListener {
            val url = item.siteUrl.ifBlank { "https://anilist.co/anime/${item.id}" }
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
        openSite.setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.anime.com/")))
        }

        val close = Button(ctx).apply { text = "Close"; setOnClickListener { dismiss() } }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(8); content.addView(close, lp)

        root.addView(content)
        scroll.addView(root)
        return scroll
    }

    private fun label(t: String) = TextView(requireContext()).apply {
        text = t; setTextColor(ContextCompat.getColor(requireContext(), R.color.text_dim)); textSize = 13f
        setPadding(0, dp(10), 0, dp(4))
    }
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
