package com.cinemax.app

import okhttp3.OkHttpClient
import okhttp3.Request

object VidlyResolver {
    private val client = OkHttpClient()

    fun resolve(path: String): String? {
        val url = "https://vidly.pro$path"
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/152.0.7977.167 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return null
            val html = resp.body?.string() ?: return null
            val re = if (path.startsWith("/movie"))
                Regex("https?://[^\"'\\\\s]+/media/[^\"'\\\\s]+/index\\.m3u8", RegexOption.IGNORE_CASE)
            else
                Regex("https?://[^\"'\\\\s]+/tvshows/[^\"'\\\\s]+/index\\.m3u8", RegexOption.IGNORE_CASE)
            val m = re.find(html)
            m?.value?.trimEnd('\\')
        } catch (e: Exception) {
            null
        }
    }
}