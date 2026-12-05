package com.cinemax.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController

/** Profil ekranlarının ortak koyu arka planı. */
@Composable
fun ProfilePageBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0f to Color(0xFF202020),
                        0.42f to Color(0xFF101010),
                        1f to Color(0xFF050505)
                    ),
                    start = Offset.Zero,
                    end = Offset(900f, 1900f)
                )
            )
    ) {
        content()
    }
}

@Composable
private fun ProfileBackHeader(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(58.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 4.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Geri",
                tint = Color.White,
                modifier = Modifier.size(27.dp)
            )
        }
    }
}

@Composable
fun SettingsPageHeader(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(64.dp)
            .padding(horizontal = 6.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Geri",
                tint = Color.White,
                modifier = Modifier.size(27.dp)
            )
        }
        Text(
            text = title,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = 44.dp, end = 44.dp)
        )
        if (trailing != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
            ) {
                trailing()
            }
        }
    }
}

/** Profil menüsündeki gri kart satırı. */
@Composable
fun SettingsMenuRow(
    label: String,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (showChevron) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = Color(0xFFE2E2E2),
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
fun ProfileMenuCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF2B2B2B)),
        content = content
    )
}

@Composable
fun ProfileMenuDivider() {
    HorizontalDivider(
        thickness = 0.8.dp,
        color = Color(0xFF4A4A4A)
    )
}

@Composable
fun ProfileHubScreen(navController: NavController) {
    var showExitDialog by remember { mutableStateOf(false) }
    val appVersion = appVersionName()
    BackHandler { navController.popBackStack() }

    CineMaxScaffold(currentRoute = "home", navController = navController) { _ ->
        ProfilePageBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 100.dp)
            ) {
                ProfileBackHeader(onBack = { navController.popBackStack() })

                Spacer(Modifier.height(38.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Profiles.items.chunked(3).forEachIndexed { rowIndex, rowProfiles ->
                        if (rowIndex > 0) {
                            Spacer(Modifier.height(18.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Top
                        ) {
                            rowProfiles.forEach { profile ->
                                Column(
                                    modifier = Modifier.width(104.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    ProfileAvatar(
                                        profile = profile,
                                        size = 88.dp,
                                        selectedRing = profile.id == Profiles.selectedId,
                                        onClick = {
                                            Profiles.select(profile.id)
                                            navController.popBackStack()
                                        }
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = Profiles.label(profile),
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(34.dp))

                Button(
                    onClick = { navController.navigate("profiles/manage") },
                    modifier = Modifier
                        .width(214.dp)
                        .height(54.dp)
                        .align(Alignment.CenterHorizontally),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2C2C2C),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Profilleri Yönet",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(38.dp))

                ProfileMenuCard {
                    SettingsMenuRow("Uygulama Ayarları") { navController.navigate("settings") }
                    ProfileMenuDivider()
                    SettingsMenuRow("Hesap") { navController.navigate("account") }
                    ProfileMenuDivider()
                    SettingsMenuRow("Abonelik") { navController.navigate("subscription") }
                    ProfileMenuDivider()
                    SettingsMenuRow("Gizlilik") { navController.navigate("privacy") }
                    ProfileMenuDivider()
                    SettingsMenuRow("Çıkış Yap") { showExitDialog = true }
                }

                Spacer(Modifier.height(26.dp))

                Text(
                    text = "Uygulama Sürümü $appVersion",
                    color = Color(0xFFC7C7C7),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = Color(0xFF242424),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD0D0D0),
            title = { Text("Çıkış Yap", fontWeight = FontWeight.Bold) },
            text = { Text("CineMax oturumunuzu kapatmak istiyor musunuz?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        navController.popBackStack("home", inclusive = false)
                    }
                ) {
                    Text("Çıkış Yap", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Vazgeç", color = Color(0xFFBDBDBD), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun UpdatesScreen(navController: NavController) {
    BackHandler { navController.popBackStack() }

    CineMaxScaffold(currentRoute = "home", navController = navController) { _ ->
        ProfilePageBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                SettingsPageHeader(
                    title = "Güncellemeler",
                    onBack = { navController.popBackStack() }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Yeni güncellemeniz yok",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
fun ManageProfilesScreen(navController: NavController) {
    BackHandler { navController.popBackStack() }

    ProfilePageBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                Text(
                    text = "Profilleri Yönet",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 10.dp)
            ) {
                val cells = Profiles.items.map { profile -> profile to false } +
                    (null to true)
                cells.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 26.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top
                    ) {
                        rowItems.forEach { (profile, isAdd) ->
                            Column(
                                modifier = Modifier.width(154.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (isAdd) {
                                    Box(
                                        modifier = Modifier
                                            .size(118.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF2C2C2C))
                                            .clickable {
                                                val created = Profiles.add()
                                                navController.navigate("profiles/edit/${created.id}")
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Yeni Profil",
                                            tint = Color.White,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                } else if (profile != null) {
                                    ProfileAvatar(
                                        profile = profile,
                                        size = 118.dp,
                                        showEditBadge = true,
                                        onClick = {
                                            navController.navigate("profiles/edit/${profile.id}")
                                        }
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = if (isAdd) "Yeni Profil" else Profiles.label(profile!!),
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { navController.popBackStack() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 34.dp, vertical = 14.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2C2C2C),
                    contentColor = Color.White
                )
            ) {
                Text("Bitti", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun EditProfileScreen(profileId: String, navController: NavController) {
    val profile = Profiles.items.firstOrNull { it.id == profileId }
    if (profile == null) {
        BackHandler { navController.popBackStack() }
        return
    }

    var name by remember(profile.id) { mutableStateOf(profile.name) }
    var avatarStyle by remember(profile.id) { mutableStateOf(profile.avatarStyle) }
    var lockEnabled by remember(profile.id) { mutableStateOf(profile.lockEnabled) }
    var language by remember(profile.id) { mutableStateOf(profile.language.ifBlank { "Türkçe" }) }
    var birthYear by remember(profile.id) { mutableStateOf(profile.birthYear.ifBlank { "2002" }) }
    var gender by remember(profile.id) { mutableStateOf(profile.gender.ifBlank { "Erkek" }) }
    var avatarMenu by remember { mutableStateOf(false) }
    var languageMenu by remember { mutableStateOf(false) }
    var yearMenu by remember { mutableStateOf(false) }
    var genderMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val canDelete = Profiles.items.indexOfFirst { it.id == profile.id } > 0

    fun saveAndClose() {
        Profiles.update(
            profile.copy(
                name = name.trim(),
                avatarStyle = avatarStyle,
                lockEnabled = lockEnabled,
                language = language,
                birthYear = birthYear,
                gender = gender
            )
        )
        navController.popBackStack()
    }

    BackHandler { saveAndClose() }

    val draft = profile.copy(
        name = name.trim(),
        avatarStyle = avatarStyle
    )

    ProfilePageBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsPageHeader(
                title = "Profili Yönet",
                onBack = { navController.popBackStack() },
                trailing = {
                    Text(
                        text = "Bitti",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { saveAndClose() }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 40.dp)
            ) {
                Spacer(Modifier.height(16.dp))

                Box(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    ProfileAvatar(
                        profile = draft,
                        size = 118.dp,
                        showEditBadge = true,
                        onClick = { avatarMenu = true }
                    )
                    DropdownMenu(
                        expanded = avatarMenu,
                        onDismissRequest = { avatarMenu = false },
                        containerColor = Color(0xFF2A2A2A)
                    ) {
                        ProfileAvatarColors.forEachIndexed { index, palette ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Avatar ${index + 1}",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(palette.first, palette.second)
                                                )
                                            )
                                    )
                                },
                                onClick = {
                                    avatarStyle = index
                                    avatarMenu = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(30.dp))

                EditSectionTitle("Profil Adı")

                Spacer(Modifier.height(9.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    singleLine = true,
                    placeholder = {
                        Text("Profil adı girin", color = Color(0xFF8F8F8F), fontSize = 16.sp)
                    },
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    shape = RoundedCornerShape(6.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White,
                        focusedContainerColor = Color(0xFF0B0B0B),
                        unfocusedContainerColor = Color(0xFF0B0B0B),
                        cursorColor = Color.White
                    )
                )

                Spacer(Modifier.height(24.dp))

                EditSectionTitle("İçerik Tercihleri")

                Spacer(Modifier.height(11.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF2B2B2B))
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Puanlamar",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF0B0B0B))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "18+",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Sınıflandırmaları şurada yönetin:\ncinemax.app/EditProfiles",
                        color = Color(0xFFC7C7C7),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 21.sp
                    )
                }

                Spacer(Modifier.height(24.dp))

                EditSectionTitle("Profil Ayarları")

                Spacer(Modifier.height(11.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF2B2B2B))
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Profil Kilidi",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = lockEnabled,
                            onCheckedChange = { lockEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF5B8DEF),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFF3A3A3A),
                                uncheckedBorderColor = Color(0xFF9A9A9A)
                            )
                        )
                    }
                    Text(
                        text = "Bu profile girmek için Profil PIN'i gerekir.",
                        color = Color(0xFFC7C7C7),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(12.dp))

                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF2B2B2B))
                            .clickable { languageMenu = true }
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Görüntüleme\nDili",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 21.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = language,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Dil seç",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = languageMenu,
                        onDismissRequest = { languageMenu = false },
                        containerColor = Color(0xFF2A2A2A)
                    ) {
                        listOf("Türkçe", "İngilizce", "Almanca", "Fransızca").forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item, color = Color.White) },
                                onClick = {
                                    language = item
                                    languageMenu = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                EditSectionTitle("Kişisel Bilgiler")

                Spacer(Modifier.height(11.dp))

                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF2B2B2B))
                            .clickable { yearMenu = true }
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Doğum Yılı",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = birthYear,
                            color = Color(0xFFD8D8D8),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    DropdownMenu(
                        expanded = yearMenu,
                        onDismissRequest = { yearMenu = false },
                        containerColor = Color(0xFF2A2A2A)
                    ) {
                        listOf("1990", "1995", "2000", "2002", "2005", "2010").forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item, color = Color.White) },
                                onClick = {
                                    birthYear = item
                                    yearMenu = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Box {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF2B2B2B))
                            .clickable { genderMenu = true }
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Text(
                            text = "Cinsiyet",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFF0B0B0B))
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = gender,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Cinsiyet seç",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = genderMenu,
                        onDismissRequest = { genderMenu = false },
                        containerColor = Color(0xFF2A2A2A)
                    ) {
                        listOf("Kadın", "Erkek", "Belirtmek istemiyorum").forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item, color = Color.White) },
                                onClick = {
                                    gender = item
                                    genderMenu = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                Text(
                    text = "Yaş ve Cinsiyet bilgileri neden gerekli? CineMax, bu bilgileri reklamlar ve teklifler dahil olmak üzere daha kişiselleştirilmiş bir deneyim sunmak amacıyla kullanır.",
                    color = Color(0xFFC7C7C7),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp
                )

                if (canDelete) {
                    Spacer(Modifier.height(28.dp))

                    Button(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2C2C2C),
                            contentColor = Color(0xFFFF5A5A)
                        )
                    ) {
                        Text(
                            text = "Profili Sil",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = Color(0xFF242424),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD0D0D0),
            title = { Text("Profili Sil", fontWeight = FontWeight.Bold) },
            text = {
                Text("Bu profili silmek istediğinizden emin misiniz? Bu işlem geri alınamaz.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        if (Profiles.remove(profile.id)) {
                            navController.popBackStack()
                        }
                    }
                ) {
                    Text("Sil", color = Color(0xFFFF5A5A), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Vazgeç", color = Color(0xFFBDBDBD), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun EditSectionTitle(text: String) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Black
    )
}

/** Profil menüsünden açılan basit hesap sayfası. */
@Composable
fun AccountScreen(navController: NavController) {
    BackHandler { navController.popBackStack() }

    CineMaxScaffold(currentRoute = "home", navController = navController) { _ ->
        ProfilePageBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                SettingsPageHeader("Hesap", onBack = { navController.popBackStack() })
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 90.dp)
                ) {
                    Spacer(Modifier.height(20.dp))
                    ProfileAvatar(
                        profile = Profiles.selected,
                        size = 92.dp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = Profiles.label(Profiles.selected),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(28.dp))
                    ProfileMenuCard {
                        AccountInfoRow("Ad Soyad", Profiles.selected.name.ifBlank { "Belirtilmedi" })
                        ProfileMenuDivider()
                        AccountInfoRow("E-posta", "ornek@cinemax.app")
                        ProfileMenuDivider()
                        AccountInfoRow("Üyelik", "CineMax Standart")
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { navController.popBackStack() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2C2C2C),
                            contentColor = Color.White
                        )
                    ) {
                        Text("Profili Düzenle", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFFC7C7C7),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SubscriptionScreen(navController: NavController) {
    BackHandler { navController.popBackStack() }

    CineMaxScaffold(currentRoute = "home", navController = navController) { _ ->
        ProfilePageBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                SettingsPageHeader("Abonelik", onBack = { navController.popBackStack() })
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 90.dp)
                ) {
                    Spacer(Modifier.height(18.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF2B2B2B))
                            .padding(22.dp)
                    ) {
                        Text(
                            text = "CineMax Standart",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Aylık ₺149,90",
                            color = Color(0xFFC7C7C7),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "4K UHD  •  2 eşzamanlı yayın\nReklamsız izleme  •  Çevrimdışı indirme",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 23.sp
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    ProfileMenuCard {
                        SettingsMenuRow("Planı Yönet") { }
                        ProfileMenuDivider()
                        SettingsMenuRow("Faturalandırma Geçmişi") { }
                        ProfileMenuDivider()
                        SettingsMenuRow("Ödeme Yöntemleri") { }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyScreen(navController: NavController) {
    var personalized by remember { mutableStateOf(true) }
    var history by remember { mutableStateOf(true) }
    BackHandler { navController.popBackStack() }

    CineMaxScaffold(currentRoute = "home", navController = navController) { _ ->
        ProfilePageBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                SettingsPageHeader("Gizlilik", onBack = { navController.popBackStack() })
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 90.dp)
                ) {
                    Spacer(Modifier.height(18.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF2B2B2B))
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Kişiselleştirilmiş Öneriler",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = personalized,
                                onCheckedChange = { personalized = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF5B8DEF),
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color(0xFF3A3A3A),
                                    uncheckedBorderColor = Color(0xFF9A9A9A)
                                )
                            )
                        }
                        Text(
                            text = "İzleme alışkanlıklarınıza göre öneriler sunulur.",
                            color = Color(0xFFC7C7C7),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF2B2B2B))
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "İzleme Geçmişi",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = history,
                                onCheckedChange = { history = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF5B8DEF),
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color(0xFF3A3A3A),
                                    uncheckedBorderColor = Color(0xFF9A9A9A)
                                )
                            )
                        }
                        Text(
                            text = "İzlediğiniz içerikler profilinizde saklanır.",
                            color = Color(0xFFC7C7C7),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "CineMax, kişisel verilerinizi yalnızca hizmeti sunmak ve deneyiminizi iyileştirmek için kullanır.",
                        color = Color(0xFFC7C7C7),
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}
