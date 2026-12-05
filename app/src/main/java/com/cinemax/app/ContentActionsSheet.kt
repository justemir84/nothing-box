package com.cinemax.app

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import java.util.Locale

/** Hangi içeriğin taşma menüsünün açık olduğunu tutar. */
object ContentActions {
    var movie by mutableStateOf<TmdbMovie?>(null)
        private set

    fun show(movie: TmdbMovie) {
        this.movie = movie
    }

    fun dismiss() {
        movie = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentActionsSheetHost(navController: NavController) {
    val movie = ContentActions.movie ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { ContentActions.dismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        containerColor = Color(0xFF191919),
        contentColor = Color.White,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        dragHandle = { SheetDragHandle() }
    ) {
        ContentActionsSheetContent(
            movie = movie,
            navController = navController,
            onDismiss = { ContentActions.dismiss() }
        )
    }
}

@Composable
private fun SheetDragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFFC9C9C9))
        )
    }
}

@Composable
private fun ContentActionsSheetContent(
    movie: TmdbMovie,
    navController: NavController,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val saved = Watchlist.contains(movie)
    var rating by remember(movie.mediaType, movie.id) { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .navigationBarsPadding()
    ) {
        Spacer(Modifier.height(22.dp))

        Text(
            text = movie.displayTitle.uppercase(Locale.getDefault()),
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 24.sp
        )

        if (!movie.overview.isNullOrBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = movie.overview,
                color = Color(0xFFD0D0D0),
                fontSize = 15.sp,
                lineHeight = 22.sp
            )
        }

        Spacer(Modifier.height(20.dp))

        SheetActionRow(
            label = if (saved) "Listemden Kaldır" else "Listeme Ekle",
            icon = {
                Icon(
                    imageVector = if (saved) Icons.Filled.Check else Icons.Filled.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            },
            onClick = { Watchlist.toggle(movie) }
        )

        SheetActionRow(
            label = "Paylaşın",
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            },
            onClick = {
                val path = if (movie.mediaType == "tv") "tv" else "movie"
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "${movie.displayTitle}\nhttps://www.themoviedb.org/$path/${movie.id}"
                    )
                }
                context.startActivity(Intent.createChooser(sendIntent, "Paylaş"))
            }
        )

        SheetActionRow(
            label = "Daha Fazla Bilgi",
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            },
            onClick = {
                onDismiss()
                navController.navigate("detail/${movie.mediaType}/${movie.id}")
            }
        )

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(
            thickness = 1.dp,
            color = Color.White.copy(alpha = 0.22f)
        )
        Spacer(Modifier.height(18.dp))

        Text(
            text = if (movie.mediaType == "tv") {
                "Bu diziyi değerlendirin"
            } else {
                "Bu filmi değerlendirin"
            },
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top
        ) {
            RatingAction(
                label = "Bayıldım",
                selected = rating == 0,
                outline = Icons.Outlined.FavoriteBorder,
                filled = Icons.Filled.Favorite,
                modifier = Modifier.weight(1f),
                onClick = { rating = if (rating == 0) null else 0 }
            )
            RatingAction(
                label = "Beğendim",
                selected = rating == 1,
                outline = Icons.Outlined.ThumbUp,
                filled = Icons.Filled.ThumbUp,
                modifier = Modifier.weight(1f),
                onClick = { rating = if (rating == 1) null else 1 }
            )
            RatingAction(
                label = "Bana Uygun Değil",
                selected = rating == 2,
                outline = Icons.Outlined.ThumbDown,
                filled = Icons.Filled.ThumbDown,
                modifier = Modifier.weight(1f),
                onClick = { rating = if (rating == 2) null else 2 }
            )
        }

        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun SheetActionRow(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun RatingAction(
    label: String,
    selected: Boolean,
    outline: ImageVector,
    filled: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (selected) filled else outline,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFFEDEDED),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            textAlign = TextAlign.Center
        )
    }
}

