package com.cinemax.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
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
        Watchlist.init(applicationContext)
        WatchProgressStore.init(applicationContext)
        Profiles.init(applicationContext)
        AppPrefs.init(applicationContext)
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
fun CineMaxApp() {
    val navController = rememberNavController()
    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize()
        ) {
            composable("home") { HomeScreen(navController) }
            composable("saved") { SavedScreen(navController) }
            composable("profile") { ProfileHubScreen(navController) }
            composable("updates") { UpdatesScreen(navController) }
            composable("profiles/manage") { ManageProfilesScreen(navController) }
            composable(
                route = "profiles/edit/{profileId}",
                arguments = listOf(navArgument("profileId") { type = NavType.StringType })
            ) { backStack ->
                EditProfileScreen(
                    profileId = backStack.arguments?.getString("profileId") ?: "",
                    navController = navController
                )
            }
            composable("settings") { AppSettingsScreen(navController) }
            composable("settings/playback") { PlaybackSettingsScreen(navController) }
            composable("settings/notifications") { NotificationSettingsScreen(navController) }
            composable("settings/parental") { ParentalSettingsScreen(navController) }
            composable("settings/about") { AboutScreen(navController) }
            composable("account") { AccountScreen(navController) }
            composable("subscription") { SubscriptionScreen(navController) }
            composable("privacy") { PrivacyScreen(navController) }
            composable(
                route = "search?type={type}&genre={genre}",
                arguments = listOf(
                    navArgument("type") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("genre") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStack ->
                SearchScreen(
                    navController = navController,
                    type = backStack.arguments?.getString("type"),
                    genre = backStack.arguments?.getString("genre")
                )
            }
            composable("detail/{mediaType}/{tmdbId}") { backStack ->
                val type = backStack.arguments?.getString("mediaType") ?: "movie"
                val id = backStack.arguments?.getString("tmdbId") ?: ""
                DetailScreen(mediaType = type, tmdbId = id, navController = navController)
            }
            composable(
                route = "player?path={path}",
                arguments = listOf(navArgument("path") { type = NavType.StringType })
            ) { backStack ->
                val path = backStack.arguments?.getString("path") ?: ""
                PlayerScreen(vidlyPath = path, navController = navController)
            }
        }
        ContentActionsSheetHost(navController = navController)
        SeasonPickerHost()
        EpisodeActionsHost(navController = navController)
    }
}
