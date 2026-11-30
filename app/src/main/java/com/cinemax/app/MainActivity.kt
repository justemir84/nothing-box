package com.cinemax.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CineMaxTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0A0A0A)) {
                    CineMaxApp()
                }
            }
        }
    }
}

@Composable
fun CineMaxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFFB829DD),
        secondary = Color(0xFF00D4FF),
        background = Color(0xFF0A0A0A),
        surface = Color(0xFF1A1A1A)
    ), content = content)
}

@Composable
fun CineMaxApp() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "home") {
        composable("home") { HomeScreen(navController) }
        composable("saved") { SavedScreen(navController) }
        composable("search") { SearchScreen(navController) }
        composable("detail/{tmdbId}") { backStack ->
            val id = backStack.arguments?.getString("tmdbId") ?: ""
            DetailScreen(tmdbId = id, navController = navController)
        }
        composable(
            route = "player?url={url}",
            arguments = listOf(navArgument("url") { type = NavType.StringType })
        ) { backStack ->
            val url = backStack.arguments?.getString("url") ?: ""
            PlayerScreen(streamUrl = url, navController = navController)
        }
    }
}