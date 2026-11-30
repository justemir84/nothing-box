package com.cinemax.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(navController: NavController, type: String?, genre: String?) {
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    var trendingTv by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    var trendingMovies by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    val genreId = remember(genre) { genre?.toIntOrNull() }
    val genreLabel = remember(genreId) {
        TmdbGenres.categories.firstOrNull { it.id == genreId }?.name
    }

    LaunchedEffect(type, genreId) {
        if (type != "movie") {
            try {
                trendingTv = RetrofitClient.tmdb.trendingTv(TmdbConfig.API_KEY).results
            } catch (_: Exception) {
            }
        }
        if (type != "tv") {
            try {
                trendingMovies = RetrofitClient.tmdb.trendingMovies(TmdbConfig.API_KEY).results
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        delay(350)
        loading = true
        try {
            results = RetrofitClient.tmdb.searchMulti(trimmed, TmdbConfig.API_KEY).results
                .filter { it.media_type == "movie" || it.media_type == "tv" }
        } catch (_: Exception) {
            results = emptyList()
        }
        loading = false
    }

    val filteredTv = remember(trendingTv, genreId) {
        if (genreId == null) trendingTv else trendingTv.filter { it.hasGenre(genreId) }
    }
    val filteredMovies = remember(trendingMovies, genreId) {
        if (genreId == null) trendingMovies else trendingMovies.filter { it.hasGenre(genreId) }
    }
    val visibleResults = remember(results, type) {
        if (type == null) results else results.filter { it.mediaType == type }
    }
    val isSearching = query.trim().length >= 2

    CineMaxScaffold(currentRoute = "search", navController = navController) { _ ->
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            SearchBar(query = query, onQueryChange = { query = it })

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                if (isSearching) {
                    item { SectionHeader("Sonuçlar") }
                    when {
                        loading -> item { LoadingIndicator() }
                        visibleResults.isEmpty() -> item {
                            Text(
                                text = "Sonuç bulunamadı",
                                color = MaxColors.TextSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)
                            )
                        }
                        else -> posterGrid(visibleResults, navController)
                    }
                } else if (genreLabel != null) {
                    val combined = (filteredTv + filteredMovies)
                        .distinctBy { "${it.mediaType}-${it.id}" }
                    item { SectionHeader(genreLabel) }
                    if (combined.isEmpty()) {
                        item {
                            Text(
                                text = "Bu kategoride içerik bulunamadı",
                                color = MaxColors.TextSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)
                            )
                        }
                    } else {
                        posterGrid(combined, navController)
                    }
                } else if (type == "tv") {
                    item { SectionHeader("Diziler") }
                    posterGrid(filteredTv, navController)
                } else if (type == "movie") {
                    item { SectionHeader("Filmler") }
                    posterGrid(filteredMovies, navController)
                } else {
                    if (filteredTv.isNotEmpty()) {
                        item { SectionHeader("Trend Diziler") }
                        posterGrid(filteredTv, navController)
                    }
                    if (filteredMovies.isNotEmpty()) {
                        item { SectionHeader("Sizin İçin Önerilenler") }
                        posterGrid(filteredMovies, navController)
                    }
                    if (filteredTv.isEmpty() && filteredMovies.isEmpty()) {
                        item { LoadingIndicator() }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaxColors.SurfaceVariant)
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.weight(1f),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Filmleri, programları ve daha fazlasını arayın",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Temizle",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun LazyListScope.posterGrid(
    items: List<TmdbMovie>,
    navController: NavController
) {
    items.chunked(2).forEachIndexed { index, row ->
        item(key = "grid-$index-${row.first().mediaType}-${row.first().id}") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { movie ->
                    PosterCard(
                        movie = movie,
                        navController = navController,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LoadingIndicator() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = Color.White,
            strokeWidth = 2.dp,
            modifier = Modifier.size(28.dp)
        )
    }
}
