package com.cinemax.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.text.Cue
import okhttp3.OkHttpClient
import okhttp3.Request
import java.nio.charset.Charset
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToLong

internal const val SUBTITLE_DELAY_LIMIT_MS = 30_000L
internal const val SUBTITLE_AUTO_SYNC_REACTION_COMPENSATION_MS = 300L

internal data class SubtitleStyleSettings(
    val sizePercent: Int = 100,
    val bold: Boolean = false,
    val outlineWidth: Int = 2,
    val shadowEnabled: Boolean = false,
    val shadowSize: Int = 2,
    val bottomPercent: Int = 12
)

internal val DEFAULT_SUBTITLE_STYLE = SubtitleStyleSettings()

internal data class SubtitleSyncCue(
    val startMs: Long,
    val text: String
)

internal data class ParsedSubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

internal data class SubtitleCaptureUi(
    val capturedPositionMs: Long,
    val cues: List<ParsedSubtitleCue> = emptyList(),
    val recentCues: List<SubtitleSyncCue> = emptyList(),
    val loading: Boolean = false,
    val message: String? = null
)

internal class SubtitleSettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("cinemax_subtitle_settings", Context.MODE_PRIVATE)

    fun loadStyle(): SubtitleStyleSettings {
        return SubtitleStyleSettings(
            sizePercent = prefs.getInt("style_size", 100).coerceIn(60, 200),
            bold = prefs.getBoolean("style_bold", false),
            outlineWidth = prefs.getInt("style_outline", 2).coerceIn(0, 5),
            shadowEnabled = prefs.getBoolean("style_shadow", false),
            shadowSize = prefs.getInt("style_shadow_size", 2).coerceIn(1, 8),
            bottomPercent = prefs.getInt("style_bottom", 12).coerceIn(0, 25)
        )
    }

    fun saveStyle(style: SubtitleStyleSettings) {
        prefs.edit()
            .putInt("style_size", style.sizePercent)
            .putBoolean("style_bold", style.bold)
            .putInt("style_outline", style.outlineWidth)
            .putBoolean("style_shadow", style.shadowEnabled)
            .putInt("style_shadow_size", style.shadowSize)
            .putInt("style_bottom", style.bottomPercent)
            .apply()
    }

    fun loadDelay(contentKey: String): Long {
        return prefs.getLong(delayKey(contentKey), 0L)
            .coerceIn(-SUBTITLE_DELAY_LIMIT_MS, SUBTITLE_DELAY_LIMIT_MS)
    }

    fun saveDelay(contentKey: String, delayMs: Long) {
        prefs.edit()
            .putLong(delayKey(contentKey), delayMs.coerceIn(-SUBTITLE_DELAY_LIMIT_MS, SUBTITLE_DELAY_LIMIT_MS))
            .apply()
    }

    private fun delayKey(contentKey: String) = "delay_$contentKey"
}

@Composable
internal fun SubtitleOverlay(
    cues: List<Cue>,
    style: SubtitleStyleSettings,
    controlsVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val texts = cues.mapNotNull { cue ->
        cue.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    }
    if (texts.isEmpty()) return

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 54.dp)
    ) {
        val lift = if (controlsVisible) maxHeight * 0.13f else 0.dp
        val bottom = maxHeight * (style.bottomPercent / 100f) + lift

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottom),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            texts.forEach { text ->
                SubtitleLine(text = text, style = style)
            }
        }
    }
}

@Composable
private fun SubtitleLine(
    text: String,
    style: SubtitleStyleSettings,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val fontSize = (21f * style.sizePercent / 100f).coerceIn(12f, 44f).sp
    val fontSizePx = with(density) { fontSize.toPx() }
    val outlinePx = style.outlineWidth * fontSizePx / 24f
    val shadowPx = style.shadowSize * fontSizePx / 24f

    val baseStyle = TextStyle(
        color = Color.White,
        fontSize = fontSize,
        lineHeight = fontSize * 1.18f,
        fontWeight = if (style.bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center,
        shadow = if (style.shadowEnabled) {
            Shadow(
                color = Color.Black.copy(alpha = 0.78f),
                offset = androidx.compose.ui.geometry.Offset(shadowPx, shadowPx),
                blurRadius = shadowPx * 2f
            )
        } else {
            null
        }
    )

    Box(modifier = modifier) {
        if (outlinePx > 0.2f) {
            Text(
                text = text,
                style = baseStyle.copy(
                    color = Color.Black,
                    shadow = null,
                    drawStyle = Stroke(width = outlinePx * 2f)
                ),
                textAlign = TextAlign.Center
            )
        }
        Text(
            text = text,
            style = baseStyle,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun SubtitleSettingsSheet(
    style: SubtitleStyleSettings,
    delayMs: Long,
    capture: SubtitleCaptureUi?,
    onStyleChange: (SubtitleStyleSettings) -> Unit,
    onDelayPreview: (Long) -> Unit,
    onDelayCommit: () -> Unit,
    onDelayReset: () -> Unit,
    onCapture: () -> Unit,
    onApplyCapture: (ParsedSubtitleCue) -> Unit,
    onCancelCapture: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 30.dp, end = 30.dp, top = 20.dp, bottom = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(44.dp)
                        .semantics { contentDescription = "Altyazı listesine dön" }
                ) {
                    ChevronBackGlyph()
                }

                Spacer(Modifier.width(14.dp))

                Text(
                    text = "Altyazı Ayarları",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(Modifier.weight(1f))

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(44.dp)
                        .semantics { contentDescription = "Kapat" }
                ) {
                    CloseGlyph(dimension = 24.dp)
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFF4A4A4A), thickness = 1.dp)
            Spacer(Modifier.height(18.dp))

            Row(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.weight(1.05f).fillMaxHeight()) {
                    Text(
                        text = "ÖNİZLEME",
                        color = Color(0xFF9A9A9A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(Modifier.height(9.dp))
                    SubtitlePreview(style = style)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Boyut, kalınlık, dış çizgi, gölge ve alt boşluk anında uygulanır.",
                        color = Color(0xFF8F8F8F),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }

                Spacer(Modifier.width(28.dp))

                Column(modifier = Modifier.weight(0.95f).fillMaxHeight()) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        item { SettingsSectionLabel("GÖRÜNÜM") }

                        item {
                            SettingsSliderRow(
                                title = "Boyut",
                                valueText = "${style.sizePercent}%",
                                value = style.sizePercent.toFloat(),
                                valueRange = 60f..200f,
                                onChange = {
                                    onStyleChange(
                                        style.copy(
                                            sizePercent = (it / 5f).roundToLong().toInt() * 5
                                        )
                                    )
                                }
                            )
                        }

                        item {
                            SettingsToggleRow(
                                title = "Kalın",
                                checked = style.bold,
                                onCheckedChange = { onStyleChange(style.copy(bold = it)) }
                            )
                        }

                        item {
                            SettingsSliderRow(
                                title = "Dış Çizgi",
                                valueText = if (style.outlineWidth == 0) "Kapalı" else style.outlineWidth.toString(),
                                value = style.outlineWidth.toFloat(),
                                valueRange = 0f..5f,
                                steps = 4,
                                onChange = {
                                    onStyleChange(style.copy(outlineWidth = it.roundToLong().toInt()))
                                }
                            )
                        }

                        item {
                            SettingsToggleRow(
                                title = "Metin Gölgesi",
                                checked = style.shadowEnabled,
                                onCheckedChange = { onStyleChange(style.copy(shadowEnabled = it)) }
                            )
                        }

                        if (style.shadowEnabled) {
                            item {
                                SettingsSliderRow(
                                    title = "Gölge Boyutu",
                                    valueText = style.shadowSize.toString(),
                                    value = style.shadowSize.toFloat(),
                                    valueRange = 1f..8f,
                                    steps = 6,
                                    onChange = {
                                        onStyleChange(style.copy(shadowSize = it.roundToLong().toInt()))
                                    }
                                )
                            }
                        }

                        item {
                            SettingsSliderRow(
                                title = "Alt Boşluk",
                                valueText = "%${style.bottomPercent}",
                                value = style.bottomPercent.toFloat(),
                                valueRange = 0f..25f,
                                steps = 24,
                                onChange = {
                                    onStyleChange(style.copy(bottomPercent = it.roundToLong().toInt()))
                                }
                            )
                        }

                        item {
                            Spacer(Modifier.height(7.dp))
                            SettingsSectionLabel("SENKRONİZASYON")
                        }

                        item {
                            SettingsSliderRow(
                                title = "Gecikme",
                                valueText = formatSubtitleDelay(delayMs),
                                value = (delayMs / 100f).toFloat(),
                                valueRange = (-SUBTITLE_DELAY_LIMIT_MS / 100f)..(SUBTITLE_DELAY_LIMIT_MS / 100f),
                                onChange = {
                                    onDelayPreview((it * 100f).roundToLong().coerceIn(
                                        -SUBTITLE_DELAY_LIMIT_MS,
                                        SUBTITLE_DELAY_LIMIT_MS
                                    ))
                                },
                                onFinished = onDelayCommit
                            )
                        }

                        item {
                            Text(
                                text = "Gecikme değeri bu içerik için kaydedilir. Altyazı video ile aynı anda başlamıyorsa aşağıdaki Yakala aracını kullanın.",
                                color = Color(0xFF8F8F8F),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onCapture,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE8E8E8),
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(3.dp),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Text("Yakala", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = onDelayReset,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF2A2A2A),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(3.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text("Gecikmeyi Sıfırla", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onStyleChange(DEFAULT_SUBTITLE_STYLE) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2A2A2A),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(3.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text("Görünümü Sıfırla", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(Modifier.weight(1f))

                        Text(
                            text = "Altyazı stili tüm içeriklerde geçerlidir",
                            color = Color(0xFF777777),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (capture != null) {
            SubtitleCaptureDialog(
                capture = capture,
                onApply = onApplyCapture,
                onCancel = onCancelCapture
            )
        }
    }
}

@Composable
private fun ColumnScope.SubtitlePreview(style: SubtitleStyleSettings) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .clip(RoundedCornerShape(3.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF26313A), Color(0xFF111416), Color(0xFF050505))
                )
            )
    ) {
        Text(
            text = "CineMax ORİJİNAL",
            color = Color.White.copy(alpha = 0.48f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 18.dp, top = 16.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = maxHeight * (style.bottomPercent / 100f) + maxHeight * 0.13f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SubtitleLine(
                text = "Bazı şeyler değişir.",
                style = style
            )
            SubtitleLine(
                text = "Bazıları asla.",
                style = style
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 10.dp)
        ) {
            Text(
                text = "Stranger Things",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFF5A5A5A))
            )
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Bunları da Beğenebilirsiniz",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 8.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "- 42:10",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 8.sp
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = Color(0xFF9A9A9A),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.3.sp,
        modifier = Modifier.padding(bottom = 3.dp)
    )
}

@Composable
private fun SettingsSliderRow(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onChange: (Float) -> Unit,
    onFinished: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = valueText,
                color = Color(0xFFC8C8C8),
                fontSize = 12.sp
            )
        }

        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onFinished,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color(0xFF4A4A4A),
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier.height(32.dp)
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Color.White,
                uncheckedThumbColor = Color(0xFF9A9A9A),
                uncheckedTrackColor = Color(0xFF303030),
                uncheckedBorderColor = Color(0xFF5A5A5A)
            )
        )
    }
}

@Composable
private fun SubtitleCaptureDialog(
    capture: SubtitleCaptureUi,
    onApply: (ParsedSubtitleCue) -> Unit,
    onCancel: () -> Unit
) {
    val cues = remember(capture.cues, capture.recentCues) {
        if (capture.cues.isNotEmpty()) {
            capture.cues
        } else {
            capture.recentCues.map { ParsedSubtitleCue(it.startMs, it.startMs + 3_000L, it.text) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCancel() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(700.dp)
                .heightIn(max = 500.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF171717))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { }
                .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(
                        text = "Altyazıyı Yakala",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Video ${formatSyncTimestamp(capture.capturedPositionMs)} anında duraklatıldı.",
                        color = Color(0xFF9A9A9A),
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onCancel, modifier = Modifier.size(40.dp)) {
                    CloseGlyph(dimension = 20.dp)
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFF333333), thickness = 1.dp)
            Spacer(Modifier.height(10.dp))

            Text(
                text = "Duyduğunuz repliğe karşılık gelen altyazı satırını seçin. Gecikme, seçilen satırın başlangıcı bu ana denk gelecek şekilde ayarlanır.",
                color = Color(0xFFBDBDBD),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Spacer(Modifier.height(10.dp))

            when {
                capture.loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
                    }
                }

                cues.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = capture.message
                                ?: "Bu an için altyazı satırı bulunamadı. Videoyu birkaç saniye oynatıp tekrar deneyin veya gecikmeyi elle ayarlayın.",
                            color = Color(0xFF9A9A9A),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 22.dp)
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 235.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(cues, key = { "${it.startMs}_${it.text.hashCode()}" }) { cue ->
                            CaptureCueRow(
                                cue = cue,
                                capturedPositionMs = capture.capturedPositionMs,
                                onClick = { onApply(cue) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (capture.cues.isNotEmpty()) "Altyazı dosyasındaki satırlar" else "Son görülen altyazı satırları",
                    color = Color(0xFF777777),
                    fontSize = 11.sp
                )
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onCancel,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2A2A2A),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(3.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("Vazgeç", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CaptureCueRow(
    cue: ParsedSubtitleCue,
    capturedPositionMs: Long,
    onClick: () -> Unit
) {
    val isNearest = abs(cue.startMs - capturedPositionMs) < 900L
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(if (isNearest) Color(0xFF2E2E2E) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = formatSyncTimestamp(cue.startMs),
            color = if (isNearest) Color.White else Color(0xFF8F8F8F),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(58.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = cue.text,
            color = Color.White,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatSubtitleDelay(delayMs: Long): String {
    val seconds = delayMs / 1000.0
    return if (abs(delayMs) < 50L) {
        "0,0 sn"
    } else {
        String.format(Locale.getDefault(), "%+.1f sn", seconds)
    }
}

private fun formatSyncTimestamp(positionMs: Long): String {
    val totalSeconds = (positionMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    val tenths = (positionMs.coerceAtLeast(0L) % 1000L) / 100L
    return if (hours > 0L) {
        String.format(Locale.getDefault(), "%d:%02d:%02d.%d", hours, minutes, seconds, tenths)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d.%d", minutes, seconds, tenths)
    }
}

private fun Modifier.semanticsDescription(description: String): Modifier {
    return this.then(
        Modifier.semantics {
            contentDescription = description
        }
    )
}

private val subtitleHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .build()

private val subtitleCueCache = ConcurrentHashMap<String, List<ParsedSubtitleCue>>()

internal fun loadSubtitleCues(url: String): List<ParsedSubtitleCue> {
    subtitleCueCache[url]?.let { return it }

    val request = Request.Builder()
        .url(url)
        .header(
            "User-Agent",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/152.0.7977.167 Safari/537.36"
        )
        .header("Referer", "https://vidly.pro/")
        .header("Origin", "https://vidly.pro")
        .build()

    subtitleHttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
            error("Altyazı indirilemedi: ${response.code}")
        }
        val bytes = response.body?.bytes() ?: return emptyList()
        val text = decodeSubtitleBytes(bytes)
        val cues = parseSubtitleCues(text)
        subtitleCueCache[url] = cues
        return cues
    }
}

private fun decodeSubtitleBytes(bytes: ByteArray): String {
    val utf8 = String(bytes, Charsets.UTF_8)
    if (!utf8.contains('\uFFFD')) return utf8
    return runCatching {
        String(bytes, Charset.forName("windows-1254"))
    }.getOrDefault(utf8)
}

internal fun parseSubtitleCues(content: String): List<ParsedSubtitleCue> {
    val normalized = content.replace("\r\n", "\n").replace('\r', '\n')
    val timing = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})"""
    )
    val cues = mutableListOf<ParsedSubtitleCue>()

    normalized.split(Regex("\n\\s*\n")).forEach { block ->
        val lines = block.lines()
        val timingIndex = lines.indexOfFirst { timing.containsMatchIn(it.trim()) }
        if (timingIndex < 0) return@forEach
        val match = timing.find(lines[timingIndex]) ?: return@forEach
        val startMs = parseCueTimestamp(match, 1)
        val endMs = parseCueTimestamp(match, 5)
        val text = lines
            .drop(timingIndex + 1)
            .joinToString("\n")
            .replace(Regex("""\{[^}]*\}"""), "")
            .replace(Regex("<[^>]+>"), "")
            .trim()

        if (text.isNotEmpty() && endMs >= startMs) {
            cues.add(ParsedSubtitleCue(startMs, endMs, text))
        }
    }

    return cues
}

/**
 * Harici SRT satirlarindan verilen oynatma anina denk gelenleri dondurur.
 * Gecikme, oynatma anindan cikarilarak uygulanir; boylece pozitif ve negatif
 * degerler ayni sekilde calisir.
 */
internal fun parsedSubtitleCuesAt(
    cues: List<ParsedSubtitleCue>,
    positionMs: Long
): List<Cue> {
    if (cues.isEmpty()) return emptyList()

    var low = 0
    var high = cues.size - 1
    var lastStarted = -1
    while (low <= high) {
        val mid = (low + high) ushr 1
        if (cues[mid].startMs <= positionMs) {
            lastStarted = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    if (lastStarted < 0) return emptyList()

    val active = mutableListOf<Cue>()
    var index = lastStarted
    while (index >= 0 && cues[index].startMs >= positionMs - 300_000L) {
        val cue = cues[index]
        if (positionMs < cue.endMs) {
            active.add(Cue.Builder().setText(cue.text).build())
        }
        index--
    }
    return active.asReversed()
}

private fun parseCueTimestamp(match: MatchResult, offset: Int): Long {
    val hours = match.groupValues[offset].toLongOrNull() ?: 0L
    val minutes = match.groupValues[offset + 1].toLongOrNull() ?: 0L
    val seconds = match.groupValues[offset + 2].toLongOrNull() ?: 0L
    val millisPart = match.groupValues[offset + 3]
    val millis = when (millisPart.length) {
        1 -> millisPart.toLongOrNull()?.times(100L) ?: 0L
        2 -> millisPart.toLongOrNull()?.times(10L) ?: 0L
        else -> millisPart.take(3).toLongOrNull() ?: 0L
    }
    return ((hours * 60L + minutes) * 60L + seconds) * 1000L + millis
}
