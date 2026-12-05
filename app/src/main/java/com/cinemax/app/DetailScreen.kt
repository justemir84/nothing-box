package com.cinemax.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage

private val PageShape = RoundedCornerShape(4.dp)

@Composable
fun DetailScreen(mediaType: String, tmdbId: String, navController: NavController) {
    val isTv = mediaType == "tv"
    val context = LocalContext.current

    var movie by remember { mutableStateOf<TmdbMovie?>(null) }
    var episodes by remember { mutableStateOf<List<TmdbEpisode>>(emptyList()) }
    var episodesLoading by remember { mutableStateOf(false) }
    var selectedSeason by rememberSaveable { mutableIntStateOf(1) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var liked by remember { mutableStateOf(false) }

    LaunchedEffect(mediaType, tmdbId) {
        val id = tmdbId.toIntOrNull() ?: return@LaunchedEffect
        try {
            movie = if (isTv) {
                RetrofitClient.tmdb.tvDetail(id, TmdbConfig.API_KEY)
            } else {
                RetrofitClient.tmdb.movieDetail(id, TmdbConfig.API_KEY)
            }
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(movie?.id, selectedSeason, isTv) {
        val id = movie?.id ?: return@LaunchedEffect
        if (!isTv) return@LaunchedEffect
        episodesLoading = true
        episodes = emptyList()
        try {
            episodes = RetrofitClient.tmdb
                .tvSeason(id, selectedSeason, TmdbConfig.API_KEY)
                .episodes
                .sortedBy { it.episode_number }
        } catch (_: Exception) {
            episodes = emptyList()
        }
        episodesLoading = false
    }

    val saved = movie?.let { Watchlist.contains(it) } == true
    val age = movie?.certification?.takeIf { it.isNotBlank() } ?: "16"

    val tabs = if (isTv) {
        listOf("Bölüm", "Bunları da Beğenebilirsiniz")
    } else {
        listOf("Bunları da Beğenebilirsiniz", "İlgili", "Ayrıntılar")
    }

    val seasonNumbers = remember(movie?.seasons) {
        val list = movie?.seasons.orEmpty()
            .filter { it.season_number > 0 }
            .map { it.season_number }
            .distinct()
            .sorted()
        if (list.isNotEmpty()) list
        else (1..(movie?.number_of_seasons ?: 1)).toList()
    }

    val numericId = tmdbId.toIntOrNull() ?: 0
    val resume = if (numericId > 0) {
        WatchProgressStore.entries
            .filter {
                it.mediaType == mediaType &&
                    it.mediaId == numericId &&
                    it.started &&
                    !it.completed
            }
            .maxByOrNull { it.updatedAt }
    } else {
        null
    }

    LaunchedEffect(movie?.id, resume?.season) {
        val resumeSeason = resume?.season
        if (isTv && resumeSeason != null && resumeSeason > 0 && movie?.id != null) {
            selectedSeason = resumeSeason
        }
    }

    val resumeHere = resume?.takeIf { !isTv || it.season == selectedSeason }
    val playEpisode = if (isTv) {
        resumeHere?.episode ?: episodes.firstOrNull()?.episode_number ?: 1
    } else {
        1
    }
    val playProgress = resumeHere?.fraction
    val playLabel = if (isTv) "İzle: S$selectedSeason B$playEpisode" else "Şimdi İzle"

    fun openTrailer() {
        val trailer = movie?.videos?.results.orEmpty().firstOrNull {
            it.site == "YouTube" && (it.type == "Trailer" || it.type == "Teaser") && !it.key.isNullOrBlank()
        } ?: movie?.videos?.results.orEmpty().firstOrNull {
            it.site == "YouTube" && !it.key.isNullOrBlank()
        }
        val key = trailer?.key ?: return
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$key"))
        )
    }

    fun shareTitle() {
        val title = movie?.displayTitle ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "$title • CineMax")
        }
        context.startActivity(Intent.createChooser(intent, "Paylaş"))
    }

    CineMaxScaffold(currentRoute = "home", navController = navController) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item {
                DetailHero(
                    movie = movie,
                    isTv = isTv,
                    age = age,
                    onBack = { navController.popBackStack() },
                    onShare = { shareTitle() }
                )
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PageShape)
                    ) {
                        Button(
                            onClick = {
                                val path = if (isTv) {
                                    "/tv/$tmdbId/$selectedSeason/$playEpisode"
                                } else {
                                    "/movie/$tmdbId"
                                }
                                navController.navigate("player?path=$path")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = PageShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE8E8E8),
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = playLabel,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (playProgress != null && playProgress > 0f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth(playProgress)
                                    .height(3.dp)
                                    .background(Color.Black.copy(alpha = 0.7f))
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(modifier = Modifier.offset(x = (-14).dp)) {
                        DetailAction(
                            modifier = Modifier.width(90.dp),
                            icon = if (saved) Icons.Filled.Check else Icons.Filled.Add,
                            label = if (saved) "Listemde" else "Listem"
                        ) {
                            movie?.let { Watchlist.toggle(it) }
                        }
                        DetailAction(
                            modifier = Modifier.width(90.dp),
                            icon = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                            label = "Değerlendir"
                        ) {
                            liked = !liked
                        }
                        if (isTv) {
                            DetailAction(
                                modifier = Modifier.width(90.dp),
                                icon = Icons.Filled.Movie,
                                label = "Fragman"
                            ) { openTrailer() }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = movie?.overview?.takeIf { it.isNotBlank() }
                            ?: "Bu içerik için özet bulunmuyor.",
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp
                    )

                    val genres = movie?.genres.orEmpty().map { it.name }.filter { it.isNotBlank() }
                    if (genres.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = genres.joinToString("   "),
                            color = MaxColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (!isTv) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "4K UHD, HDR ve Dolby Atmos kullanılabilirliği plana ve cihaza bağlıdır.",
                            color = MaxColors.TextTertiary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    DetailTabs(
                        titles = tabs,
                        selected = selectedTab,
                        onSelect = { selectedTab = it }
                    )
                }
            }

            if (isTv) {
                if (selectedTab == 0) {
                    item {
                        SeasonSelector(
                            title = movie?.displayTitle ?: "Sezonlar",
                            seasonNumbers = seasonNumbers,
                            selected = selectedSeason,
                            onSelect = { selectedSeason = it }
                        )
                    }

                    if (episodesLoading) {
                        item { DetailLoadingRow() }
                    } else if (episodes.isEmpty()) {
                        item {
                            Text(
                                text = "Bu sezon için bölüm bulunamadı.",
                                color = MaxColors.TextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
                            )
                        }
                    } else {
                        items(episodes, key = { it.id }) { episode ->
                            EpisodeRow(
                                episode = episode,
                                age = age,
                                progress = WatchProgressStore.forEpisode(
                                    numericId,
                                    selectedSeason,
                                    episode.episode_number
                                )?.takeIf { it.started }?.fraction,
                                onClick = {
                                    navController.navigate(
                                        "player?path=/tv/$tmdbId/$selectedSeason/${episode.episode_number}"
                                    )
                                },
                                onMoreClick = {
                                    EpisodeActions.show(
                                        showTitle = movie?.displayTitle ?: "",
                                        showId = tmdbId,
                                        show = movie,
                                        episode = episode,
                                        season = selectedSeason,
                                        age = age
                                    )
                                }
                            )
                        }
                    }
                } else {
                    item {
                        SimilarRow(
                            movies = movie?.similar?.results.orEmpty(),
                            navController = navController
                        )
                    }
                }
            } else {
                when (selectedTab) {
                    0, 1 -> item {
                        SimilarRow(
                            movies = movie?.similar?.results.orEmpty(),
                            navController = navController
                        )
                    }
                    else -> item { DetailsTab(movie) }
                }
            }
        }
    }
}

@Composable
private fun DetailHero(
    movie: TmdbMovie?,
    isTv: Boolean,
    age: String,
    onBack: () -> Unit,
    onShare: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(460.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1B1B1B), Color.Black)
                )
            )
    ) {
        AsyncImage(
            model = movie?.backdrop_path?.let { TmdbConfig.IMAGE_BASE + "w1280" + it },
            contentDescription = movie?.displayTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.45f),
                        0.35f to Color.Transparent,
                        0.68f to Color.Black.copy(alpha = 0.55f),
                        1f to Color.Black
                    )
                )
        )

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Geri",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }

        IconButton(
            onClick = onShare,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = "Paylaş",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            if (isTv) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "CineMax",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "ORİJİNAL",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp
                    )
                }
                Spacer(Modifier.height(2.dp))
            }

            Text(
                text = movie?.displayTitle ?: "Yükleniyor…",
                color = Color.White,
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 40.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetaBadge(age)
                MetaBadge("HD")
                Icon(
                    imageVector = Icons.Filled.ClosedCaption,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = heroMeta(movie, isTv),
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun heroMeta(movie: TmdbMovie?, isTv: Boolean): String {
    if (movie == null) return ""
    return if (isTv) {
        val seasons = movie.number_of_seasons ?: 0
        if (seasons > 0) "$seasons Sezon" else ""
    } else {
        val parts = mutableListOf<String>()
        formatRuntime(movie.runtime)?.let { parts.add(it) }
        if (movie.year.isNotEmpty()) parts.add(movie.year)
        if (parts.isEmpty()) "4K UHD" else parts.joinToString("   ")
    }
}

private fun formatRuntime(minutes: Int?): String? {
    if (minutes == null || minutes <= 0) return null
    val hours = minutes / 60
    val mins = minutes % 60
    return when {
        hours > 0 && mins > 0 -> "$hours sa $mins dk"
        hours > 0 -> "$hours sa"
        else -> "$mins dk"
    }
}

@Composable
private fun DetailAction(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(PageShape)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DetailTabs(titles: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(),
            color = Color.White.copy(alpha = 0.3f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(34.dp)
        ) {
            titles.forEachIndexed { index, title ->
                val isSelected = index == selected
                Column(
                    modifier = Modifier
                        .clip(PageShape)
                        .clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(7.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (isSelected) Color.White else Color.Transparent)
                    )
                }
            }
        }
    }
}

@Composable
private fun SeasonSelector(
    title: String,
    seasonNumbers: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(MaxColors.SurfaceVariant)
                .clickable {
                    SeasonPicker.show(
                        title = title,
                        seasons = seasonNumbers,
                        selected = selected,
                        onSelect = onSelect
                    )
                }
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$selected. Sezon",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Sezon seç",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun EpisodeRow(
    episode: TmdbEpisode,
    age: String,
    progress: Float? = null,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .width(130.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaxColors.SurfaceVariant)
            ) {
                AsyncImage(
                    model = episode.still_path?.let { TmdbConfig.IMAGE_BASE + "w300" + it },
                    contentDescription = episode.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.4f))
                            )
                        )
                )
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Oynat",
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .size(20.dp)
                )

                if (progress != null && progress > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .background(Color.White)
                    )
                }
            }

            Spacer(Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${episode.episode_number}. ${episode.name ?: ""}",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetaBadge(age)
                    Icon(
                        imageVector = Icons.Filled.ClosedCaption,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(13.dp)
                    )
                    val runtime = formatRuntime(episode.runtime)
                    if (runtime != null) {
                        Text(
                            text = runtime,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                    val year = episode.air_date?.take(4).orEmpty()
                    if (year.isNotEmpty()) {
                        Text(
                            text = year,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Bölüm hakkında daha fazla",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (!episode.overview.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = episode.overview ?: "",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 13.sp,
                lineHeight = 17.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 26.dp)
            )
        }
    }
}

@Composable
private fun SimilarRow(movies: List<TmdbMovie>, navController: NavController) {
    if (movies.isEmpty()) {
        Text(
            text = "Benzer içerik bulunamadı.",
            color = MaxColors.TextSecondary,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
        )
        return
    }

    LazyRow(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(movies) { item ->
            PosterCard(
                movie = item,
                navController = navController,
                modifier = Modifier.width(152.dp)
            )
        }
    }
}

@Composable
private fun DetailsTab(movie: TmdbMovie?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DetailInfoRow("Durum", movie?.status ?: "—")
        DetailInfoRow(
            "Orijinal Dil",
            movie?.original_language?.uppercase() ?: "—"
        )
        DetailInfoRow(
            "Çıkış Tarihi",
            (movie?.release_date ?: movie?.first_air_date)?.takeIf { it.isNotBlank() } ?: "—"
        )
        DetailInfoRow(
            "Puan",
            movie?.rating?.takeIf { it.isNotBlank() }?.let { "$it / 10" } ?: "—"
        )
        DetailInfoRow(
            "Süre",
            formatRuntime(movie?.runtime) ?: "—"
        )
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = MaxColors.TextSecondary,
            fontSize = 13.sp,
            modifier = Modifier.width(130.dp)
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DetailLoadingRow() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = Color.White,
            strokeWidth = 2.dp,
            modifier = Modifier.size(26.dp)
        )
    }
}
