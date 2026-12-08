package com.infinity.animecompanion

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

object ImageLoader {
    private val cache = ConcurrentHashMap<String, Bitmap>()
    private val exec = Executors.newFixedThreadPool(3)
    private val main = Handler(Looper.getMainLooper())

    fun load(view: ImageView, url: String?, placeholderRes: Int = R.drawable.app_icon) {
        if (url.isNullOrBlank()) { view.setImageResource(placeholderRes); return }
        val key = url
        view.tag = key
        val cached = cache[key]
        if (cached != null) { view.setImageBitmap(cached); return }
        view.setImageResource(placeholderRes)
        exec.execute {
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000; readTimeout = 15000
                    setRequestProperty("User-Agent", "AnimeDotComReborn/1.0")
                }
                conn.inputStream.use { input ->
                    val bmp = BitmapFactory.decodeStream(input) ?: return@execute
                    cache[key] = bmp
                    main.post { if (view.tag == key) view.setImageBitmap(bmp) }
                }
            } catch (_: Exception) { }
        }
    }
}
