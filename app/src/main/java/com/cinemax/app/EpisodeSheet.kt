package com.cinemax.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import java.util.Locale

/** Bölüm satırındaki üç nokta menüsünün durumu. */
object EpisodeActions {
    data class Request(
        val showTitle: String,
        val showId: String,
        val show: TmdbMovie?,
        val episode: TmdbEpisode,
        val season: Int,
        val age: String
    )

    var request by mutableStateOf<Request?>(null)
        private set

    fun show(
        showTitle: String,
        showId: String,
        show: TmdbMovie?,
        episode: TmdbEpisode,
        season: Int,
        age: String
    ) {
        request = Request(
            showTitle = showTitle,
            showId = showId,
            show = show,
            episode = episode,
            season = season,
            age = age
        )
    }

    fun dismiss() {
        request = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodeActionsHost(navController: NavController) {
    val request = EpisodeActions.request ?: return
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = { EpisodeActions.dismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
        containerColor = Color(0xFF1C1C1C),
        contentColor = Color.White,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        dragHandle = { EpisodeSheetHandle() }
    ) {
        EpisodeSheetContent(
            request = request,
            onDismiss = { EpisodeActions.dismiss() },
            onPlay = {
                EpisodeActions.dismiss()
                navController.navigate(
                    "player?path=/tv/${request.showId}/${request.season}/${request.episode.episode_number}"
                )
            }
        )
    }
}

@Composable
private fun EpisodeSheetHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFFC9C9C9))
        )
    }
}

@Composable
private fun EpisodeSheetContent(
    request: EpisodeActions.Request,
    onDismiss: () -> Unit,
    onPlay: () -> Unit
) {
    val episode = request.episode
    val show = request.show
    val saved = show?.let { Watchlist.contains(it) } == true
    val credits = show?.aggregate_credits
    val leadCast = credits?.cast.orEmpty()
        .sortedBy { it.order ?: Int.MAX_VALUE }
        .mapNotNull { it.name?.takeIf { name -> name.isNotBlank() } }
        .distinct()
        .take(6)
        .joinToString(", ")
    val directors = crewNames(show, setOf("Director"), 4)
    val writers = crewNames(show, setOf("Writer", "Screenplay", "Teleplay", "Story"), 5)
    val producers = crewNames(show, setOf("Producer", "Executive Producer"), 6)
    val creators = show?.created_by.orEmpty()
        .mapNotNull { it.name?.takeIf { name -> name.isNotBlank() } }
        .distinct()
        .take(3)
        .joinToString(", ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .navigationBarsPadding()
    ) {
        Spacer(Modifier.height(14.dp))

        if (request.showTitle.isNotBlank()) {
            Text(
                text = request.showTitle.uppercase(Locale.getDefault()),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(12.dp))
        }

        Text(
            text = episode.name?.takeIf { it.isNotBlank() }
                ?: "${episode.episode_number}. Bölüm",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black
        )

        if (!episode.overview.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = episode.overview,
                color = Color(0xFFC7C7C7),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 17.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        EpisodeSheetActionRow(
            icon = Icons.Filled.PlayArrow,
            label = "İzle: S${request.season} B${episode.episode_number}",
            onClick = onPlay
        )

        EpisodeSheetActionRow(
            icon = if (saved) Icons.Filled.Check else Icons.Filled.Add,
            label = if (saved) "Listemden Kaldır" else "Listem'e Ekle",
            onClick = { show?.let { Watchlist.toggle(it) } }
        )

        Spacer(Modifier.height(10.dp))

        HorizontalDivider(
            thickness = 1.dp,
            color = Color.White.copy(alpha = 0.55f)
        )

        Spacer(Modifier.height(14.dp))

        EpisodeInfoSection(title = "Bölüm Sınıflandırma Bilgileri") {
            EpisodeBadgeRow(request.age)
        }

        EpisodeInfoSection(title = "${request.season}. Sezon Sınıflandırma Bilgileri") {
            EpisodeBadgeRow(request.age)
        }

        EpisodeInfoSection(title = "Alt Yazı Dilleri") {
            EpisodeInfoText("Türkçe, İngilizce - CC, İngilizce")
        }

        EpisodeInfoSection(title = "Ses Dilleri") {
            EpisodeInfoText("Türkçe - Orijinal, İngilizce - Sesli Betimleme")
        }

        if (leadCast.isNotBlank()) {
            EpisodeInfoSection(title = "Başrol") {
                EpisodeInfoText(leadCast)
            }
        }

        if (directors.isNotBlank()) {
            EpisodeInfoSection(title = "Yönetmenler") {
                EpisodeInfoText(directors)
            }
        }

        if (writers.isNotBlank()) {
            EpisodeInfoSection(title = "Yazarlar") {
                EpisodeInfoText(writers)
            }
        }

        if (producers.isNotBlank()) {
            EpisodeInfoSection(title = "Yapımcılar") {
                EpisodeInfoText(producers)
            }
        }

        if (creators.isNotBlank()) {
            EpisodeInfoSection(title = "Geliştiren") {
                EpisodeInfoText(creators)
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}

private fun crewNames(show: TmdbMovie?, jobs: Set<String>, limit: Int): String =
    show?.aggregate_credits?.crew.orEmpty()
        .filter { member ->
            member.jobs.orEmpty().any { job ->
                job.job?.let { it in jobs } == true
            }
        }
        .mapNotNull { it.name?.takeIf { name -> name.isNotBlank() } }
        .distinct()
        .take(limit)
        .joinToString(", ")

@Composable
private fun EpisodeSheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EpisodeInfoSection(
    title: String,
    content: @Composable () -> Unit
) {
    Text(
        text = title,
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.Black
    )
    Spacer(Modifier.height(6.dp))
    content()
    Spacer(Modifier.height(14.dp))
}

@Composable
private fun EpisodeInfoText(text: String) {
    Text(
        text = text,
        color = Color(0xFFD8D8D8),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 17.sp
    )
}

@Composable
private fun EpisodeBadgeRow(age: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EpisodeBadge("${age}+")
        EpisodeBadge("CC")
        EpisodeBadge("HD")
        EpisodeBadge("Ses")
    }
}

@Composable
private fun EpisodeBadge(text: String) {
    Box(
        modifier = Modifier
            .border(1.2.dp, Color.White.copy(alpha = 0.9f), CircleShape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
