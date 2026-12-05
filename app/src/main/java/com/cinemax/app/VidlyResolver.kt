package com.cinemax.app

import android.util.Base64
import android.util.Log
import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class VidlyServer(
    val id: String,
    val label: String
)

data class VidlySubtitle(
    val url: String,
    val language: String?,
    val label: String?
)

data class VidlyStream(
    val url: String,
    val type: String?,
    val quality: String?,
    val label: String?,
    val serverId: String,
    val serverLabel: String,
    val subtitles: List<VidlySubtitle> = emptyList()
)

data class VidlyResolution(
    val providerId: String,
    val servers: List<VidlyServer>,
    val streams: List<VidlyStream>
)

/**
 * Vidly.pro cozumleyici.
 *
 * Sayfa sunucu tarafinda bir "sealed" paket ve kisa omurlu bir token dondurur.
 * /api/sources endpoint'i de ayni sekilde sealed bir yanit dondurur. Burada
 * paketler Vidly'nin web oyuncusundaki cozumleme adimlariyla acilir.
 */
object VidlyResolver {
    private const val TAG = "VidlyResolver"
    private const val BASE_URL = "https://vidly.pro"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/152.0.7977.167 Safari/537.36"
    private const val PAYLOAD_KEY = "vY7#qL2!mZ9@wK4$"

    private val gson = Gson()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    fun resolve(path: String, requestedServer: String? = null): VidlyResolution? {
        val media = parsePath(path) ?: return null
        val pageUrl = buildPageUrl(media)

        val page = fetchPage(pageUrl)
        if (page == null) {
            return legacyResolution(media)
        }

        val sealed = extractSealed(page)
        val token = extractToken(page)
        if (sealed == null || token == null) {
            Log.w(TAG, "Sayfada sealed/token bulunamadi: $pageUrl")
            return legacyResolution(media)
        }

        var currentInfo = runCatching { decodeSealed(sealed) }
            .onFailure { Log.w(TAG, "Sealed paket acilamadi", it) }
            .getOrNull()

        if (currentInfo == null) {
            return legacyResolution(media)
        }

        var currentToken = token ?: return legacyResolution(media)

        // vidly bazi isteklerde kaynaklari dogrudan sayfaya gomer, bazilarinda
        // bos bir paket doner. Bos paket geldiginde sayfayi birkac kez daha
        // denemek, /api/sources tarafindaki gecici hatalardan daha guvenilir.
        if (requestedServer == null && currentInfo.streams.orEmpty().isEmpty()) {
            for (attempt in 0 until 2) {
                val retryPage = fetchPage(pageUrl) ?: continue
                val retrySealed = extractSealed(retryPage) ?: continue
                val retryToken = extractToken(retryPage) ?: continue
                val retryInfo = runCatching { decodeSealed(retrySealed) }
                    .getOrNull() ?: continue
                currentToken = retryToken
                currentInfo = retryInfo
                if (retryInfo.streams.orEmpty().isNotEmpty()) {
                    Log.d(TAG, "Sayfa yeniden denemesi kaynak dondurdu: $pageUrl")
                    break
                }
            }
        }

        val info = currentInfo ?: return legacyResolution(media)
        val servers = info.servers.orEmpty()
            .mapNotNull { server ->
                val id = server.id ?: return@mapNotNull null
                VidlyServer(id, server.label ?: id)
            }
            .ifEmpty {
                listOfNotNull(
                    info.provider?.id?.let {
                        VidlyServer(it, info.provider.label ?: it)
                    }
                )
            }

        val defaultServer = info.provider?.id ?: servers.firstOrNull()?.id
        val candidates = when {
            requestedServer != null -> listOf(requestedServer)
            else -> (listOfNotNull(defaultServer) + servers.map { it.id }).distinct()
        }

        for ((index, serverId) in candidates.withIndex()) {
            val streams = if (serverId == defaultServer && index == 0 && info.streams.orEmpty().isNotEmpty()) {
                info.streams.orEmpty()
            } else {
                fetchSources(media, currentToken, serverId)
            }

            val mapped = mapStreams(streams, serverId, servers)

            if (mapped.isNotEmpty()) {
                // Video akisi ile altyazi listesi ayni sunucudan gelmek zorunda degil.
                // Calisan akisi koruyup altyazilari ayri bir sunucudan tamamliyoruz.
                val existing = mapped.firstNotNullOfOrNull { stream ->
                    stream.subtitles.takeIf { it.isNotEmpty() }
                }
                val subtitles = existing ?: fetchExtraSubtitles(media, currentToken)

                if (subtitles.isNotEmpty()) {
                    Log.d(TAG, "Altyazi listesi: ${subtitles.size} kayit ($serverId akisi)")
                }

                return VidlyResolution(
                    providerId = serverId,
                    servers = servers,
                    streams = if (subtitles.isEmpty()) {
                        mapped
                    } else {
                        mapped.map { it.copy(subtitles = subtitles) }
                    }
                )
            }

            // Kullanici belirli bir sunucu istediyse otomatik baska sunucuya gecme.
            if (requestedServer != null) break
        }

        return VidlyResolution(
            providerId = requestedServer ?: defaultServer.orEmpty(),
            servers = servers,
            streams = emptyList()
        )
    }

    private fun mapStreams(
        streams: List<SealedStream>,
        serverId: String,
        servers: List<VidlyServer>
    ): List<VidlyStream> {
        return streams.mapNotNull { stream ->
            val url = stream.url ?: return@mapNotNull null
            VidlyStream(
                url = url,
                type = stream.type,
                quality = stream.quality,
                label = stream.label,
                serverId = serverId,
                serverLabel = servers.firstOrNull { it.id == serverId }?.label ?: serverId,
                subtitles = stream.subtitles.orEmpty().mapNotNull { subtitle ->
                    val subtitleUrl = subtitle.url ?: return@mapNotNull null
                    VidlySubtitle(
                        url = subtitleUrl,
                        language = subtitle.lang,
                        label = subtitle.label
                    )
                }
            )
        }
    }

    private fun fetchExtraSubtitles(media: Media, token: String): List<VidlySubtitle> {
        val order = listOf("prism", "nimbus", "comet", "zephyr")
        for (serverId in order) {
            val subtitles = fetchSources(media, token, serverId)
                .asSequence()
                .flatMap { it.subtitles.orEmpty().asSequence() }
                .mapNotNull { subtitle ->
                    val url = subtitle.url ?: return@mapNotNull null
                    VidlySubtitle(
                        url = url,
                        language = subtitle.lang,
                        label = subtitle.label
                    )
                }
                .distinctBy { it.url }
                .toList()
            if (subtitles.isNotEmpty()) {
                Log.d(TAG, "Altyazilar $serverId sunucusundan alindi: ${subtitles.size}")
                return subtitles
            }
        }
        return emptyList()
    }

    private data class Media(
        val kind: String,
        val tmdbId: String,
        val season: Int,
        val episode: Int
    )

    private fun parsePath(path: String): Media? {
        val parts = path.trim('/').split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val kind = parts[0]
        if (kind != "movie" && kind != "tv") return null
        val tmdbId = parts[1]
        if (tmdbId.isBlank()) return null
        return Media(
            kind = kind,
            tmdbId = tmdbId,
            season = parts.getOrNull(2)?.toIntOrNull() ?: 1,
            episode = parts.getOrNull(3)?.toIntOrNull() ?: 1
        )
    }

    private fun buildPageUrl(media: Media): String {
        return if (media.kind == "tv") {
            "$BASE_URL/tv/${media.tmdbId}/${media.season}/${media.episode}"
        } else {
            "$BASE_URL/movie/${media.tmdbId}"
        }
    }

    private fun fetchPage(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            client.newCall(request).execute().use { response ->
                Log.d(TAG, "Sayfa $url -> ${response.code}")
                if (!response.isSuccessful) return null
                response.body?.string()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Sayfa istegi basarisiz: $url", e)
            null
        }
    }

    private fun fetchSources(media: Media, token: String, serverId: String): List<SealedStream> {
        val params = buildString {
            append("kind=").append(media.kind)
            append("&provider=").append(serverId)
            append("&t=").append(token)
            append("&tmdb=").append(media.tmdbId)
            if (media.kind == "tv") {
                append("&s=").append(media.season)
                append("&e=").append(media.episode)
            }
        }
        val url = "$BASE_URL/api/sources?$params"

        repeat(2) { attempt ->
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "*/*")
                    .header("Referer", "$BASE_URL/")
                    .header("Origin", BASE_URL)
                    .build()
                client.newCall(request).execute().use { response ->
                    Log.d(TAG, "Kaynak $serverId -> ${response.code}")
                    if (response.code == 503 && attempt == 0) {
                        Thread.sleep(2_500)
                        return@repeat
                    }
                    if (!response.isSuccessful) return emptyList()
                    val body = response.body?.string() ?: return emptyList()
                    if (!body.startsWith("v1.")) {
                        Log.w(TAG, "Kaynak yaniti beklenmedik: ${body.take(200)}")
                        return emptyList()
                    }
                    val info = runCatching { decodeSealed(body) }
                        .onFailure { Log.w(TAG, "Kaynak paketi acilamadi ($serverId)", it) }
                        .getOrNull()
                    return info?.streams.orEmpty()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Kaynak istegi basarisiz ($serverId)", e)
                if (attempt == 0) Thread.sleep(1_000) else return emptyList()
            }
        }
        return emptyList()
    }

    private fun legacyResolution(media: Media): VidlyResolution? {
        val paths = mutableListOf(buildPageUrl(media).removePrefix(BASE_URL))
        if (media.kind == "movie") {
            paths.add("/tv/${media.tmdbId}/${media.season}/${media.episode}")
        } else {
            paths.add("/movie/${media.tmdbId}")
        }

        for (path in paths) {
            val url = "$BASE_URL$path"
            val page = fetchPage(url) ?: continue
            val streamUrl = findLegacyStream(page) ?: continue
            return VidlyResolution(
                providerId = "legacy",
                servers = listOf(VidlyServer("legacy", "Vidly")),
                streams = listOf(
                    VidlyStream(
                        url = streamUrl,
                        type = "hls",
                        quality = null,
                        label = "Vidly",
                        serverId = "legacy",
                        serverLabel = "Vidly"
                    )
                )
            )
        }
        return null
    }

    private fun findLegacyStream(html: String): String? {
        val patterns = listOf(
            Regex("https?://[^\"'\\s]+/media/[^\"'\\s]+/index\\.m3u8", RegexOption.IGNORE_CASE),
            Regex("https?://[^\"'\\s]+/tvshows/[^\"'\\s]+/index\\.m3u8", RegexOption.IGNORE_CASE),
            Regex("https?://hikari\\.streamrip\\.fun/p/[^\"'\\s]+", RegexOption.IGNORE_CASE)
        )
        for (pattern in patterns) {
            val match = pattern.find(html)
            if (match != null) return match.value.trimEnd('\\')
        }
        return null
    }

    private fun extractSealed(html: String): String? {
        val direct = Regex("""\\?"sealed\\?":\\?"(v1\.[A-Za-z0-9_\-]+)""")
            .find(html)
            ?.groupValues
            ?.getOrNull(1)
        if (direct != null) return direct

        // Next.js bazi yanitlarda degeri "$16" gibi bir referans olarak birakir;
        // gercek paket ayni sayfadaki RSC akisinda ayrica yer alir.
        val candidates = Regex("""v1\.[A-Za-z0-9_\-]{40,}""")
            .findAll(html)
            .map { it.value }
            .toList()
        return candidates.firstOrNull { candidate ->
            runCatching { decodeSealed(candidate) }.isSuccess
        } ?: candidates.firstOrNull()
    }

    private fun extractToken(html: String): String? {
        return Regex("""\\?"token\\?":\\?"([A-Za-z0-9._\-]+)""")
            .find(html)
            ?.groupValues
            ?.getOrNull(1)
    }

    private fun decodeSealed(sealed: String): SealedInfo {
        require(sealed.startsWith("v1.")) { "Gecersiz paket" }
        val raw = Base64.decode(
            sealed.substring(3),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        require(raw.size > 12) { "Eksik paket" }

        val salt = raw.copyOfRange(0, 12)
        val data = raw.copyOfRange(12, raw.size)

        val keys = IntArray(4)
        for (index in 0 until 4) {
            var hash = 0x811c9dc5.toInt() xor (0x9e3779b9.toInt() * index)
            for (char in PAYLOAD_KEY) {
                hash = hash xor char.code
                hash *= 0x1000193
            }
            for (byte in salt) {
                hash = hash xor (byte.toInt() and 0xFF)
                hash *= 0x1000193
            }
            keys[index] = hash
        }

        var s = keys[0]
        var k = keys[1]
        var l = keys[2]
        var a = keys[3]
        var r = 0

        for (index in data.indices) {
            if (index and 3 == 0) {
                val e = s + k + (a + 1)
                s = k xor (k ushr 9)
                k = l + (l shl 3)
                l = (l shl 21 or (l ushr 11)) + e
                a += 1
                r = e
            }
            val mask = (r ushr ((index and 3) * 8)) and 0xFF
            data[index] = (data[index].toInt() xor mask).toByte()
        }

        return gson.fromJson(String(data, Charsets.UTF_8), SealedInfo::class.java)
    }

    private data class SealedInfo(
        val provider: SealedProvider?,
        val servers: List<SealedServer>?,
        val streams: List<SealedStream>?,
        val error: String?
    )

    private data class SealedProvider(
        val id: String?,
        val label: String?
    )

    private data class SealedServer(
        val id: String?,
        val label: String?
    )

    private data class SealedStream(
        val url: String?,
        val type: String?,
        val quality: String?,
        val label: String?,
        val subtitles: List<SealedSubtitle>?
    )

    private data class SealedSubtitle(
        val url: String?,
        val lang: String?,
        val label: String?
    )
}
