package com.cinemax.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SeasonSheetBackground = Color(0xFF191919)
private val SeasonRowSelected = Color(0xFF434343)
private val SeasonHandleColor = Color(0xFFBABABA)
private const val SeasonScrimAlpha = 0.62f

private val SeasonSheetShape = RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp)
private val SeasonRowShape = RoundedCornerShape(5.dp)

/** Sezon seçici sheet'inin hangi dizi ve seçim için açık olduğunu tutar. */
data class SeasonPickerRequest(
    val title: String,
    val seasons: List<Int>,
    val selected: Int,
    val onSelect: (Int) -> Unit
)

object SeasonPicker {
    var request by mutableStateOf<SeasonPickerRequest?>(null)
        private set

    fun show(
        title: String,
        seasons: List<Int>,
        selected: Int,
        onSelect: (Int) -> Unit
    ) {
        request = SeasonPickerRequest(
            title = title,
            seasons = seasons,
            selected = selected,
            onSelect = onSelect
        )
    }

    fun dismiss() {
        request = null
    }
}

@Composable
fun SeasonPickerHost() {
    val request = SeasonPicker.request
    var lastRequest by remember { mutableStateOf<SeasonPickerRequest?>(null) }
    val visible = request != null

    LaunchedEffect(request) {
        if (request != null) lastRequest = request
    }

    LaunchedEffect(visible) {
        if (!visible) {
            delay(260)
            if (SeasonPicker.request == null) lastRequest = null
        }
    }

    val sheet = request ?: lastRequest ?: return

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenHeight = maxHeight

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = fadeOut(animationSpec = tween(durationMillis = 180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = SeasonScrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { SeasonPicker.dismiss() }
            )
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(animationSpec = tween(durationMillis = 280)) { it },
            exit = slideOutVertically(animationSpec = tween(durationMillis = 220)) { it }
        ) {
            SeasonSheet(
                request = sheet,
                screenHeight = screenHeight,
                onDismiss = { SeasonPicker.dismiss() }
            )
        }

        BackHandler(enabled = visible) { SeasonPicker.dismiss() }
    }
}

@Composable
private fun SeasonSheet(
    request: SeasonPickerRequest,
    screenHeight: Dp,
    onDismiss: () -> Unit
) {
    val density = LocalDensity.current
    val navigationBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()

    val rowHeight = 54.dp
    val rowSpacing = 4.5.dp
    val headerHeight = 83.dp
    val bottomPadding = 6.dp + navigationBottom

    // İlk açılışta en fazla 6 satır görünür; yukarı sürükleyince sheet
    // ekranın en fazla %66'sına kadar açılır, sonrasında liste içinde kayar.
    val visibleRows = request.seasons.size.coerceAtMost(6)
    val gutterRows = (visibleRows - 1).coerceAtLeast(0)
    val allGutters = (request.seasons.size - 1).coerceAtLeast(0)

    val collapsedContentHeight =
        headerHeight +
            rowHeight * visibleRows.toFloat() +
            rowSpacing * gutterRows.toFloat() +
            bottomPadding
    val fullContentHeight =
        headerHeight +
            rowHeight * request.seasons.size.toFloat() +
            rowSpacing * allGutters.toFloat() +
            bottomPadding
    val maxSheetHeight = screenHeight * 0.66f
    val collapsedHeight = minOf(collapsedContentHeight, maxSheetHeight)
    val expandedHeight = minOf(fullContentHeight, maxSheetHeight)
        .coerceAtLeast(collapsedHeight)

    val collapsedPx = with(density) { collapsedHeight.toPx() }
    val expandedPx = with(density) { expandedHeight.toPx() }

    var sheetHeightPx by remember(request) { mutableFloatStateOf(collapsedPx) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(collapsedPx, expandedPx) {
        sheetHeightPx = sheetHeightPx.coerceIn(collapsedPx, expandedPx)
    }

    fun animateHeightTo(target: Float) {
        settleJob?.cancel()
        settleJob = scope.launch {
            animate(
                initialValue = sheetHeightPx,
                targetValue = target,
                animationSpec = tween(durationMillis = 240)
            ) { value, _ ->
                sheetHeightPx = value
            }
        }
    }

    fun settleTarget(velocity: Float): Float {
        if (expandedPx <= collapsedPx) return collapsedPx
        return when {
            velocity < -900f -> expandedPx
            velocity > 900f -> collapsedPx
            sheetHeightPx >= (collapsedPx + expandedPx) / 2f -> expandedPx
            else -> collapsedPx
        }
    }

    val nestedScrollConnection = remember(collapsedPx, expandedPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && sheetHeightPx < expandedPx) {
                    settleJob?.cancel()
                    val before = sheetHeightPx
                    sheetHeightPx = (before - available.y).coerceAtMost(expandedPx)
                    return Offset(0f, -(sheetHeightPx - before))
                }

                if (available.y > 0f && sheetHeightPx > collapsedPx) {
                    val atTop = listState.firstVisibleItemIndex == 0 &&
                        listState.firstVisibleItemScrollOffset == 0
                    if (atTop) {
                        settleJob?.cancel()
                        val before = sheetHeightPx
                        sheetHeightPx = (before - available.y).coerceAtLeast(collapsedPx)
                        return Offset(0f, before - sheetHeightPx)
                    }
                }

                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (
                    expandedPx > collapsedPx &&
                    sheetHeightPx > collapsedPx + 1f &&
                    sheetHeightPx < expandedPx - 1f
                ) {
                    animateHeightTo(settleTarget(available.y))
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }
        }
    }

    val dragState = rememberDraggableState { delta ->
        settleJob?.cancel()
        sheetHeightPx = (sheetHeightPx - delta).coerceIn(collapsedPx, expandedPx)
    }

    val sheetHeight = with(density) { sheetHeightPx.toDp() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(sheetHeight)
            .clip(SeasonSheetShape)
            .background(SeasonSheetBackground)
    ) {
        SeasonSheetHeader(
            title = request.title,
            modifier = Modifier.draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                onDragStopped = { velocity ->
                    animateHeightTo(settleTarget(velocity))
                }
            )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .nestedScroll(nestedScrollConnection)
                .padding(bottom = bottomPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 9.dp,
                    end = 9.dp
                ),
                verticalArrangement = Arrangement.spacedBy(rowSpacing)
            ) {
                items(request.seasons, key = { it }) { season ->
                    SeasonRow(
                        season = season,
                        selected = season == request.selected,
                        onClick = {
                            request.onSelect(season)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SeasonSheetHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Spacer(Modifier.height(25.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(49.dp)
                    .height(4.5.dp)
                    .clip(RoundedCornerShape(2.25.dp))
                    .background(SeasonHandleColor)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = title,
            color = Color.White,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(Modifier.height(5.5.dp))
    }
}

@Composable
private fun SeasonRow(
    season: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(SeasonRowShape)
            .background(if (selected) SeasonRowSelected else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = 15.dp, end = 13.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$season. Sezon",
            color = Color.White,
            fontSize = 18.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )

        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Seçili sezon",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
