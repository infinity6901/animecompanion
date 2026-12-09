package com.infinity.animecompanion

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class MoreFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val scroll = ScrollView(ctx).apply { setBackgroundColor(color(R.color.bg)) }
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }

        root.addView(title("More"))
        root.addView(body("Anime.com Reborn - a functional companion built from recovered Anime.com assets/data, plus live anime discovery via AniList and the real anime.com site."))

        root.addView(section("Your library"))
        root.addView(card("Library tools", "Stats, encrypted backup / restore, CSV export, and import from AniList or a MyAnimeList export.") {
            parentFragmentManager.beginTransaction().replace(R.id.content, ToolsFragment()).addToBackStack(null).commit()
        })

        root.addView(section("Explore"))
        root.addView(card("Open anime.com (in-app browser)", "Full anime.com website experience inside the app.") {
            parentFragmentManager.beginTransaction().replace(R.id.content, BrowseFragment()).addToBackStack(null).commit()
        })
        root.addView(card("Open anime.com in browser", "Open the official site in your external browser.") {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.anime.com/")))
        })
        root.addView(card("Recovered reels / posters", "View recovered profile-reel and landing poster gallery.") {
            parentFragmentManager.beginTransaction().replace(R.id.content, ReelsFragment()).addToBackStack(null).commit()
        })
        root.addView(card("Recovered assets browser", "Browse files bundled from the original APK/XAPK.") {
            parentFragmentManager.beginTransaction().replace(R.id.content, AssetsFragment()).addToBackStack(null).commit()
        })
        root.addView(card("My Profile & Avatar Dress-up", "Companion avatar outfit (eye/hat/shirt/pants/shoes/full), watch stats, aura.") {
            parentFragmentManager.beginTransaction().replace(R.id.content, ProfileFragment()).addToBackStack(null).commit()
        })
        root.addView(card("Community Feed", "Local read-only feed generated from your watchlist + recovered community imagery.") {
            parentFragmentManager.beginTransaction().replace(R.id.content, FeedFragment()).addToBackStack(null).commit()
        })
        root.addView(card("Notifications", "Local notification log - list updates, quest reminders and airing alerts.") {
            parentFragmentManager.beginTransaction().replace(R.id.content, NotificationsFragment()).addToBackStack(null).commit()
        })
        root.addView(card("Messages / Direct Messages (placeholder)", "Original app had DM/chat - backend not recoverable; use in-app browser to the real site.") {
            parentFragmentManager.beginTransaction().replace(R.id.content, BrowseFragment()).addToBackStack(null).commit()
        })

        root.addView(section("Recovered content"))
        val posters = RecoveredData.authPosters(ctx).size
        val pool = RecoveredData.guessPool(ctx).size
        val answers = RecoveredData.puzzleAnswers(ctx).size
        val guesses = RecoveredData.puzzleGuesses(ctx).size
        val entries = ListStore.load(ctx).size
        root.addView(info("Summary",
            "Package: com.anime.dotcom\nVersion: 1.8.0 (208)\n\n" +
            "• Landing posters: $posters\n" +
            "• Guess-pool characters: $pool\n" +
            "• Puzzle answers: $answers\n" +
            "• Valid guess words: $guesses\n" +
            "• Your local list entries: $entries\n" +
            "• Recovered assets: profile reel HTML, chibi/spine assets, manifest/resources"
        ))

        root.addView(section("About this build"))
        root.addView(info("What works",
            "• Home with recovered Anime.com art and trending feed\n" +
            "• Discover/Search anime (live AniList public API)\n" +
            "• My List tracker (local, offline) with status/progress/score\n" +
            "• Word Puzzle (real recovered Apothecary data)\n" +
            "• Character Guess (real recovered guess pool)\n" +
            "• Reels/poster gallery from recovered assets\n" +
            "• In-app browse of the real anime.com website\n\n" +
            "Note: the original app's private backend (auth/chat/shop/notifications) is not reproducible from the APK alone; this build provides functional local + public-data alternatives and live site access."
        ))

        scroll.addView(root)
        return scroll
    }

    private fun title(t: String) = TextView(requireContext()).apply {
        text = t; setTextColor(Color.WHITE); textSize = 28f; typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(4), 0, dp(8))
    }
    private fun body(t: String) = TextView(requireContext()).apply {
        text = t; setTextColor(color(R.color.text_dim)); textSize = 14f; setPadding(0, 0, 0, dp(12))
    }
    private fun section(t: String) = TextView(requireContext()).apply {
        text = t; setTextColor(Color.WHITE); textSize = 18f; typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(10), 0, dp(10))
    }
    private fun card(title: String, body: String, onClick: () -> Unit) = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(color(R.color.surface))
        setPadding(dp(16), dp(14), dp(16), dp(14))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(10); layoutParams = lp
        isClickable = true; isFocusable = true; setOnClickListener { onClick() }
        addView(TextView(context).apply { text = title; setTextColor(color(R.color.accent)); textSize = 16f; typeface = Typeface.DEFAULT_BOLD })
        addView(TextView(context).apply { text = body; setTextColor(color(R.color.text_dim)); textSize = 13f; setPadding(0, dp(4), 0, 0) })
    }
    private fun info(title: String, body: String) = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(color(R.color.surface2))
        setPadding(dp(16), dp(14), dp(16), dp(14))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(10); layoutParams = lp
        addView(TextView(context).apply { text = title; setTextColor(Color.WHITE); textSize = 15f; typeface = Typeface.DEFAULT_BOLD })
        addView(TextView(context).apply { text = body; setTextColor(color(R.color.text_dim)); textSize = 13f; setPadding(0, dp(6), 0, 0) })
    }
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
