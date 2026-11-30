package com.cinemax.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(navController: NavController) {
    var movies by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    var tvShows by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            try { movies = RetrofitClient.tmdb.trendingMovies(TmdbConfig.API_KEY).results } catch (_: Exception) {}
            try { tvShows = RetrofitClient.tmdb.trendingTv(TmdbConfig.API_KEY).results } catch (_: Exception) {}
        }
    }

    Scaffold(
        containerColor = Color(0xFF0A0A0A),
        bottomBar = { BottomNavBar(navController) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            item {
                HeroBanner(movie = movies.firstOrNull(), navController = navController)
            }
            item { SectionRow(title = "Trend Filmler", items = movies, navController = navController) }
            item { SectionRow(title = "Popüler Diziler", items = tvShows, navController = navController) }
        }
    }
}

@Composable
fun HeroBanner(movie: TmdbMovie?, navController: NavController) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF2A0A3A), Color(0xFF0A0A0A))))
    ) {
        if (movie?.backdrop_path != null) {
            AsyncImage(
                model = TmdbConfig.IMAGE_BASE + "w1280" + movie.backdrop_path,
                contentDescription = movie.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(24.dp)
        ) {
            Text(movie?.displayTitle ?: "CineMax", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text(movie?.year ?: "", color = Color(0xFFCCCCCC), fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { movie?.id?.let { navController.navigate("detail/$it") } },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = androidx.compose.foundation.shape.CircleShape
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "İzle", tint = Color.Black)
                    Spacer(Modifier.width(4.dp))
                    Text("İzle", color = Color.Black, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { },
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Kaydet", tint = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text("Kaydet", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun SectionRow(title: String, items: List<TmdbMovie>, navController: NavController) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items) { movie ->
                Column(
                    modifier = Modifier
                        .width(140.dp)
                        .clickable { navController.navigate("detail/${movie.id}") }
                ) {
                    AsyncImage(
                        model = movie.poster_path?.let { TmdbConfig.IMAGE_BASE + "w342" + it },
                        contentDescription = movie.displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(140.dp)
                            .height(210.dp)
                            .background(Color(0xFF1F1F1F))
                    )
                    Text(
                        text = movie.displayTitle,
                        color = Color.White,
                        fontSize = 12.sp,
                        maxLines = 2,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(navController: NavController) {
    NavigationBar(containerColor = Color(0xFF0A0A0A)) {
        NavigationBarItem(
            selected = false,
            onClick = { navController.navigate("home") },
            icon = { Icon(Icons.Filled.Home, contentDescription = "Home", tint = Color.White) },
            label = null
        )
        NavigationBarItem(
            selected = false,
            onClick = { navController.navigate("saved") },
            icon = { Icon(Icons.Filled.Star, contentDescription = "Saved", tint = Color.White) },
            label = null
        )
        NavigationBarItem(
            selected = false,
            onClick = { navController.navigate("search") },
            icon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color.White) },
            label = null
        )
    }
}

@Composable
fun DetailScreen(tmdbId: String, navController: NavController) {
    var movie by remember { mutableStateOf<TmdbMovie?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(tmdbId) {
        scope.launch {
            try { movie = RetrofitClient.tmdb.movieDetail(tmdbId.toInt(), TmdbConfig.API_KEY) } catch (_: Exception) {}
        }
    }
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A)).padding(16.dp)) {
        Text(movie?.displayTitle ?: "Loading...", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(movie?.overview ?: "", color = Color(0xFFCCCCCC), fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { navController.navigate("player?url=https://vidly.pro/movie/$tmdbId") },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB829DD))
        ) { Text("İzle", color = Color.White) }
    }
}

@Composable
fun SavedScreen(navController: NavController) {
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A)).padding(16.dp)) {
        Text("Kaydedilenler", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SearchScreen(navController: NavController) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    val scope = rememberCoroutineScope()
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A)).padding(16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Ara") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                scope.launch {
                    try { results = RetrofitClient.tmdb.searchMovie(query, TmdbConfig.API_KEY).results } catch (_: Exception) {}
                }
            },
            modifier = Modifier.padding(top = 8.dp)
        ) { Text("Ara") }
        LazyColumn(modifier = Modifier.padding(top = 16.dp)) {
            items(results) { m ->
                Text(m.displayTitle, color = Color.White, modifier = Modifier.padding(8.dp).clickable { navController.navigate("detail/${m.id}") })
            }
        }
    }
}