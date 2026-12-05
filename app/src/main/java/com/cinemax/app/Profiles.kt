package com.cinemax.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Uygulamadaki izleyici profili. İlk kurulumda tek boş profil oluşturulur;
 * kullanıcı "Profilleri Yönet" ekranından isim, avatar ve yeni profil ekleyebilir.
 */
data class CineMaxProfile(
    val id: String,
    val name: String = "",
    val avatarStyle: Int = 0,
    val isKids: Boolean = false,
    val birthYear: String = "",
    val gender: String = "",
    val language: String = "Türkçe",
    val lockEnabled: Boolean = false
)

object Profiles {
    private const val PREFS = "cinemax_profiles"
    private const val KEY_ITEMS = "items"
    private const val KEY_SELECTED = "selected"
    private var prefs: SharedPreferences? = null
    private val gson = Gson()

    val items = mutableStateListOf(
        CineMaxProfile(id = "profile-1", avatarStyle = 0)
    )

    var selectedId by mutableStateOf("profile-1")
        private set

    val selected: CineMaxProfile
        get() = items.firstOrNull { it.id == selectedId }
            ?: items.firstOrNull()
            ?: CineMaxProfile(id = "profile-1")

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val json = prefs?.getString(KEY_ITEMS, null)
        if (json != null) {
            try {
                val type = object : TypeToken<List<CineMaxProfile>>() {}.type
                val loaded: List<CineMaxProfile> = gson.fromJson(json, type) ?: emptyList()
                if (loaded.isNotEmpty()) {
                    items.clear()
                    items.addAll(loaded)
                }
            } catch (_: Exception) {
            }
        }
        val stored = prefs?.getString(KEY_SELECTED, null)
        if (stored != null && items.any { it.id == stored }) {
            selectedId = stored
        } else if (items.none { it.id == selectedId }) {
            selectedId = items.first().id
        }
    }

    /** İsim girilmediyse ekranda "Profil 1" gibi geçici bir etiket gösterilir. */
    fun label(profile: CineMaxProfile): String {
        val trimmed = profile.name.trim()
        if (trimmed.isNotEmpty()) return trimmed
        val index = items.indexOfFirst { it.id == profile.id }
        return if (index >= 0) "Profil ${index + 1}" else "Profil"
    }

    fun select(id: String) {
        if (items.none { it.id == id }) return
        selectedId = id
        prefs?.edit()?.putString(KEY_SELECTED, id)?.apply()
    }

    fun update(updated: CineMaxProfile) {
        val index = items.indexOfFirst { it.id == updated.id }
        if (index >= 0) {
            items[index] = updated
            save()
        }
    }

    fun add(): CineMaxProfile {
        val profile = CineMaxProfile(
            id = "profile-${System.currentTimeMillis()}",
            avatarStyle = items.size % ProfileAvatarColors.size
        )
        items.add(profile)
        save()
        return profile
    }

    /**
     * İlk profil silinemez; diğer profiller kaldırılabilir.
     * Silinen profil seçiliyse ilk profile geri dönülür.
     */
    fun remove(id: String): Boolean {
        val index = items.indexOfFirst { it.id == id }
        if (index <= 0) return false

        items.removeAt(index)
        if (selectedId == id) {
            selectedId = items.first().id
            prefs?.edit()?.putString(KEY_SELECTED, selectedId)?.apply()
        }
        save()
        return true
    }

    private fun save() {
        try {
            prefs?.edit()?.putString(KEY_ITEMS, gson.toJson(items.toList()))?.apply()
        } catch (_: Exception) {
        }
    }
}

val ProfileAvatarColors: List<Pair<Color, Color>> = listOf(
    Color(0xFF5A3324) to Color(0xFFA9744F),
    Color(0xFF173559) to Color(0xFF3D6FA5),
    Color(0xFF422653) to Color(0xFF7C4C9E),
    Color(0xFF28402F) to Color(0xFF527D5E)
)

/**
 * Boş profillerde kişi simgesi, isim girildiğinde baş harf gösteren
 * yuvarlak avatar. Seçili profil beyaz halka ile işaretlenir.
 */
@Composable
fun ProfileAvatar(
    profile: CineMaxProfile,
    size: Dp,
    modifier: Modifier = Modifier,
    selectedRing: Boolean = false,
    showEditBadge: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val palette = ProfileAvatarColors[profile.avatarStyle.coerceIn(0, ProfileAvatarColors.lastIndex)]
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (selectedRing) {
                    Modifier
                        .border(2.dp, Color.White, CircleShape)
                        .padding(4.dp)
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(palette.first, palette.second))),
            contentAlignment = Alignment.Center
        ) {
            val initial = profile.name.trim().firstOrNull()?.uppercase()
            if (initial != null) {
                Text(
                    text = initial.toString(),
                    color = Color.White,
                    fontSize = (size.value * 0.38f).sp,
                    fontWeight = FontWeight.Black
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxSize(0.5f)
                )
            }
        }

        if (showEditBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.3f)
                    .clip(CircleShape)
                    .background(Color.Black)
                    .border(1.dp, Color(0xFF222222), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Avatarı değiştir",
                    tint = Color.White,
                    modifier = Modifier.fillMaxSize(0.52f)
                )
            }
        }
    }
}
