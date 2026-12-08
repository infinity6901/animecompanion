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
import androidx.fragment.app.Fragment

class ReelsFragment : Fragment() {
    private var webView: WebView? = null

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
            gallery.visibility = View.GONE
            wv.visibility = View.VISIBLE
            // load the recovered html from assets
            wv.loadUrl("file:///android_asset/profile-reel.html")
        }
        fun loadGallery() {
            wv.visibility = View.GONE
            gallery.visibility = View.VISIBLE
            if (galleryCol.childCount == 0) {
                val posters = RecoveredData.authPosters(ctx)
                for (name in posters) {
                    val img = ImageView(ctx).apply {
                        adjustViewBounds = true
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        setPadding(0, 0, 0, dp(10))
                    }
                    runCatching {
                        ctx.assets.open("auth_landing/$name").use { input -> img.setImageBitmap(android.graphics.BitmapFactory.decodeStream(input)) }
                    }
                    galleryCol.addView(img)
                }
                if (posters.isEmpty()) {
                    galleryCol.addView(TextView(ctx).apply { text = "No recovered posters found."; setTextColor(Color.WHITE) })
                }
            }
        }

        btnReel.setOnClickListener { loadReel() }
        btnPosters.setOnClickListener { loadGallery() }

        container.addView(wv)
        container.addView(gallery)
        root.addView(header)
        root.addView(controls)
        root.addView(container)
        loadReel()
        return root
    }

    override fun onDestroyView() {
        webView?.apply { stopLoading(); destroy() }
        webView = null
        super.onDestroyView()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
