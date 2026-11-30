package com.cinemax.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage

@Composable
fun SavedScreen(navController: NavController) {
    var trending by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        try {
            trending = RetrofitClient.tmdb.trendingAll(TmdbConfig.API_KEY).results
                .filter { it.media_type == "movie" || it.media_type == "tv" || it.media_type == null }
        } catch (_: Exception) {
        }
    }

    val watchlist = Watchlist.items.toList()
    val list = if (watchlist.isNotEmpty()) watchlist else trending

    CineMaxScaffold(currentRoute = "saved", navController = navController) { _ ->
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            SavedHeader()

            SavedTabs(selectedTab = selectedTab, onSelect = { selectedTab = it })

            if (list.isEmpty()) {
                EmptySavedState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp)
                ) {
                    items(
                        items = list,
                        key = { "${it.mediaType}-${it.id}" }
                    ) { movie ->
                        SavedRow(
                            movie = movie,
                            navController = navController,
                            showProgress = selectedTab == 1,
                            index = list.indexOf(movie)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(62.dp)
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Favorilerim",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center)
        )
        UserAvatar(modifier = Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
private fun SavedTabs(selectedTab: Int, onSelect: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            SavedTab(
                text = "Listem",
                selected = selectedTab == 0,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(0) }
            )
            SavedTab(
                text = "İzlemeye Devam Edin",
                selected = selectedTab == 1,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(1) }
            )
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
    }
}

@Composable
private fun SavedTab(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else MaxColors.TextSecondary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(if (selected) Color.White else Color.Transparent)
        )
    }
}

@Composable
private fun SavedRow(
    movie: TmdbMovie,
    navController: NavController,
    showProgress: Boolean,
    index: Int
) {
    val hasNewEpisode = !showProgress && index % 3 == 0
    val isSeasonFinale = !showProgress && index % 4 == 1
    val progress = 0.2f + (movie.id % 60) / 100f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { navController.navigate("detail/${movie.mediaType}/${movie.id}") }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(148.dp)
                .aspectRatio(16f / 9f)
                .clip(MaxCardShape)
                .background(MaxColors.SurfaceVariant)
        ) {
            AsyncImage(
                model = movie.backdrop_path?.let { TmdbConfig.IMAGE_BASE + "w300" + it },
                contentDescription = movie.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.25f),
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.55f)
                        )
                    )
            )

            if (hasNewEpisode) {
                Text(
                    text = "Yeni Bölüm",
                    color = Color.Black,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .background(Color.White)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            if (isSeasonFinale) {
                Text(
                    text = "Sezon Finali",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            if (showProgress) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f)
                )
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = movie.displayTitle,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 20.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (showProgress) {
                    "S1 B${(movie.id % 8) + 1} • ${(movie.id % 40) + 8} dk kaldı"
                } else {
                    movie.year.ifEmpty { movie.mediaType.uppercase() }
                },
                color = MaxColors.TextSecondary,
                fontSize = 13.sp,
                maxLines = 1
            )
        }

        Icon(
            imageVector = Icons.Filled.MoreVert,
            contentDescription = "Daha fazla",
            tint = Color.White,
            modifier = Modifier
                .padding(start = 8.dp)
                .size(20.dp)
        )
    }
}

@Composable
private fun EmptySavedState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.BookmarkBorder,
            contentDescription = null,
            tint = MaxColors.TextTertiary,
            modifier = Modifier.size(44.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Listeniz henüz boş",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Bir film veya diziyi kaydederek burada toplayın.",
            color = MaxColors.TextSecondary,
            fontSize = 14.sp
        )
    }
}
