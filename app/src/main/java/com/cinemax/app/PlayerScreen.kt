package com.cinemax.app

import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.Log
import android.view.View
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

private const val PLAYER_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/152.0.7977.167 Safari/537.36"

private data class PlayerPath(
    val kind: String,
    val tmdbId: Int,
    val season: Int,
    val episode: Int
)

private data class PlayerMeta(
    val title: String,
    val subtitle: String,
    val originalLanguage: String?,
    val recommendations: List<TmdbMovie>,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val episodeTitle: String? = null
)

private data class TrackRow(
    val label: String,
    val selected: Boolean,
    val group: Tracks.Group? = null,
    val index: Int = 0,
    val isTurkish: Boolean = false,
    val isOriginal: Boolean = false,
    val subtitleUrl: String? = null
)

@Composable
fun PlayerScreen(vidlyPath: String, navController: NavController) {
    val context = LocalContext.current
    val activity = context as? android.app.Activity

    DisposableEffect(Unit) {
        val previousOrientation = activity?.requestedOrientation
        val window = activity?.window
        val controller = window?.let {
            WindowCompat.getInsetsController(it, it.decorView)
        }
        val previousBehavior = controller?.systemBarsBehavior

        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (previousBehavior != null) {
                controller?.systemBarsBehavior = previousBehavior
            }
            activity?.requestedOrientation =
                previousOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    var resolution by remember { mutableStateOf<VidlyResolution?>(null) }
    var requestedServer by remember { mutableStateOf<String?>(null) }
    var triedServers by remember { mutableStateOf(emptySet<String>()) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var playerError by remember { mutableStateOf<PlaybackException?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var meta by remember(vidlyPath) { mutableStateOf<PlayerMeta?>(null) }

    LaunchedEffect(vidlyPath) {
        meta = null
        val path = parsePlayerPath(vidlyPath) ?: return@LaunchedEffect
        meta = withContext(Dispatchers.IO) {
            runCatching {
                if (path.kind == "tv") {
                    val show = RetrofitClient.tmdb.tvDetail(path.tmdbId, TmdbConfig.API_KEY)
                    val episode = runCatching {
                        RetrofitClient.tmdb
                            .tvSeason(path.tmdbId, path.season, TmdbConfig.API_KEY)
                            .episodes
                            .firstOrNull { it.episode_number == path.episode }
                    }.getOrNull()
                    val episodeLine = buildString {
                        append("S").append(path.season).append(" B").append(path.episode)
                        episode?.name?.takeIf { it.isNotBlank() }?.let {
                            append(": ").append(it)
                        }
                    }
                    PlayerMeta(
                        title = show.displayTitle,
                        subtitle = episodeLine,
                        originalLanguage = show.original_language,
                        recommendations = show.similar?.results.orEmpty(),
                        posterPath = show.poster_path,
                        backdropPath = show.backdrop_path,
                        episodeTitle = episode?.name
                    )
                } else {
                    val movie = RetrofitClient.tmdb.movieDetail(path.tmdbId, TmdbConfig.API_KEY)
                    val line = listOfNotNull(
                        movie.year.takeIf { it.isNotBlank() },
                        movie.genre.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    PlayerMeta(
                        title = movie.displayTitle,
                        subtitle = line,
                        originalLanguage = movie.original_language,
                        recommendations = movie.similar?.results.orEmpty(),
                        posterPath = movie.poster_path,
                        backdropPath = movie.backdrop_path
                    )
                }
            }.getOrNull()
        }
    }

    LaunchedEffect(vidlyPath, requestedServer, reloadKey) {
        loading = true
        error = null
        playerError = null

        val result = withContext(Dispatchers.IO) {
            VidlyResolver.resolve(vidlyPath, requestedServer)
        }
        resolution = result

        if (result == null) {
            error = "İçerik bulunamadı"
            loading = false
            return@LaunchedEffect
        }

        if (result.streams.isEmpty()) {
            if (requestedServer != null) {
                val next = result.servers.firstOrNull {
                    it.id != result.providerId && it.id !in triedServers
                }
                if (next != null) {
                    triedServers = triedServers + result.providerId
                    requestedServer = next.id
                    return@LaunchedEffect
                }
            }
            error = "Bu içerik için kaynak bulunamadı"
            loading = false
            return@LaunchedEffect
        }

        val reached = result.servers.map { it.id }
        val reachedIndex = reached.indexOf(result.providerId)
        triedServers = triedServers + if (reachedIndex >= 0) {
            reached.take(reachedIndex + 1)
        } else {
            listOf(result.providerId)
        }
        loading = false
    }

    LaunchedEffect(playerError) {
        val playbackError = playerError ?: return@LaunchedEffect
        playerError = null

        val current = resolution
        if (current == null) {
            error = "İçerik oynatılamadı"
            return@LaunchedEffect
        }

        val next = current.servers.firstOrNull {
            it.id != current.providerId && it.id !in triedServers
        }
        if (next != null) {
            loading = true
            requestedServer = next.id
        } else {
            error = "İçerik oynatılamadı: ${playbackError.errorCodeName}"
        }
    }

    val stream = resolution?.streams?.firstOrNull { it.subtitles.isNotEmpty() }
        ?: resolution?.streams?.firstOrNull()

    when {
        loading -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
        }

        error != null -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(error!!, color = Color.White, fontSize = 16.sp)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { navController.popBackStack() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2A2A2A),
                            contentColor = Color.White
                        )
                    ) {
                        Text("Geri", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            requestedServer = null
                            triedServers = emptySet()
                            reloadKey += 1
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE8E8E8),
                            contentColor = Color.Black
                        )
                    ) {
                        Text("Tekrar Dene", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        stream != null -> key(stream.url) {
            PlayerContent(
                stream = stream,
                meta = meta,
                contentKey = vidlyPath,
                navController = navController,
                onBack = { navController.popBackStack() },
                onPlayerError = { playerError = it }
            )
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun PlayerContent(
    stream: VidlyStream,
    meta: PlayerMeta?,
    contentKey: String,
    navController: NavController,
    onBack: () -> Unit,
    onPlayerError: (PlaybackException) -> Unit
) {
    val context = LocalContext.current
    val settingsStore = remember { SubtitleSettingsStore(context) }
    val initialDelayMs = remember(contentKey) { settingsStore.loadDelay(contentKey) }
    val externalSubtitleUrls = remember(stream.url) { stream.subtitles.map { it.url }.toSet() }
    val pathInfo = remember(contentKey) { parsePlayerPath(contentKey) }
    val savedPositionMs = remember(contentKey) {
        val info = pathInfo ?: return@remember 0L
        val saved = WatchProgressStore.find(
            mediaType = info.kind,
            mediaId = info.tmdbId,
            season = info.season.takeIf { info.kind == "tv" },
            episode = info.episode.takeIf { info.kind == "tv" }
        )
        if (saved != null && saved.started && !saved.completed) saved.positionMs else 0L
    }
    val scope = rememberCoroutineScope()

    var controlsVisible by remember { mutableStateOf(true) }
    var showSubtitles by remember { mutableStateOf(false) }
    var showRecommendations by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var playWhenReady by remember { mutableStateOf(true) }
    var playbackState by remember { mutableIntStateOf(Player.STATE_IDLE) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var controlsTick by remember { mutableIntStateOf(0) }
    var trackRevision by remember { mutableIntStateOf(0) }
    var autoTextApplied by remember { mutableStateOf(false) }
    var subtitleStyle by remember { mutableStateOf(settingsStore.loadStyle()) }
    var subtitleDelayMs by remember { mutableLongStateOf(initialDelayMs) }
    var showSubtitleSettings by remember { mutableStateOf(false) }
    var currentCues by remember { mutableStateOf<List<Cue>>(emptyList()) }
    var recentSyncCues by remember { mutableStateOf<List<SubtitleSyncCue>>(emptyList()) }
    var captureUi by remember { mutableStateOf<SubtitleCaptureUi?>(null) }
    var captureWasPlaying by remember { mutableStateOf(false) }

    val exoPlayer = remember(stream.url) {        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(PLAYER_USER_AGENT)
            .setDefaultRequestProperties(
                mapOf(
                    "Referer" to "https://vidly.pro/",
                    "Origin" to "https://vidly.pro"
                )
            )
            .setAllowCrossProtocolRedirects(true)

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
            .apply {
                val mimeType = if (
                    stream.type.equals("hls", ignoreCase = true) ||
                    stream.url.contains(".m3u8", ignoreCase = true)
                ) {
                    MimeTypes.APPLICATION_M3U8
                } else {
                    null
                }

                val itemBuilder = MediaItem.Builder().setUri(stream.url)
                if (mimeType != null) itemBuilder.setMimeType(mimeType)
                if (stream.subtitles.isNotEmpty()) {
                    itemBuilder.setSubtitleConfigurations(
                        stream.subtitles.map { subtitle ->
                            val subtitleBuilder =
                                MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitle.url))
                            subtitleBuilder.setId(subtitle.url)
                            subtitleMimeType(subtitle.url)?.let { subtitleBuilder.setMimeType(it) }
                            subtitle.language?.let { subtitleBuilder.setLanguage(it) }
                            subtitle.label?.let { subtitleBuilder.setLabel(it) }
                            subtitleBuilder.build()
                        }
                    )
                }

                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setPreferredAudioLanguage("tr")
                    .setPreferredTextLanguage("tr")
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()

                setMediaItem(itemBuilder.build())
                prepare()
                this.playWhenReady = true

                var resumeApplied = false

                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        playbackState = state
                        if (state == Player.STATE_READY && !resumeApplied) {
                            resumeApplied = true
                            if (savedPositionMs > 0L) seekTo(savedPositionMs)
                        }
                    }

                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }

                    override fun onPlayWhenReadyChanged(playing: Boolean, reason: Int) {
                        playWhenReady = playing
                    }

                    override fun onTracksChanged(tracks: Tracks) {
                        trackRevision += 1
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        Log.e("CineMaxSub", "player error: ${error.errorCodeName}", error)
                        onPlayerError(error)
                    }
                })
            }
    }

    DisposableEffect(stream.url) {
        onDispose { exoPlayer.release() }
    }

    DisposableEffect(exoPlayer) {
        val lastCueText = arrayOfNulls<String>(1)
        val cueListener = object : Player.Listener {
            override fun onCues(cueGroup: CueGroup) {
                val cues = cueGroup.cues
                currentCues = cues

                val text = cues.mapNotNull { cue ->
                    cue.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                }.joinToString("\n")

                if (text.isNotBlank() && text != lastCueText[0]) {
                    lastCueText[0] = text
                    val estimatedStart = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val others = recentSyncCues.filterNot { it.text == text }
                    recentSyncCues = (listOf(SubtitleSyncCue(estimatedStart, text)) + others).take(24)
                }
            }
        }
        exoPlayer.addListener(cueListener)
        onDispose { exoPlayer.removeListener(cueListener) }
    }

    LaunchedEffect(exoPlayer, trackRevision) {
        if (autoTextApplied) return@LaunchedEffect
        val tracks = exoPlayer.currentTracks
        val hasTextTracks = tracks.groups.any {
            it.type == C.TRACK_TYPE_TEXT && it.length > 0
        }
        if (!hasTextTracks) return@LaunchedEffect

        val pick = findTurkishText(tracks, externalSubtitleUrls)
        if (pick != null) {
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(
                    TrackSelectionOverride(pick.group.mediaTrackGroup, pick.index)
                )
                .build()
            withFrameNanos { }
            trackRevision += 1
        }
        autoTextApplied = true
    }

    LaunchedEffect(exoPlayer, controlsVisible) {
        if (!controlsVisible) return@LaunchedEffect
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val duration = exoPlayer.duration
            durationMs = if (duration == C.TIME_UNSET || duration < 0L) 0L else duration
            delay(500)
        }
    }

    // İzleme ilerlemesini düzenli olarak kaydet (İzlemeye Devam Et + bölüm çizgileri).
    LaunchedEffect(exoPlayer, meta, pathInfo) {
        val info = pathInfo ?: return@LaunchedEffect
        var lastRecordedPosition = -1L
        while (true) {
            val currentMeta = meta
            val duration = exoPlayer.duration
            val position = exoPlayer.currentPosition
            if (
                currentMeta != null &&
                duration != C.TIME_UNSET &&
                duration > 0L &&
                position > 0L &&
                position != lastRecordedPosition
            ) {
                WatchProgressStore.record(
                    mediaType = info.kind,
                    mediaId = info.tmdbId,
                    title = currentMeta.title,
                    posterPath = currentMeta.posterPath,
                    backdropPath = currentMeta.backdropPath,
                    season = info.season.takeIf { info.kind == "tv" },
                    episode = info.episode.takeIf { info.kind == "tv" },
                    episodeTitle = currentMeta.episodeTitle,
                    positionMs = position,
                    durationMs = duration
                )
                lastRecordedPosition = position
            }
            delay(5_000)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, showSubtitles, showRecommendations, controlsTick) {
        if (controlsVisible && isPlaying && !showSubtitles && !showRecommendations) {
            delay(4_000)
            if (dragFraction == null && !showSubtitles && !showRecommendations) {
                controlsVisible = false
            }
        }
    }

    val textRows = remember(trackRevision, externalSubtitleUrls) {
        buildTextRows(exoPlayer, externalSubtitleUrls)
    }
    val audioRows = remember(trackRevision, meta?.originalLanguage) {
        buildAudioRows(exoPlayer, meta?.originalLanguage)
    }
    val subtitlesOff = remember(trackRevision) { isSubtitlesOff(exoPlayer) }
    val selectedExternalSubtitleUrl = remember(trackRevision) {
        textRows.firstOrNull { it.selected }?.subtitleUrl
    }

    var externalCues by remember { mutableStateOf<List<ParsedSubtitleCue>>(emptyList()) }
    var externalCuesUrl by remember { mutableStateOf<String?>(null) }
    var externalCuesFailed by remember { mutableStateOf(false) }
    var subtitleClockMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(selectedExternalSubtitleUrl) {
        val url = selectedExternalSubtitleUrl
        externalCues = emptyList()
        externalCuesUrl = null
        externalCuesFailed = false
        if (url == null) return@LaunchedEffect

        val result = withContext(Dispatchers.IO) {
            runCatching { loadSubtitleCues(url) }
        }
        val loaded = result.getOrNull()
        if (loaded == null) {
            Log.w("CineMaxSub", "external subtitle load failed", result.exceptionOrNull())
            externalCuesFailed = true
        } else {
            externalCues = loaded
            externalCuesUrl = url
        }
    }

    LaunchedEffect(exoPlayer, selectedExternalSubtitleUrl) {
        if (selectedExternalSubtitleUrl == null) return@LaunchedEffect
        while (true) {
            subtitleClockMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            delay(100)
        }
    }

    fun togglePlay() {
        when {
            exoPlayer.playbackState == Player.STATE_ENDED -> {
                exoPlayer.seekTo(0L)
                exoPlayer.play()
            }

            exoPlayer.playWhenReady -> exoPlayer.pause()
            else -> exoPlayer.play()
        }
        controlsTick += 1
    }

    fun seekBy(deltaMs: Long) {
        val target = (exoPlayer.currentPosition + deltaMs).coerceAtLeast(0L)
        exoPlayer.seekTo(if (durationMs > 0L) target.coerceAtMost(durationMs) else target)
        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
        dragFraction = null
        controlsTick += 1
    }

    fun selectText(row: TrackRow?) {
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        if (row?.group == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
        } else {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(
                TrackSelectionOverride(row.group.mediaTrackGroup, row.index)
            )
        }
        exoPlayer.trackSelectionParameters = builder.build()
        trackRevision += 1
    }

    fun selectAudio(row: TrackRow) {
        val group = row.group ?: return
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, row.index))
            .build()
        trackRevision += 1
    }

    fun updateSubtitleStyle(newStyle: SubtitleStyleSettings) {
        subtitleStyle = newStyle
        settingsStore.saveStyle(newStyle)
    }

    fun previewSubtitleDelay(newDelayMs: Long) {
        subtitleDelayMs = newDelayMs.coerceIn(-SUBTITLE_DELAY_LIMIT_MS, SUBTITLE_DELAY_LIMIT_MS)
    }

    fun commitSubtitleDelay() {
        settingsStore.saveDelay(contentKey, subtitleDelayMs)
    }

    fun setSubtitleDelay(newDelayMs: Long) {
        previewSubtitleDelay(newDelayMs)
        settingsStore.saveDelay(contentKey, subtitleDelayMs)
    }

    fun openCapture() {
        val position = exoPlayer.currentPosition.coerceAtLeast(0L)
        val selectedText = textRows.firstOrNull { it.selected }
        captureWasPlaying = exoPlayer.playWhenReady
        exoPlayer.pause()
        controlsTick += 1

        if (selectedText == null) {
            captureUi = SubtitleCaptureUi(
                capturedPositionMs = position,
                loading = false,
                message = "Senkronizasyon için önce bir altyazı seçin."
            )
            return
        }

        captureUi = SubtitleCaptureUi(
            capturedPositionMs = position,
            recentCues = recentSyncCues,
            loading = selectedText.subtitleUrl != null
        )

        val url = selectedText.subtitleUrl ?: return
        scope.launch {
            val cues = withContext(Dispatchers.IO) {
                runCatching { loadSubtitleCues(url) }.getOrNull()
            }
            if (captureUi?.capturedPositionMs != position) return@launch

            val nearby = cues
                ?.filter { abs(it.startMs - position) <= 120_000L }
                ?.sortedBy { abs(it.startMs - position) }
                ?.take(24)
                ?.sortedBy { it.startMs }
                .orEmpty()

            captureUi = captureUi?.copy(
                cues = nearby,
                loading = false,
                message = if (cues == null) {
                    "Altyazı dosyası okunamadı. Son görülen satırlardan seçim yapabilir veya gecikmeyi elle ayarlayabilirsiniz."
                } else if (nearby.isEmpty()) {
                    "Bu an için yakın bir altyazı satırı bulunamadı. Videoyu birkaç saniye oynatıp tekrar deneyin."
                } else {
                    null
                }
            )
        }
    }

    fun cancelCapture() {
        captureUi = null
        if (captureWasPlaying) exoPlayer.play()
        controlsTick += 1
    }

    fun applyCaptureCue(cue: ParsedSubtitleCue) {
        val capture = captureUi ?: return
        val newDelay = (
            capture.capturedPositionMs -
                cue.startMs -
                SUBTITLE_AUTO_SYNC_REACTION_COMPENSATION_MS
            ).coerceIn(-SUBTITLE_DELAY_LIMIT_MS, SUBTITLE_DELAY_LIMIT_MS)
        setSubtitleDelay(newDelay)

        val duration = exoPlayer.duration
        val target = if (duration > 0L && duration != C.TIME_UNSET) {
            (capture.capturedPositionMs + 1L).coerceIn(0L, duration)
        } else {
            capture.capturedPositionMs + 1L
        }
        exoPlayer.seekTo(target)
        positionMs = target
        captureUi = null
        if (captureWasPlaying) exoPlayer.play()
        controlsTick += 1
    }

    BackHandler {
        when {
            captureUi != null -> {
                cancelCapture()
            }

            showSubtitleSettings -> {
                showSubtitleSettings = false
                controlsTick += 1
            }

            showSubtitles -> {
                showSubtitles = false
                showSubtitleSettings = false
                controlsVisible = true
                controlsTick += 1
            }

            showRecommendations -> {
                showRecommendations = false
                controlsVisible = true
                controlsTick += 1
            }

            else -> onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = {
                PlayerView(context).apply {
                    player = exoPlayer
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    setShutterBackgroundColor(AndroidColor.BLACK)
                    setKeepContentOnPlayerReset(true)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    subtitleView?.visibility = View.GONE
                }
            },
            update = { },
            modifier = Modifier.fillMaxSize()
        )

        val overlayCues = when {
            externalCuesUrl != null && externalCuesUrl == selectedExternalSubtitleUrl ->
                parsedSubtitleCuesAt(externalCues, subtitleClockMs - subtitleDelayMs)

            selectedExternalSubtitleUrl != null && !externalCuesFailed -> emptyList()
            else -> currentCues
        }
        SubtitleOverlay(
            cues = overlayCues,
            style = subtitleStyle,
            controlsVisible = controlsVisible && !showSubtitles && !showRecommendations,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !showSubtitles && !showRecommendations
                ) {
                    controlsVisible = !controlsVisible
                    if (controlsVisible) controlsTick += 1
                }
        )

        AnimatedVisibility(
            visible = controlsVisible && !showSubtitles && !showRecommendations,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            PlayerControls(                title = meta?.title.orEmpty(),
                subtitle = meta?.subtitle.orEmpty(),
                showCenterControls = playbackState != Player.STATE_BUFFERING,
                isPlaying = playWhenReady,
                positionMs = positionMs,
                durationMs = durationMs,
                dragFraction = dragFraction,
                onBack = onBack,
                onTogglePlay = ::togglePlay,
                onSeekBack = { seekBy(-10_000L) },
                onSeekForward = { seekBy(10_000L) },
                onOpenSubtitles = {
                    showSubtitles = true
                    controlsVisible = false
                },
                onOpenRecommendations = {
                    showRecommendations = true
                    controlsVisible = false
                },
                onScrubStart = {
                    dragFraction = it
                    controlsTick += 1
                },
                onScrubChange = { dragFraction = it },
                onScrubEnd = { fraction ->
                    if (durationMs > 0L) {
                        exoPlayer.seekTo((durationMs * fraction).toLong().coerceIn(0L, durationMs))
                        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    }
                    dragFraction = null
                    controlsTick += 1
                }
            )
        }

        if (playbackState == Player.STATE_BUFFERING) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(42.dp)
            )
        }

        if (showSubtitles) {
            SubtitleAudioSheet(
                textTracks = textRows,
                audioTracks = audioRows,
                subtitlesOff = subtitlesOff,
                onSelectText = ::selectText,
                onSelectAudio = ::selectAudio,
                onOpenSubtitleSettings = { showSubtitleSettings = true },
                onClose = {
                    showSubtitles = false
                    showSubtitleSettings = false
                    controlsVisible = true
                    controlsTick += 1
                }
            )
        }

        if (showSubtitleSettings) {
            SubtitleSettingsSheet(
                style = subtitleStyle,
                delayMs = subtitleDelayMs,
                capture = captureUi,
                onStyleChange = ::updateSubtitleStyle,
                onDelayPreview = ::previewSubtitleDelay,
                onDelayCommit = ::commitSubtitleDelay,
                onDelayReset = { setSubtitleDelay(0L) },
                onCapture = ::openCapture,
                onApplyCapture = ::applyCaptureCue,
                onCancelCapture = ::cancelCapture,
                onClose = {
                    showSubtitleSettings = false
                    controlsTick += 1
                }
            )
        }

        if (showRecommendations) {
            RecommendationsOverlay(
                recommendations = meta?.recommendations.orEmpty(),
                onClose = {
                    showRecommendations = false
                    controlsVisible = true
                    controlsTick += 1
                },
                onSelect = { movie ->
                    exoPlayer.pause()
                    navController.navigate("detail/${movie.mediaType}/${movie.id}")
                }
            )
        }
    }
}

@Composable
private fun PlayerControls(
    title: String,
    subtitle: String,
    showCenterControls: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    dragFraction: Float?,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenRecommendations: () -> Unit,
    onScrubStart: (Float) -> Unit,
    onScrubChange: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    val displayPosition = dragFraction?.let {
        if (durationMs > 0L) (durationMs * it).toLong() else 0L
    } ?: positionMs
    val remaining = (durationMs - displayPosition).coerceAtLeast(0L)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(130.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                    )
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(250.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                    )
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(46.dp)
                    .semantics { contentDescription = "Geri" }
            ) {
                ChevronBackGlyph()
            }

            Spacer(Modifier.weight(1f))

            IconButton(
                onClick = onOpenSubtitles,
                modifier = Modifier
                    .size(46.dp)
                    .semantics { contentDescription = "Altyazı ve ses" }
            ) {
                SubtitleBubbleGlyph()
            }
        }

        if (showCenterControls) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(40.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSeekBack,
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Replay10,
                        contentDescription = "10 saniye geri",
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )
                }

                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.size(62.dp)
                ) {
                    PlayPauseGlyph(isPlaying = isPlaying)
                }

                IconButton(
                    onClick = onSeekForward,
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Forward10,
                        contentDescription = "10 saniye ileri",
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 26.dp, end = 26.dp, bottom = 34.dp)
        ) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 29.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.65f),
                            offset = Offset(0f, 1f),
                            blurRadius = 6f
                        )
                    )
                )
            }

            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 21.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.65f),
                            offset = Offset(0f, 1f),
                            blurRadius = 5f
                        )
                    )
                )
            }

            Spacer(Modifier.height(14.dp))

            SeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                dragFraction = dragFraction,
                onScrubStart = onScrubStart,
                onScrubChange = onScrubChange,
                onScrubEnd = onScrubEnd
            )

            Spacer(Modifier.height(3.dp))

            Row(
                modifier = Modifier.padding(start = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bunları da Beğenebilirsiniz",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenRecommendations
                        )
                        .padding(vertical = 6.dp)
                )

                Spacer(Modifier.weight(1f))

                Text(
                    text = "- ${formatTime(remaining)}",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.7f),
                            offset = Offset(0f, 1f),
                            blurRadius = 5f
                        )
                    )
                )
            }
        }
    }
}

@Composable
private fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    dragFraction: Float?,
    onScrubStart: (Float) -> Unit,
    onScrubChange: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    val fraction = dragFraction ?: if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(durationMs) {
                awaitEachGesture {
                    if (durationMs <= 0L) return@awaitEachGesture
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    var value = (down.position.x / width).coerceIn(0f, 1f)
                    onScrubStart(value)
                    down.consume()

                    var pressed = true
                    while (pressed) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        pressed = change.pressed
                        value = (change.position.x / width).coerceIn(0f, 1f)
                        onScrubChange(value)
                        change.consume()
                    }
                    onScrubEnd(value)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val progressX = size.width * fraction
            val lineWidth = 2.5.dp.toPx()

            drawLine(
                color = Color(0xFF5A5A5A),
                start = Offset(0f, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = lineWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(0f, centerY),
                end = Offset(progressX, centerY),
                strokeWidth = lineWidth,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White,
                radius = 6.5.dp.toPx(),
                center = Offset(progressX, centerY)
            )
        }
    }
}

@Composable
private fun SubtitleAudioSheet(
    textTracks: List<TrackRow>,
    audioTracks: List<TrackRow>,
    subtitlesOff: Boolean,
    onSelectText: (TrackRow?) -> Unit,
    onSelectAudio: (TrackRow) -> Unit,
    onOpenSubtitleSettings: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 20.dp, end = 32.dp)
                .size(48.dp)
        ) {
            CloseGlyph()
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 28.dp, end = 28.dp, top = 28.dp, bottom = 94.dp)
        ) {
            TrackColumn(
                modifier = Modifier.weight(1f),
                title = "Alt Yazılar",
                rows = textTracks,
                offLabel = "Kapalı",
                offSelected = subtitlesOff,
                onSelectOff = { onSelectText(null) },
                onSelectRow = onSelectText
            )

            Spacer(Modifier.width(10.dp))

            TrackColumn(
                modifier = Modifier.weight(1f),
                title = "Ses",
                rows = audioTracks,
                offLabel = null,
                offSelected = false,
                onSelectOff = {},
                onSelectRow = onSelectAudio
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 26.dp, bottom = 24.dp)
                .background(Color(0xFF2A2A2A), RoundedCornerShape(4.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenSubtitleSettings
                )
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Text(
                text = "Altyazı Ayarları",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TrackColumn(
    modifier: Modifier,
    title: String,
    rows: List<TrackRow>,
    offLabel: String?,
    offSelected: Boolean,
    onSelectOff: () -> Unit,
    onSelectRow: (TrackRow) -> Unit
) {
    Column(modifier = modifier.fillMaxHeight()) {
        Spacer(Modifier.height(66.dp))

        Text(
            text = title,
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        HorizontalDivider(color = Color(0xFF4A4A4A), thickness = 1.dp)

        Spacer(Modifier.height(22.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            // Sheet her acildiginda listenin basindan baslamasi icin
            // kaydedilebilir (restore edilen) state kullanmiyoruz.
            state = remember { LazyListState() },
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            if (offLabel != null) {
                item {
                    TrackChoice(
                        label = offLabel,
                        selected = offSelected,
                        onClick = onSelectOff
                    )
                }
            }
            items(rows) { row ->
                TrackChoice(
                    label = row.label,
                    selected = row.selected,
                    onClick = { onSelectRow(row) }
                )
            }
        }
    }
}

@Composable
private fun TrackChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics { this.selected = selected }
            .padding(start = 9.dp, top = 17.dp, bottom = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(25.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (selected) {
                CheckGlyph()
            }
        }

        Text(
            text = label,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecommendationsOverlay(
    recommendations: List<TmdbMovie>,
    onClose: () -> Unit,
    onSelect: (TmdbMovie) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 28.dp, end = 28.dp, top = 28.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 43.dp)
                    .width(2.dp)
                    .height(44.dp)
                    .background(Color(0xFF8A8A8A))
            )

            Spacer(Modifier.height(56.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .border(
                            width = 1.5.dp,
                            color = Color.White.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(horizontal = 22.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Bunları da Beğenebilirsiniz",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.weight(1f))

                IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                    CloseGlyph()
                }
            }

            Spacer(Modifier.height(22.dp))

            if (recommendations.isEmpty()) {
                Text(
                    text = "Öneri bulunamadı.",
                    color = MaxColors.TextSecondary,
                    fontSize = 16.sp
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 20.dp)
                ) {
                    items(recommendations) { item ->
                        RecommendationCard(item = item, onClick = { onSelect(item) })
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(item: TmdbMovie, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(260.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(MaxColors.SurfaceVariant, RoundedCornerShape(3.dp))
        ) {
            AsyncImage(
                model = item.backdrop_path?.let { TmdbConfig.IMAGE_BASE + "w780" + it }
                    ?: item.poster_path?.let { TmdbConfig.IMAGE_BASE + "w500" + it },
                contentDescription = item.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .size(26.dp)
            ) {
                PlayGlyph()
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = item.displayTitle,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = recommendationMeta(item),
            color = MaxColors.TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun recommendationMeta(item: TmdbMovie): String {
    return if (item.mediaType == "tv" && (item.number_of_seasons ?: 0) > 0) {
        "${item.number_of_seasons} Sezon"
    } else {
        item.year
    }
}

@Composable
internal fun ChevronBackGlyph() {
    Canvas(modifier = Modifier.size(26.dp)) {
        val stroke = 2.dp.toPx()
        val p1 = Offset(size.width * 0.72f, size.height * 0.16f)
        val p2 = Offset(size.width * 0.28f, size.height * 0.5f)
        val p3 = Offset(size.width * 0.72f, size.height * 0.84f)
        drawLine(Color.White, p1, p2, strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(Color.White, p2, p3, strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun SubtitleBubbleGlyph() {
    Canvas(modifier = Modifier.size(28.dp)) {
        val stroke = 1.7.dp.toPx()
        val w = size.width
        val h = size.height
        val bubbleBottom = h * 0.72f
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.08f)
            lineTo(w * 0.82f, h * 0.08f)
            quadraticBezierTo(w * 0.94f, h * 0.08f, w * 0.94f, h * 0.24f)
            lineTo(w * 0.94f, bubbleBottom - h * 0.16f)
            quadraticBezierTo(w * 0.94f, bubbleBottom, w * 0.78f, bubbleBottom)
            lineTo(w * 0.42f, bubbleBottom)
            lineTo(w * 0.16f, h * 0.95f)
            lineTo(w * 0.18f, bubbleBottom)
            lineTo(w * 0.18f, bubbleBottom)
            quadraticBezierTo(w * 0.06f, bubbleBottom, w * 0.06f, bubbleBottom - h * 0.16f)
            lineTo(w * 0.06f, h * 0.24f)
            quadraticBezierTo(w * 0.06f, h * 0.08f, w * 0.18f, h * 0.08f)
            close()
        }

        drawPath(
            path = path,
            color = Color.White,
            style = Stroke(
                width = stroke,
                join = StrokeJoin.Round,
                cap = StrokeCap.Round
            )
        )

        drawLine(
            color = Color.White,
            start = Offset(w * 0.26f, h * 0.30f),
            end = Offset(w * 0.74f, h * 0.30f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = Offset(w * 0.26f, h * 0.48f),
            end = Offset(w * 0.60f, h * 0.48f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun PlayPauseGlyph(isPlaying: Boolean) {
    Canvas(modifier = Modifier.size(58.dp)) {
        if (isPlaying) {
            val barWidth = size.width * 0.14f
            val barHeight = size.height * 0.62f
            val top = (size.height - barHeight) / 2f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(size.width * 0.38f - barWidth / 2f, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(2.dp.toPx())
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(size.width * 0.62f - barWidth / 2f, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(2.dp.toPx())
            )
        } else {
            val path = Path().apply {
                moveTo(size.width * 0.28f, size.height * 0.14f)
                lineTo(size.width * 0.84f, size.height * 0.5f)
                lineTo(size.width * 0.28f, size.height * 0.86f)
                close()
            }
            drawPath(path = path, color = Color.White)
        }
    }
}

@Composable
private fun PlayGlyph() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, size.height * 0.5f)
            lineTo(0f, size.height)
            close()
        }
        drawPath(path = path, color = Color.White)
    }
}

@Composable
private fun CheckGlyph() {
    Canvas(modifier = Modifier.size(17.dp)) {
        val stroke = 1.8.dp.toPx()
        val p1 = Offset(size.width * 0.14f, size.height * 0.52f)
        val p2 = Offset(size.width * 0.42f, size.height * 0.78f)
        val p3 = Offset(size.width * 0.88f, size.height * 0.22f)
        drawLine(Color.White, p1, p2, strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(Color.White, p2, p3, strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
internal fun CloseGlyph(dimension: Dp = 26.dp) {
    Canvas(modifier = Modifier.size(dimension)) {
        val stroke = 1.8.dp.toPx()
        val pad = size.minDimension * 0.18f
        drawLine(
            color = Color.White,
            start = Offset(pad, pad),
            end = Offset(size.width - pad, size.height - pad),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = Offset(size.width - pad, pad),
            end = Offset(pad, size.height - pad),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

private fun parsePlayerPath(path: String): PlayerPath? {
    val parts = path.trim('/').split('/').filter { it.isNotBlank() }
    if (parts.size < 2) return null
    val kind = parts[0]
    if (kind != "movie" && kind != "tv") return null
    val tmdbId = parts[1].toIntOrNull() ?: return null
    return PlayerPath(
        kind = kind,
        tmdbId = tmdbId,
        season = parts.getOrNull(2)?.toIntOrNull() ?: 1,
        episode = parts.getOrNull(3)?.toIntOrNull() ?: 1
    )
}

private fun subtitleMimeType(url: String): String? {
    val path = url.substringBefore('?').lowercase(Locale.ROOT)
    return when {
        path.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
        path.endsWith(".vtt") -> MimeTypes.TEXT_VTT
        path.endsWith(".ttml") || path.endsWith(".xml") -> MimeTypes.APPLICATION_TTML
        else -> null
    }
}

private data class TextPick(val group: Tracks.Group, val index: Int)

private fun externalSubtitleUrl(format: Format, externalSubtitleUrls: Set<String>): String? {
    val id = format.id ?: return null
    if (id in externalSubtitleUrls) return id
    // Media3 harici altyazi format kimligini "14:https://..." seklinde uretir.
    val separator = id.indexOf(':')
    if (separator in 1..9 && id.take(separator).all { it.isDigit() }) {
        val stripped = id.substring(separator + 1)
        if (stripped in externalSubtitleUrls) return stripped
    }
    return externalSubtitleUrls.firstOrNull { url -> id.endsWith(url) }
}

private fun findTurkishText(tracks: Tracks, externalSubtitleUrls: Set<String>): TextPick? {
    var fallback: TextPick? = null
    tracks.groups.forEach { group ->
        if (group.type != C.TRACK_TYPE_TEXT) return@forEach
        for (index in 0 until group.length) {
            if (!group.isTrackSupported(index)) continue
            val format = group.getTrackFormat(index)
            if (!isTurkishFormat(format)) continue
            val pick = TextPick(group, index)
            if (externalSubtitleUrl(format, externalSubtitleUrls) != null) return pick
            if (fallback == null) fallback = pick
        }
    }
    return fallback
}

private fun isTurkishFormat(format: Format): Boolean {
    return canonicalLanguage(format.language) == "tr" ||
        canonicalLanguage(format.label) == "tr" ||
        format.label?.contains("türk", ignoreCase = true) == true ||
        format.label?.contains("turkish", ignoreCase = true) == true
}

private fun buildTextRows(player: ExoPlayer, externalSubtitleUrls: Set<String>): List<TrackRow> {
    val tracks = player.currentTracks
    val parameters = player.trackSelectionParameters
    val textDisabled = parameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
    val rows = mutableListOf<TrackRow>()
    var anonymousIndex = 0

    tracks.groups.forEach { group ->
        if (group.type != C.TRACK_TYPE_TEXT) return@forEach
        val override = parameters.overrides[group.mediaTrackGroup]
        for (index in 0 until group.length) {
            if (!group.isTrackSupported(index)) continue
            val format = group.getTrackFormat(index)
            var label = subtitleLabel(format)
            if (label == "Altyazı") {
                anonymousIndex += 1
                label = "Altyazı $anonymousIndex"
            }
            rows += TrackRow(
                label = label,
                selected = !textDisabled && (
                    group.isTrackSelected(index) ||
                        override?.trackIndices?.contains(index) == true
                    ),
                group = group,
                index = index,
                isTurkish = isTurkishFormat(format),
                subtitleUrl = externalSubtitleUrl(format, externalSubtitleUrls)
            )
        }
    }

    // Ayni dil hem yayin (HLS) hem de harici SRT listesinde gelebildigi icin
    // gorunen etiketi ayni olan satirlardan yalnizca birini tut.
    val unique = LinkedHashMap<String, TrackRow>()
    rows.sortedByDescending { it.isTurkish }.forEach { row ->
        val key = row.label.lowercase(Locale.ROOT)
        val previous = unique[key]
        when {
            previous == null -> unique[key] = row
            row.selected && !previous.selected -> unique[key] = row
            row.subtitleUrl != null && previous.subtitleUrl == null -> unique[key] = row
        }
    }
    return unique.values.toList()
}

private fun buildAudioRows(player: ExoPlayer, originalLanguage: String?): List<TrackRow> {
    val tracks = player.currentTracks
    val parameters = player.trackSelectionParameters
    val raw = mutableListOf<Triple<Tracks.Group, Int, Format>>()

    tracks.groups.forEach { group ->
        if (group.type != C.TRACK_TYPE_AUDIO) return@forEach
        for (index in 0 until group.length) {
            if (!group.isTrackSupported(index)) continue
            raw += Triple(group, index, group.getTrackFormat(index))
        }
    }

    if (raw.isEmpty()) {
        return listOf(TrackRow(label = "Orijinal", selected = true))
    }

    val originalIndex = raw.indexOfFirst {
        canonicalLanguage(it.third.language) == canonicalLanguage(originalLanguage)
    }.takeIf { it >= 0 } ?: 0

    return raw.mapIndexed { rowIndex, (group, index, format) ->
        val isOriginal = rowIndex == originalIndex
        val language = languageDisplay(format.language) ?: languageDisplay(format.label)
        val label = when {
            isOriginal && language != null -> "$language - Orijinal"
            isOriginal -> "Orijinal"
            language != null -> language
            else -> "Ses ${rowIndex + 1}"
        }
        val override = parameters.overrides[group.mediaTrackGroup]
        TrackRow(
            label = label,
            selected = group.isTrackSelected(index) ||
                override?.trackIndices?.contains(index) == true,
            group = group,
            index = index,
            isOriginal = isOriginal
        )
    }
}

private fun isSubtitlesOff(player: ExoPlayer): Boolean {
    val parameters = player.trackSelectionParameters
    if (parameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)) return true
    return player.currentTracks.groups.none { group ->
        group.type == C.TRACK_TYPE_TEXT &&
            (0 until group.length).any { group.isTrackSelected(it) }
    }
}

private fun subtitleLabel(format: Format): String {
    val rawLabel = format.label?.trim().orEmpty()
    val base = languageDisplay(format.language)
        ?: languageDisplay(rawLabel)
        ?: rawLabel.takeIf { it.isNotBlank() }
        ?: "Altyazı"
    val lower = rawLabel.lowercase(Locale.ROOT)
    val variants = mutableListOf<String>()

    if ("british" in lower) variants += "BK"
    if ("european spanish" in lower) variants += "Avrupa"
    if ("brazilian" in lower) variants += "Brezilya"
    if ("simplified" in lower) variants += "Basitleştirilmiş"
    if ("traditional" in lower) variants += "Geleneksel"
    if ("[cc]" in lower || " sdh" in lower || "cc]" in lower) variants += "CC"

    return if (variants.isEmpty()) base else "$base (${variants.joinToString(", ")})"
}

private fun languageDisplay(raw: String?): String? {
    val key = normalizedLanguage(raw) ?: return null
    return languageNames[key]
}

private fun canonicalLanguage(raw: String?): String? {
    return when (val key = normalizedLanguage(raw)) {
        "eng" -> "en"
        "tur" -> "tr"
        "spa" -> "es"
        "fra", "fre" -> "fr"
        "deu", "ger" -> "de"
        "ita" -> "it"
        "por" -> "pt"
        "rus" -> "ru"
        "ara" -> "ar"
        "jpn" -> "ja"
        "kor" -> "ko"
        "zho", "chi" -> "zh"
        "hin" -> "hi"
        "pol" -> "pl"
        "nld", "dut" -> "nl"
        "swe" -> "sv"
        "dan" -> "da"
        "fin" -> "fi"
        "nor", "nb" -> "no"
        "ell" -> "el"
        "heb" -> "he"
        "ron" -> "ro"
        "hun" -> "hu"
        "ces" -> "cs"
        "hrv" -> "hr"
        "tha" -> "th"
        "vie" -> "vi"
        "ind" -> "id"
        "msa" -> "ms"
        "ben" -> "bn"
        "urd" -> "ur"
        "fas" -> "fa"
        "ukr" -> "uk"
        "srp" -> "sr"
        "bul" -> "bg"
        "slk" -> "sk"
        "slv" -> "sl"
        "isl" -> "is"
        "pan" -> "pa"
        else -> key
    }
}

private fun normalizedLanguage(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return raw.trim()
        .lowercase(Locale.ROOT)
        .substringBefore('[')
        .substringBefore('.')
        .substringBefore('-')
        .substringBefore('_')
        // "German (1)", "Spanish (2)" gibi numarali etiketlerde dili bulabilmek icin
        // parantezli eki at. (CC) gibi varyantlar rawLabel uzerinden ayrica ekleniyor.
        .substringBefore('(')
        // Arapca hareke/isaretlerini temizle: اَلْعَرَبِيَّةُ -> العربية
        .replace(Regex("[\u064B-\u065F\u0670]"), "")
        .trim()
        .takeIf { it.isNotBlank() }
}

private val languageNames: Map<String, String> = mapOf(
    "tr" to "Türkçe",
    "türkçe" to "Türkçe",
    "turkish" to "Türkçe",
    "en" to "İngilizce",
    "english" to "İngilizce",
    "es" to "İspanyolca",
    "español" to "İspanyolca",
    "spanish" to "İspanyolca",
    "fr" to "Fransızca",
    "français" to "Fransızca",
    "french" to "Fransızca",
    "de" to "Almanca",
    "deutsch" to "Almanca",
    "german" to "Almanca",
    "it" to "İtalyanca",
    "italiano" to "İtalyanca",
    "italian" to "İtalyanca",
    "pt" to "Portekizce",
    "português" to "Portekizce",
    "portuguese" to "Portekizce",
    "ru" to "Rusça",
    "русский" to "Rusça",
    "russian" to "Rusça",
    "ar" to "Arapça",
    "العربية" to "Arapça",
    "arabic" to "Arapça",
    "ja" to "Japonca",
    "日本語" to "Japonca",
    "japanese" to "Japonca",
    "ko" to "Korece",
    "한국어" to "Korece",
    "korean" to "Korece",
    "zh" to "Çince",
    "中文" to "Çince",
    "chinese" to "Çince",
    "hi" to "Hintçe",
    "हिन्दी" to "Hintçe",
    "hindi" to "Hintçe",
    "pl" to "Lehçe",
    "polish" to "Lehçe",
    "nl" to "Flemenkçe",
    "dutch" to "Flemenkçe",
    "sv" to "İsveççe",
    "swedish" to "İsveççe",
    "da" to "Danca",
    "danish" to "Danca",
    "fi" to "Fince",
    "finnish" to "Fince",
    "no" to "Norveççe",
    "norwegian" to "Norveççe",
    "el" to "Yunanca",
    "greek" to "Yunanca",
    "he" to "İbranice",
    "hebrew" to "İbranice",
    "ro" to "Romence",
    "romanian" to "Romence",
    "hu" to "Macarca",
    "hungarian" to "Macarca",
    "cs" to "Çekçe",
    "czech" to "Çekçe",
    "hr" to "Hırvatça",
    "croatian" to "Hırvatça",
    "th" to "Tayca",
    "thai" to "Tayca",
    "vi" to "Vietnamca",
    "vietnamese" to "Vietnamca",
    "id" to "Endonezce",
    "indonesian" to "Endonezce",
    "ms" to "Malayca",
    "malay" to "Malayca",
    "fil" to "Filipince",
    "filipino" to "Filipince",
    "bn" to "Bengalce",
    "bengali" to "Bengalce",
    "বাংলা" to "Bengalce",
    "ur" to "Urduca",
    "urdu" to "Urduca",
    "اردو" to "Urduca",
    "fa" to "Farsça",
    "persian" to "Farsça",
    "فارسی" to "Farsça",
    "uk" to "Ukraynaca",
    "ukrainian" to "Ukraynaca",
    "sr" to "Sırpça",
    "serbian" to "Sırpça",
    "bg" to "Bulgarca",
    "bulgarian" to "Bulgarca",
    "sk" to "Slovakça",
    "slovak" to "Slovakça",
    "sl" to "Slovence",
    "slovenian" to "Slovence",
    "is" to "İzlandaca",
    "icelandic" to "İzlandaca",
    "pa" to "Pencapça",
    "punjabi" to "Pencapça",
    "ਪੰਜਾਬੀ" to "Pencapça",
    "پنجابی" to "Pencapça",
    "ภาษาไทย" to "Tayca",
    "tiếng việt" to "Vietnamca",
    "sw" to "Svahili",
    "swahili" to "Svahili",
    "kiswahili" to "Svahili"
)

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1_000L)
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
