package com.cinemax.app

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController

/** Uygulama ayarları; cihazda kalıcı olarak saklanır. */
object AppPrefs {
    private const val PREFS = "cinemax_settings"
    private var prefs: SharedPreferences? = null

    var wifiOnly by mutableStateOf(false)
        private set
    var autoNext by mutableStateOf(false)
        private set
    var autoRecommend by mutableStateOf(true)
        private set
    var notifyNew by mutableStateOf(true)
        private set
    var notifyRecommend by mutableStateOf(true)
        private set
    var notifyList by mutableStateOf(false)
        private set
    var parentalCode by mutableStateOf("")
        private set
    var parentalRating by mutableStateOf("18")
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        wifiOnly = prefs?.getBoolean("wifi_only", false) ?: false
        autoNext = prefs?.getBoolean("auto_next", false) ?: false
        autoRecommend = prefs?.getBoolean("auto_recommend", true) ?: true
        notifyNew = prefs?.getBoolean("notify_new", true) ?: true
        notifyRecommend = prefs?.getBoolean("notify_recommend", true) ?: true
        notifyList = prefs?.getBoolean("notify_list", false) ?: false
        parentalCode = prefs?.getString("parental_code", "").orEmpty()
        parentalRating = prefs?.getString("parental_rating", "18") ?: "18"
    }

    fun updateWifiOnly(value: Boolean) {
        wifiOnly = value
        prefs?.edit()?.putBoolean("wifi_only", value)?.apply()
    }

    fun updateAutoNext(value: Boolean) {
        autoNext = value
        prefs?.edit()?.putBoolean("auto_next", value)?.apply()
    }

    fun updateAutoRecommend(value: Boolean) {
        autoRecommend = value
        prefs?.edit()?.putBoolean("auto_recommend", value)?.apply()
    }

    fun updateNotifyNew(value: Boolean) {
        notifyNew = value
        prefs?.edit()?.putBoolean("notify_new", value)?.apply()
    }

    fun updateNotifyRecommend(value: Boolean) {
        notifyRecommend = value
        prefs?.edit()?.putBoolean("notify_recommend", value)?.apply()
    }

    fun updateNotifyList(value: Boolean) {
        notifyList = value
        prefs?.edit()?.putBoolean("notify_list", value)?.apply()
    }

    fun updateParentalCode(value: String) {
        parentalCode = value
        prefs?.edit()?.putString("parental_code", value)?.apply()
    }

    fun updateParentalRating(value: String) {
        parentalRating = value
        prefs?.edit()?.putString("parental_rating", value)?.apply()
    }
}

@Composable
fun CineMaxSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Color(0xFF5B8DEF),
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color(0xFF3A3A3A),
            uncheckedBorderColor = Color(0xFF9A9A9A)
        )
    )
}

@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2B2B2B)),
        content = content
    )
}

@Composable
fun SettingsNavRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = Color(0xFFE2E2E2),
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    paddingVertical: Dp = 16.dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = paddingVertical),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 22.sp
            )
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = Color(0xFFC7C7C7),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        CineMaxSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun AppSettingsScreen(navController: NavController) {
    BackHandler { navController.popBackStack() }

    CineMaxScaffold(currentRoute = "home", navController = navController) { _ ->
        ProfilePageBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                SettingsPageHeader("Uygulama Ayarları", onBack = { navController.popBackStack() })
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(top = 18.dp, bottom = 90.dp)
                ) {
                    listOf(
                        "Oynatma" to "settings/playback",
                        "Bildirimler" to "settings/notifications",
                        "Ebeveyn Kodunu Yönet" to "settings/parental",
                        "Bilgi" to "settings/about"
                    ).forEach { (label, route) ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF2B2B2B))
                                .clickable { navController.navigate(route) }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = Color(0xFFE2E2E2),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun PlaybackSettingsScreen(navController: NavController) {
    BackHandler { navController.popBackStack() }

    CineMaxScaffold(currentRoute = "home", navController = navController) { _ ->
        ProfilePageBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                SettingsPageHeader("Oynatma", onBack = { navController.popBackStack() })
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(top = 16.dp, bottom = 90.dp)
                ) {
                    SettingsCard {
                        SettingsToggleRow(
                            title = "Yalnızca Wi-Fi Üzerinden İzle",
                            checked = AppPrefs.wifiOnly,
                            onCheckedChange = { AppPrefs.updateWifiOnly(it) },
                            paddingVertical = 18.dp
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    Text(
                        text = "Oynatıcıda",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(start = 2.dp, bottom = 12.dp)
                    )

                    SettingsCard {
                        SettingsToggleRow(
                            title = "Sonraki Bölümü Otomatik Oynat",
                            subtitle = "Bu cihaz için",
                            checked = AppPrefs.autoNext,
                            onCheckedChange = { AppPrefs.updateAutoNext(it) }
                        )
                        HorizontalDivider(
                            thickness = 0.8.dp,
                            color = Color(0xFF4A4A4A)
                        )
                        SettingsToggleRow(
                            title = "Önerilen Film ve Dizileri Otomatik Oynat",
                            subtitle = "Bu cihaz için",
                            checked = AppPrefs.autoRecommend,
                            onCheckedChange = { AppPrefs.updateAutoRecommend(it) }
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = "Otomatik oynatma ayarları bu cihazda geçerlidir.",
                        color = Color(0xFF9E9E9E),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationSettingsScreen(navController: NavController) {
    BackHandler { navController.popBackStack() }

    CineMaxScaffold(currentRoute = "home", navController = navController) { _ ->
        ProfilePageBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                SettingsPageHeader("Bildirimler", onBack = { navController.popBackStack() })
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(top = 16.dp, bottom = 90.dp)
                ) {
                    SettingsCard {
                        SettingsToggleRow(
                            title = "Yeni Film ve Diziler",
                            checked = AppPrefs.notifyNew,
                            onCheckedChange = { AppPrefs.updateNotifyNew(it) }
                        )
                        HorizontalDivider(
                            thickness = 0.8.dp,
                            color = Color(0xFF4A4A4A)
                        )
                        SettingsToggleRow(
                            title = "Kişiselleştirilmiş Öneriler",
                            checked = AppPrefs.notifyRecommend,
                            onCheckedChange = { AppPrefs.updateNotifyRecommend(it) }
                        )
                        HorizontalDivider(
                            thickness = 0.8.dp,
                            color = Color(0xFF4A4A4A)
                        )
                        SettingsToggleRow(
                            title = "Listem Güncellemeleri",
                            checked = AppPrefs.notifyList,
                            onCheckedChange = { AppPrefs.updateNotifyList(it) }
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "Bildirim tercihleriniz bu cihazda saklanır.",
                        color = Color(0xFF9E9E9E),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ParentalSettingsScreen(navController: NavController) {
    var codeDialog by remember { mutableStateOf(false) }
    var codeInput by remember { mutableStateOf("") }
    var ratingMenu by remember { mutableStateOf(false) }
    BackHandler { navController.popBackStack() }

    CineMaxScaffold(currentRoute = "home", navController = navController) { _ ->
        ProfilePageBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                SettingsPageHeader(
                    "Ebeveyn Kodunu Yönet",
                    onBack = { navController.popBackStack() }
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(top = 16.dp, bottom = 90.dp)
                ) {
                    Text(
                        text = "Ebeveyn kodu ile belirlediğiniz yaş sınırının üzerindeki içerikleri kilitleyebilirsiniz.",
                        color = Color(0xFFC7C7C7),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    SettingsCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    codeInput = AppPrefs.parentalCode
                                    codeDialog = true
                                }
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ebeveyn Kodu",
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = if (AppPrefs.parentalCode.isBlank()) {
                                        "Henüz belirlenmedi"
                                    } else {
                                        "•".repeat(AppPrefs.parentalCode.length)
                                    },
                                    color = Color(0xFFC7C7C7),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = if (AppPrefs.parentalCode.isBlank()) "Kod Belirle" else "Kodu Değiştir",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider(thickness = 0.8.dp, color = Color(0xFF4A4A4A))
                        Box {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { ratingMenu = true }
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "İçerik Yaş Sınırı",
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = AppPrefs.parentalRating,
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = ratingMenu,
                                onDismissRequest = { ratingMenu = false },
                                containerColor = Color(0xFF2A2A2A)
                            ) {
                                listOf("7+", "13+", "16+", "18+").forEach { rating ->
                                    DropdownMenuItem(
                                        text = { Text(rating, color = Color.White) },
                                        onClick = {
                                            AppPrefs.updateParentalRating(rating)
                                            ratingMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (codeDialog) {
        AlertDialog(
            onDismissRequest = { codeDialog = false },
            containerColor = Color(0xFF242424),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD0D0D0),
            title = { Text("Ebeveyn Kodu", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("4 haneli bir kod belirleyin.")
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.filter { ch -> ch.isDigit() }.take(4) },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(6.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color(0xFF8A8A8A),
                            focusedContainerColor = Color(0xFF121212),
                            unfocusedContainerColor = Color(0xFF121212),
                            cursorColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        AppPrefs.updateParentalCode(codeInput)
                        codeDialog = false
                    }
                ) {
                    Text("Kaydet", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { codeDialog = false }) {
                    Text("Vazgeç", color = Color(0xFFBDBDBD), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun AboutScreen(navController: NavController) {
    val appVersion = appVersionName()
    BackHandler { navController.popBackStack() }

    CineMaxScaffold(currentRoute = "home", navController = navController) { _ ->
        ProfilePageBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                SettingsPageHeader("Bilgi", onBack = { navController.popBackStack() })
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(top = 10.dp, bottom = 90.dp)
                ) {
                    Text(
                        text = "CineMax",
                        color = Color.White,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1).sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Uygulama Sürümü $appVersion",
                        color = Color(0xFFC7C7C7),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "CineMax, sevdiğiniz filmleri ve dizileri tek bir yerde sunan modern bir yayın platformudur. İçerik meta verileri TMDB tarafından sağlanır.",
                        color = Color(0xFFC7C7C7),
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    )
                    Spacer(Modifier.height(24.dp))
                    ProfileMenuCard {
                        SettingsMenuRow("Kullanım Koşulları") { }
                        ProfileMenuDivider()
                        SettingsMenuRow("Gizlilik Politikası") { }
                        ProfileMenuDivider()
                        SettingsMenuRow("Açık Kaynak Lisansları") { }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = "Bu uygulama bir demo çalışmasıdır. TMDB API'si ile birlikte çalışır; TMDB tarafından onaylanmamıştır.",
                        color = Color(0xFF8F8F8F),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}
