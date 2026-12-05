package com.cinemax.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage

@Composable
fun SavedScreen(navController: NavController) {
    var selectedTab by remember { mutableIntStateOf(0) }

    // Listem: kullanıcının kaydettiği içerikler.
    // İzlemeye Devam Edin: gerçek oynatma ilerlemesi olan içerikler.
    val watchlist = Watchlist.items.toList()
    val continueWatching = WatchProgressStore.continueWatching()

    val rows: List<SavedItem> = if (selectedTab == 0) {
        watchlist.map { SavedItem(movie = it, showBadges = true) }
    } else {
        continueWatching.map {
            SavedItem(
                movie = it.toMovie(),
                progress = it.fraction,
                subtitle = it.continueLabel
            )
        }
    }

    CineMaxScaffold(currentRoute = "saved", navController = navController) { _ ->
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            SavedHeader(onProfile = { navController.navigate("profile") })

            SavedTabs(selectedTab = selectedTab, onSelect = { selectedTab = it })

            if (rows.isEmpty()) {
                EmptySavedState(tab = selectedTab)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 22.dp, bottom = 100.dp)
                ) {
                    items(
                        items = rows,
                        key = { "${it.movie.mediaType}-${it.movie.id}" }
                    ) { row ->
                        SavedRow(
                            movie = row.movie,
                            navController = navController,
                            index = rows.indexOf(row),
                            progress = row.progress,
                            subtitle = row.subtitle,
                            showBadges = row.showBadges
                        )
                    }
                }
            }
        }
    }
}

private data class SavedItem(
    val movie: TmdbMovie,
    val progress: Float? = null,
    val subtitle: String? = null,
    val showBadges: Boolean = false
)

@Composable
private fun SavedHeader(onProfile: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(92.dp)
            .padding(start = 22.dp, end = 38.dp)
    ) {
        Text(
            text = "Listem",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center)
        )
        ProfileAvatar(
            profile = Profiles.selected,
            size = 24.dp,
            modifier = Modifier.align(Alignment.CenterEnd),
            onClick = onProfile
        )
    }
}

@Composable
private fun SavedTabs(selectedTab: Int, onSelect: (Int) -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            thickness = 1.5.dp,
            color = Color.White.copy(alpha = 0.32f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, top = 4.dp)
        ) {
            SavedTab(
                text = "Listem",
                selected = selectedTab == 0,
                modifier = Modifier.width(IntrinsicSize.Max),
                onClick = { onSelect(0) }
            )
            Spacer(Modifier.width(6.dp))
            SavedTab(
                text = "İzlemeye Devam Edin",
                selected = selectedTab == 1,
                modifier = Modifier.width(IntrinsicSize.Max),
                onClick = { onSelect(1) }
            )
        }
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
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 3.dp, bottom = 2.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) Color.White else Color.Transparent)
        )
    }
}

@Composable
private fun SavedRow(
    movie: TmdbMovie,
    navController: NavController,
    index: Int,
    progress: Float? = null,
    subtitle: String? = null,
    showBadges: Boolean = false
) {
    val hasNewEpisode = showBadges && movie.mediaType == "tv" && index % 3 == 0
    val isSeasonFinale = showBadges && movie.mediaType == "tv" && index % 4 == 1

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { navController.navigate("detail/${movie.mediaType}/${movie.id}") }
            .padding(horizontal = 22.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(146.dp)
                .aspectRatio(16f / 9f)
                .background(MaxColors.SurfaceVariant)
        ) {
            AsyncImage(
                model = movie.backdrop_path?.let { TmdbConfig.IMAGE_BASE + "w300" + it },
                contentDescription = movie.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            if (hasNewEpisode) {
                Text(
                    text = "Yeni Bölüm",
                    color = Color.Black,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .background(Color.White)
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }

            if (isSeasonFinale) {
                Text(
                    text = "Sezon Finali",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }

            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp),
                    color = Color.White,
                    trackColor = Color.Transparent
                )
            }
        }

        Spacer(Modifier.width(10.dp))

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
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = MaxColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            } else if (movie.mediaType == "movie" && movie.year.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = movie.year,
                    color = Color(0xFFD0D0D0),
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }

        Box(
            modifier = Modifier
                .padding(start = 4.dp, end = 2.dp)
                .size(32.dp)
                .clickable { ContentActions.show(movie) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "Daha fazla",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun EmptySavedState(tab: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (tab == 0) Icons.Filled.Bookmark else Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(40.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (tab == 0) "Listeniz henüz boş" else "İzlemeye devam edin",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (tab == 0) {
                "Bir film veya diziyi Listem'e ekleyerek burada toplayın."
            } else {
                "İzlemeye başladığınız içerikler burada görünecek."
            },
            color = MaxColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center
        )
    }
}
