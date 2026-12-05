package com.cinemax.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage

private data class HomeCategory(
    val title: String,
    val genres: String? = null,
    val keywords: String? = null,
    val companies: String? = null,
    val minVotes: Int? = null,
    val tvGenres: String? = null,
    val tvKeywords: String? = null,
    val tvMinVotes: Int? = null
)

private object HomeCategories {
    val all = listOf(
        HomeCategory(
            "Drama",
            genres = "18",
            minVotes = 100,
            tvGenres = "18",
            tvMinVotes = 100
        ),
        HomeCategory(
            "Uzay Yolculuğu",
            genres = "878",
            keywords = "3801",
            minVotes = 50,
            tvGenres = "10765",
            tvKeywords = "9882",
            tvMinVotes = 20
        ),
        HomeCategory(
            "Bolca Kahkaha",
            genres = "35",
            minVotes = 100,
            tvGenres = "35",
            tvMinVotes = 100
        ),
        HomeCategory("Warner Bros. Filmleri", companies = "174", minVotes = 50)
    )
}

@Composable
fun HomeScreen(navController: NavController) {
    var movies by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    var tvShows by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    var popularMovies by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    var popularTv by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    var categoryRows by remember {
        mutableStateOf<List<Pair<String, List<TmdbMovie>>>>(emptyList())
    }

    var drawerOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = drawerOpen) { drawerOpen = false }

    LaunchedEffect(Unit) {
        try {
            movies = RetrofitClient.tmdb.trendingMovies(TmdbConfig.API_KEY).results
        } catch (e: Exception) {
            android.util.Log.e("CineMax", "trendingMovies failed", e)
        }
        try {
            tvShows = RetrofitClient.tmdb.trendingTv(TmdbConfig.API_KEY).results
        } catch (e: Exception) {
            android.util.Log.e("CineMax", "trendingTv failed", e)
        }
        try {
            popularMovies = RetrofitClient.tmdb.popularMovies(TmdbConfig.API_KEY).results
        } catch (e: Exception) {
            android.util.Log.e("CineMax", "popularMovies failed", e)
        }
        try {
            popularTv = RetrofitClient.tmdb.popularTv(TmdbConfig.API_KEY).results
        } catch (e: Exception) {
            android.util.Log.e("CineMax", "popularTv failed", e)
        }
        HomeCategories.all.forEach { category ->
            try {
                val movieResults = RetrofitClient.tmdb.discoverMovies(
                    apiKey = TmdbConfig.API_KEY,
                    genres = category.genres,
                    keywords = category.keywords,
                    companies = category.companies,
                    minVotes = category.minVotes
                ).results

                val tvResults = if (category.tvGenres != null) {
                    runCatching {
                        RetrofitClient.tmdb.discoverTv(
                            apiKey = TmdbConfig.API_KEY,
                            genres = category.tvGenres,
                            keywords = category.tvKeywords,
                            minVotes = category.tvMinVotes
                        ).results
                    }.getOrElse { emptyList() }
                } else {
                    emptyList()
                }

                // Film ve dizileri dönüşümlü olarak birleştir.
                val merged = buildList<TmdbMovie> {
                    val max = maxOf(movieResults.size, tvResults.size)
                    for (index in 0 until max) {
                        movieResults.getOrNull(index)?.let { add(it) }
                        tvResults.getOrNull(index)?.let { add(it) }
                    }
                }.distinctBy { "${it.mediaType}-${it.id}" }

                if (merged.isNotEmpty()) {
                    categoryRows = categoryRows + (category.title to merged)
                }
            } catch (e: Exception) {
                android.util.Log.e("CineMax", "${category.title} failed", e)
            }
        }
    }

    val heroItems = remember(movies, tvShows) {
        (movies + tvShows)
            .filter { it.backdrop_path != null }
            .distinctBy { "${it.mediaType}-${it.id}" }
            .take(5)
    }

    val forYou = remember(movies, tvShows) {
        (tvShows + movies)
            .distinctBy { "${it.mediaType}-${it.id}" }
            .take(12)
    }

    val continueWatching = WatchProgressStore.continueWatching()

    val homeListState = rememberLazyListState()
    var bottomBarOffset by remember { mutableFloatStateOf(0f) }
    val bottomBarHeightPx = with(LocalDensity.current) { 46.dp.toPx() }
    val bottomBarScrollConnection = remember(bottomBarHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y != 0f && bottomBarHeightPx > 0f) {
                    bottomBarOffset =
                        (bottomBarOffset - available.y / bottomBarHeightPx).coerceIn(0f, 1f)
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(Unit) { bottomBarOffset = 0f }

    Box(modifier = Modifier.fillMaxSize()) {
        CineMaxScaffold(
            currentRoute = "home",
            navController = navController,
            bottomBarOffsetFraction = bottomBarOffset
        ) { _ ->
            LazyColumn(
                state = homeListState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(bottomBarScrollConnection),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                item {
                    HeroSection(
                        heroItems = heroItems,
                        navController = navController,
                        onMenu = { drawerOpen = true }
                    )
                }

                if (forYou.isNotEmpty()) {
                    item { SectionHeader("Sizin İçin Önerilenler") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(forYou, key = { "${it.mediaType}-${it.id}" }) { movie ->
                                LandscapeCard(movie = movie, navController = navController)
                            }
                        }
                    }
                }

                if (continueWatching.isNotEmpty()) {
                    item { SectionHeader("İzlemeye Devam Edin") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                continueWatching,
                                key = { "devam-${it.key}" }
                            ) { entry ->
                                LandscapeCard(
                                    movie = entry.toMovie(),
                                    navController = navController,
                                    progress = entry.fraction
                                )
                            }
                        }
                    }
                }

                if (tvShows.isNotEmpty()) {
                    item { SectionHeader("Trend Diziler") }
                    item {
                        PosterRow(items = tvShows, navController = navController)
                    }
                }

                if (popularMovies.isNotEmpty()) {
                    item { SectionHeader("Popüler Filmler") }
                    item {
                        PosterRow(items = popularMovies, navController = navController)
                    }
                }

                if (popularTv.isNotEmpty()) {
                    item { SectionHeader("Yeni Çıkanlar") }
                    item {
                        PosterRow(items = popularTv, navController = navController)
                    }
                }

                categoryRows.forEach { (title, items) ->
                    if (items.isNotEmpty()) {
                        item(key = "category-header-$title") { SectionHeader(title) }
                        item(key = "category-row-$title") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(items, key = { "cat-${it.id}" }) { movie ->
                                    LandscapeCard(
                                        movie = movie,
                                        navController = navController
                                    )
                                }
                            }
                        }
                    }
                }

                if (forYou.isEmpty()) {
                    item { HomeLoadingRow() }
                }
            }
        }

        AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn(tween(130)),
            exit = fadeOut(tween(130))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.96f),
                                0.42f to Color.Black.copy(alpha = 0.92f),
                                0.72f to Color.Black.copy(alpha = 0.78f),
                                1.0f to Color.Black.copy(alpha = 0.56f)
                            )
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { }
            ) {
                MaxDrawer(
                    onClose = { drawerOpen = false },
                    onNavigate = { route ->
                        drawerOpen = false
                        navController.navigate(route)
                    }
                )
            }
        }
    }
}

@Composable
private fun HeroSection(
    heroItems: List<TmdbMovie>,
    navController: NavController,
    onMenu: () -> Unit
) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val heroHeight = (screenHeight * 0.72f).coerceIn(460.dp, 640.dp)
    val pagerState = rememberPagerState(pageCount = { heroItems.size.coerceAtLeast(1) })

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight)
            .background(Color.Black)
    ) {
        if (heroItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1B1B1B), Color.Black)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, end = 20.dp, bottom = 60.dp)
            ) {
                Text(
                    text = "CineMax",
                    color = Color.White,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 44.sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Filmler ve diziler yükleniyor…",
                    color = MaxColors.TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                HeroPage(movie = heroItems[page], navController = navController)
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                repeat(heroItems.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(if (selected) 7.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                    )
                }
            }
        }

        MaxTopBar(
            onMenu = onMenu,
            onNotifications = { navController.navigate("updates") },
            onProfile = { navController.navigate("profile") }
        )
    }
}

@Composable
private fun HeroPage(movie: TmdbMovie, navController: NavController) {
    val saved = Watchlist.contains(movie)

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = movie.backdrop_path?.let { TmdbConfig.IMAGE_BASE + "w1280" + it },
            contentDescription = movie.displayTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.55f),
                        0.34f to Color.Transparent,
                        0.66f to Color.Black.copy(alpha = 0.45f),
                        1f to Color.Black
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 16.dp, bottom = 46.dp)
        ) {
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

            Text(
                text = movie.displayTitle,
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 42.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetaBadge("HD")
                Text(
                    text = movie.metaLine,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Şimdi İzle",
                    tint = Color.White,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable {
                            navController.navigate("detail/${movie.mediaType}/${movie.id}")
                        }
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Şimdi İzle",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        navController.navigate("detail/${movie.mediaType}/${movie.id}")
                    }
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = { Watchlist.toggle(movie) },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = if (saved) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = if (saved) "Listemden çıkar" else "Listeme ekle",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterRow(items: List<TmdbMovie>, navController: NavController) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items, key = { "${it.mediaType}-${it.id}" }) { movie ->
            PosterCard(
                movie = movie,
                navController = navController,
                modifier = Modifier.width(128.dp)
            )
        }
    }
}

@Composable
private fun HomeLoadingRow() {
    Column {
        SectionHeader("Sizin İçin Önerilenler")
        RowPlaceholder(height = 140.dp, cardWidth = 250.dp, landscape = true)
        Spacer(Modifier.height(24.dp))
        SectionHeader("Trend Diziler")
        RowPlaceholder(height = 190.dp, cardWidth = 128.dp)
    }
}

@Composable
private fun MaxDrawer(onClose: () -> Unit, onNavigate: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(bottom = 32.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Kapat",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        DrawerTitle("Diziler") { onNavigate("search?type=tv") }
        DrawerTitle("Filmler") { onNavigate("search?type=movie") }
        DrawerTitle("Öne Çıkanlar") { onNavigate("search?type=tv") }
        DrawerTitle("Canlı Kanallar") { onNavigate("search?type=tv") }
        DrawerTitle("Spor") { onNavigate("search?type=movie") }
        DrawerTitle("Kategoriler") { }

        DrawerSectionDivider()

        TmdbGenres.categories.forEach { category ->
            DrawerCategory(category.name) {
                onNavigate("search?genre=${category.id}")
            }
        }

        Spacer(Modifier.height(18.dp))

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp),
            color = Color.White.copy(alpha = 0.12f)
        )
        Text(
            text = "CineMax",
            color = MaxColors.TextTertiary,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
        )
    }
}
