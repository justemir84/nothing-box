package com.cinemax.app

import okhttp3.OkHttpClient
import okhttp3.Request

object VidlyResolver {
    private val client = OkHttpClient()

    fun resolve(path: String): String? {
        // Try the given path first, then the other type as fallback
        val pathsToTry = if (path.startsWith("/movie")) {
            listOf(path, path.replace("/movie/", "/tv/").let { it + "/1/1" })
        } else {
            listOf(path)
        }
        // Actually try both movie and tv forms
        val candidates = mutableListOf<String>()
        candidates.add(path)
        if (path.startsWith("/movie")) {
            val id = path.removePrefix("/movie/")
            candidates.add("/tv/$id/1/1")
        } else if (path.startsWith("/tv")) {
            val id = path.removePrefix("/tv/").substringBefore("/")
            candidates.add("/movie/$id")
        }

        for (p in candidates) {
            val url = "https://vidly.pro$p"
            val result = tryResolve(url)
            if (result != null) return result
        }
        return null
    }

    private fun tryResolve(url: String): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/152.0.7977.167 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return null
            val html = resp.body?.string() ?: return null
            val re1 = Regex("https?://[^\"'\\s]+/media/[^\"'\\s]+/index\\.m3u8", RegexOption.IGNORE_CASE)
            val re2 = Regex("https?://[^\"'\\s]+/tvshows/[^\"'\\s]+/index\\.m3u8", RegexOption.IGNORE_CASE)
            val re3 = Regex("https?://hikari\\.streamrip\\.fun/p/[^\"'\\s]+", RegexOption.IGNORE_CASE)
            val m = re1.find(html) ?: re2.find(html) ?: re3.find(html)
            m?.value?.trimEnd('\\')
        } catch (e: Exception) {
            null
        }
    }
}