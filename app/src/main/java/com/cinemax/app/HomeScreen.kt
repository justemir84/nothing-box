package com.cinemax.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController

@Composable
fun HomeScreen(navController: NavController) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A)),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            // Hero banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .background(Brush.verticalGradient(listOf(Color(0xFF2A0A3A), Color(0xFF0A0A0A))))
            ) {
                Column(modifier = Modifier.align(androidx.compose.ui.Alignment.BottomStart).padding(24.dp)) {
                    Text("Featured Title", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Text("Action · 2026 · 4K", color = Color(0xFFCCCCCC), fontSize = 14.sp)
                }
            }
        }
        item { SectionRow(title = "Trending Movies") }
        item { SectionRow(title = "Popular TV Shows") }
        item { SectionRow(title = "Top Rated") }
    }
}

@Composable
fun SectionRow(title: String) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(10) { idx ->
                Box(
                    modifier = Modifier
                        .width(140.dp)
                        .height(210.dp)
                        .background(Color(0xFF1F1F1F))
                )
            }
        }
    }
}

@Composable
fun DetailScreen(tmdbId: String, navController: NavController) {
    androidx.compose.material3.Text("Detail: $tmdbId", color = Color.White)
}

