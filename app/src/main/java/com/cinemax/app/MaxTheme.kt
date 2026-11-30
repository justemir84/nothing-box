package com.cinemax.app

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Modern akış platformu renk paleti: tam siyah zemin, beyaz tipografi ve
 * yalnızca vurgu için kullanılan mor ton.
 */
object MaxColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF121212)
    val SurfaceVariant = Color(0xFF1F1F1F)
    val SurfaceElevated = Color(0xFF262626)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA6A6A6)
    val TextTertiary = Color(0xFF6F6F6F)

    val Divider = Color(0xFF2C2C2C)
    val Accent = Color(0xFF8A2BE2)
    val Badge = Color(0xFFFFFFFF)
}

val MaxCardShape = RoundedCornerShape(4.dp)

@Composable
fun CineMaxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = MaxColors.TextPrimary,
            onPrimary = MaxColors.Background,
            secondary = MaxColors.Accent,
            onSecondary = MaxColors.TextPrimary,
            background = MaxColors.Background,
            onBackground = MaxColors.TextPrimary,
            surface = MaxColors.Surface,
            onSurface = MaxColors.TextPrimary,
            surfaceVariant = MaxColors.SurfaceVariant,
            onSurfaceVariant = MaxColors.TextSecondary,
            outline = MaxColors.Divider
        ),
        content = content
    )
}
