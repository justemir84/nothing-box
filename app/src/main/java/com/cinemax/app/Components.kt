package com.cinemax.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Kalıcı izleme listesi (SharedPreferences ile). */
object Watchlist {
    private const val PREFS = "cinemax_watchlist"
    private const val KEY = "items"
    private var prefs: android.content.SharedPreferences? = null
    private val gson = com.google.gson.Gson()

    val items = mutableStateListOf<TmdbMovie>()

    fun init(context: android.content.Context) {
        prefs = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        load()
    }

    private fun load() {
        val json = prefs?.getString(KEY, null) ?: return
        try {
            val type = object : com.google.gson.reflect.TypeToken<List<TmdbMovie>>() {}.type
            val list: List<TmdbMovie> = gson.fromJson(json, type) ?: emptyList()
            items.clear()
            items.addAll(list)
        } catch (_: Exception) {
        }
    }

    private fun save() {
        try {
            prefs?.edit()?.putString(KEY, gson.toJson(items.toList()))?.apply()
        } catch (_: Exception) {
        }
    }

    fun toggle(movie: TmdbMovie) {
        val index = items.indexOfFirst { it.id == movie.id && it.mediaType == movie.mediaType }
        if (index >= 0) items.removeAt(index) else items.add(0, movie)
        save()
    }

    fun contains(movie: TmdbMovie): Boolean =
        items.any { it.id == movie.id && it.mediaType == movie.mediaType }
}

/** CineMax kelime markası. */
@Composable
fun CineMaxLogo(
    modifier: Modifier = Modifier,
    color: Color = MaxColors.TextPrimary,
    compact: Boolean = false
) {
    Text(
        text = "CineMax",
        color = color,
        fontSize = if (compact) 18.sp else 22.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.6).sp,
        modifier = modifier
    )
}

@Composable
fun UserAvatar(modifier: Modifier = Modifier, size: Dp = 30.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaxColors.SurfaceElevated)
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Person,
            contentDescription = "Profil",
            tint = Color.White,
            modifier = Modifier.size(size * 0.62f)
        )
    }
}

@Composable
fun MaxTopBar(
    onMenu: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMenu) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "Menü",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(2.dp))
            CineMaxLogo()
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onNotifications) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Bildirimler",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            ProfileAvatar(
                profile = Profiles.selected,
                size = 32.dp,
                onClick = onProfile
            )
        }
    }
}

@Composable
fun CineMaxScaffold(
    currentRoute: String,
    navController: NavController,
    bottomBarOffsetFraction: Float = 0f,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        containerColor = MaxColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            MaxBottomBar(
                currentRoute = currentRoute,
                navController = navController,
                offsetFraction = bottomBarOffsetFraction
            )
        },
        content = content
    )
}

@Composable
fun MaxBottomBar(
    currentRoute: String,
    navController: NavController,
    offsetFraction: Float = 0f
) {
    val barHeightPx = remember { mutableIntStateOf(0) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { barHeightPx.intValue = it.height }
            .offset {
                IntOffset(
                    x = 0,
                    y = (offsetFraction.coerceIn(0f, 1f) * barHeightPx.intValue).roundToInt()
                )
            }
            .background(Color.Black.copy(alpha = 0.80f))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = Color.White.copy(alpha = 0.14f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                modifier = Modifier.weight(1f),
                label = "Ana Sayfa",
                onClick = { navController.navigateTab("home") }
            ) {
                HomeGlyph(selected = currentRoute == "home")
            }

            BottomNavItem(
                modifier = Modifier.weight(1f),
                label = "Listem",
                onClick = { navController.navigateTab("saved") }
            ) {
                BookmarkGlyph(selected = currentRoute == "saved")
            }

            BottomNavItem(
                modifier = Modifier.weight(1f),
                label = "Ara",
                onClick = { navController.navigateTab("search") }
            ) {
                SearchGlyph(selected = currentRoute == "search")
            }
        }
    }
}

private val NavIconActive = Color.White
private val NavIconInactive = Color.White.copy(alpha = 0.73f)

@Composable
private fun BottomNavItem(
    modifier: Modifier,
    label: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}

/** HBO tarzı ev ikonu: seçiliyken dolu, değilken ince çizgi. */
@Composable
private fun HomeGlyph(selected: Boolean) {
    val color = if (selected) NavIconActive else NavIconInactive
    Canvas(modifier = Modifier.size(18.dp)) {
        val s = size.minDimension
        val path = homePath(s)
        if (selected) {
            drawPath(path, color)
        } else {
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    join = StrokeJoin.Round,
                    cap = StrokeCap.Round
                )
            )
        }
    }
}

/** HBO tarzı yer imi: seçiliyken dolu, değilken ince çizgi. */
@Composable
private fun BookmarkGlyph(selected: Boolean) {
    val color = if (selected) NavIconActive else NavIconInactive
    Canvas(modifier = Modifier.size(18.dp)) {
        val s = size.minDimension
        val path = bookmarkPath(s)
        if (selected) {
            drawPath(path, color)
        } else {
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    join = StrokeJoin.Round,
                    cap = StrokeCap.Round
                )
            )
        }
    }
}

/** Referanstaki ince büyüteç. */
@Composable
private fun SearchGlyph(selected: Boolean) {
    val color = if (selected) NavIconActive else NavIconInactive
    Canvas(modifier = Modifier.size(18.dp)) {
        val s = size.minDimension
        val stroke = 1.2.dp.toPx()
        val radius = s * 0.4175f
        val center = Offset(s * 0.4575f, s * 0.4575f)
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        val offset = radius * 0.7071f
        drawLine(
            color = color,
            start = Offset(center.x + offset, center.y + offset),
            end = Offset(s * 0.96f, s * 0.96f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

/** Ev silueti; alt ortada yuvarlak kemerli kapı boşluğu. */
private fun homePath(s: Float): Path {
    val left = s * 0.061f
    val right = s * 0.939f
    val top = s * 0.0755f
    val bottom = s * 0.9245f
    val eave = s * 0.464f
    val doorHalf = s * 0.115f
    val doorLegTop = s * 0.766f
    val cx = s * 0.5f

    val points = mutableListOf<Offset>()
    points += Offset(cx, top)
    points += Offset(right, eave)
    points += Offset(right, bottom)
    points += Offset(cx + doorHalf, bottom)

    val steps = 12
    for (i in 0..steps) {
        val angle = Math.toRadians(-180.0 * i / steps)
        points += Offset(
            cx + doorHalf * cos(angle).toFloat(),
            doorLegTop + doorHalf * sin(angle).toFloat()
        )
    }

    points += Offset(cx - doorHalf, bottom)
    points += Offset(left, bottom)
    points += Offset(left, eave)
    return roundedPath(points, s * 0.028f)
}

private fun bookmarkPath(s: Float): Path {
    val left = s * 0.169f
    val right = s * 0.831f
    val top = s * 0.069f
    val bottom = s * 0.931f
    val apex = s * 0.73f
    val radius = s * 0.085f

    return Path().apply {
        moveTo(left + radius, top)
        lineTo(right - radius, top)
        quadraticBezierTo(right, top, right, top + radius)
        lineTo(right, bottom)
        lineTo(s * 0.5f, apex)
        lineTo(left, bottom)
        lineTo(left, top + radius)
        quadraticBezierTo(left, top, left + radius, top)
        close()
    }
}

/** Köşeleri yumuşatılmış kapalı poligon. */
private fun roundedPath(points: List<Offset>, radius: Float): Path {
    val path = Path()
    val n = points.size
    if (n < 3) return path

    fun unit(from: Offset, to: Offset): Offset {
        val delta = to - from
        val length = delta.getDistance().coerceAtLeast(0.0001f)
        return delta / length
    }

    val entries = ArrayList<Offset>(n)
    val exits = ArrayList<Offset>(n)
    for (i in 0 until n) {
        val prev = points[(i - 1 + n) % n]
        val current = points[i]
        val next = points[(i + 1) % n]
        val r = min(
            radius,
            min((current - prev).getDistance(), (next - current).getDistance()) / 2f
        )
        entries += current - unit(prev, current) * r
        exits += current + unit(current, next) * r
    }

    path.moveTo(entries[0].x, entries[0].y)
    for (i in 0 until n) {
        path.quadraticBezierTo(points[i].x, points[i].y, exits[i].x, exits[i].y)
        val nextEntry = entries[(i + 1) % n]
        path.lineTo(nextEntry.x, nextEntry.y)
    }
    path.close()
    return path
}

private fun NavController.navigateTab(route: String) {
    val current = currentDestination?.route.orEmpty()
    if (current == route || current.startsWith("$route?")) return

    if (route == "home") {
        // Ana sayfa her zaman kök hedef: arama/detay gibi üstteki ekranları temizle.
        if (popBackStack("home", inclusive = false)) return
        navigate("home") {
            popUpTo(graph.id) { inclusive = true }
            launchSingleTop = true
        }
        return
    }

    navigate(route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        color = MaxColors.TextPrimary,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.1.sp,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 12.dp)
    )
}

/** 16:9 yatay kart (önerilenler / devam et satırları). */
@Composable
fun LandscapeCard(
    movie: TmdbMovie,
    navController: NavController,
    width: Dp = 250.dp,
    progress: Float? = null,
    showMenu: Boolean = true
) {
    Box(
        modifier = Modifier
            .width(width)
            .aspectRatio(16f / 9f)
            .clip(MaxCardShape)
            .background(MaxColors.SurfaceVariant)
            .clickable { navController.navigate("detail/${movie.mediaType}/${movie.id}") }
    ) {
        AsyncImage(
            model = movie.backdrop_path?.let { TmdbConfig.IMAGE_BASE + "w780" + it },
            contentDescription = movie.displayTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.35f)
            )
        }

        if (showMenu) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(32.dp)
                    .clickable { ContentActions.show(movie) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Daha fazla",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/** 2:3 dikey afiş kartı. */
@Composable
fun PosterCard(
    movie: TmdbMovie,
    navController: NavController,
    modifier: Modifier = Modifier,
    showMenu: Boolean = true
) {
    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .clip(MaxCardShape)
            .background(MaxColors.SurfaceVariant)
            .clickable { navController.navigate("detail/${movie.mediaType}/${movie.id}") }
    ) {
        AsyncImage(
            model = movie.poster_path?.let { TmdbConfig.IMAGE_BASE + "w342" + it },
            contentDescription = movie.displayTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (showMenu) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(32.dp)
                    .clickable { ContentActions.show(movie) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Daha fazla",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun MetaBadge(text: String) {
    Box(
        modifier = Modifier
            .border(1.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(3.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** İçerik yüklenene kadar gösterilen sade yer tutucu satır. */
@Composable
fun RowPlaceholder(height: Dp, cardWidth: Dp, landscape: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .width(cardWidth)
                    .height(height)
                    .clip(MaxCardShape)
                    .background(MaxColors.Surface)
            )
        }
    }
}

/** Çekmece başlığı. */
@Composable
fun DrawerSectionDivider() {
    HorizontalDivider(
        modifier = Modifier
            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 18.dp)
            .fillMaxWidth(0.52f),
        color = Color.White.copy(alpha = 0.22f)
    )
}

@Composable
fun DrawerTitle(text: String, onClick: () -> Unit = {}) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 15.dp)
    )
}

@Composable
fun DrawerCategory(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 15.dp)
    )
}
