package com.infinity.animecompanion

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class ReelsFragment : Fragment() {
    private var webView: WebView? = null
    private var playerView: PlayerView? = null
    private var exoPlayer: ExoPlayer? = null
    private var videoMode: Boolean = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#101010"))
        }

        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(10))
        }
        header.addView(TextView(ctx).apply {
            text = "Reels"
            setTextColor(Color.WHITE); textSize = 26f; typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        header.addView(TextView(ctx).apply {
            text = "Recovered profile-reel experience from the original app assets."
            setTextColor(Color.parseColor("#CCFFFFFF")); textSize = 13f; setPadding(0, dp(4), 0, 0)
        })

        val controls = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(16), 0, dp(16), dp(10)) }
        val btnReel = Button(ctx).apply { text = "Profile Reel" }
        val btnPosters = Button(ctx).apply { text = "Poster Gallery" }
        controls.addView(btnReel)
        controls.addView(btnPosters)

        val container = FrameLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val pv = PlayerView(ctx).apply {
            player = exoPlayer
            useController = true
            keepScreenOn = true
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(280))
            visibility = View.GONE
        }
        playerView = pv

        val wv = WebView(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.mediaPlaybackRequiresUserGesture = false
            setBackgroundColor(Color.BLACK)
            webChromeClient = WebChromeClient()
            webViewClient = WebViewClient()
        }
        webView = wv

        val gallery = ScrollView(ctx).apply {
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        val galleryCol = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(8), dp(12), dp(16)) }
        gallery.addView(galleryCol)

        fun loadReel() {
            videoMode = true
            gallery.visibility = View.GONE
            wv.visibility = View.GONE
            pv.visibility = View.VISIBLE
            if (exoPlayer == null) {
                exoPlayer = ExoPlayer.Builder(ctx).build()
                exoPlayer?.setMediaItem(androidx.media3.common.MediaItem.fromUri("file:///android_asset/stage-dark.mp4"))
                exoPlayer?.prepare()
                exoPlayer?.playWhenReady = true
            } else {
                exoPlayer?.setMediaItem(androidx.media3.common.MediaItem.fromUri("file:///android_asset/stage-dark.mp4"))
                exoPlayer?.prepare()
                exoPlayer?.playWhenReady = true
            }
            pv.player = exoPlayer
        }
        fun loadGallery() {
            videoMode = false
            pv.visibility = View.GONE
            wv.visibility = View.GONE
            gallery.visibility = View.VISIBLE
            wv.loadUrl("file:///android_asset/profile-reel.html")
        }

        btnReel.setOnClickListener { loadReel() }
        btnPosters.setOnClickListener { loadGallery() }

        container.addView(pv)
        container.addView(wv)
        container.addView(gallery)
        root.addView(header)
        root.addView(controls)
        root.addView(container)
        loadReel()
        return root
    }

    override fun onDestroyView() {
        exoPlayer?.release()
        exoPlayer = null
        playerView = null
        webView?.apply { stopLoading(); destroy() }
        webView = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        exoPlayer?.release()
        exoPlayer = null
        super.onDestroy()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
