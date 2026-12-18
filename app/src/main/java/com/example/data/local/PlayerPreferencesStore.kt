package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playerPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mx_player_prefs"
)

enum class SubtitleSizeOption(val label: String, val sp: Float) {
    SMALL("Small", 14f),
    NORMAL("Normal", 17f),
    LARGE("Large", 21f),
    XL("XL", 26f)
}

enum class SubtitleColorOption(val label: String, val argb: Long) {
    WHITE("White", 0xFFFFFFFFL),
    YELLOW("Yellow", 0xFFFFEB3BL),
    CYAN("Cyan", 0xFF4DD0E1L)
}

enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    CROP("Crop"),
    STRETCH("Stretch"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3")
}

@Immutable
data class PlayerStylePrefs(
    val subtitleSize: SubtitleSizeOption = SubtitleSizeOption.NORMAL,
    val subtitleColor: SubtitleColorOption = SubtitleColorOption.WHITE,
    val subtitleBgOpacity: Float = 0.65f,
    val defaultAspectRatio: AspectRatioMode = AspectRatioMode.FIT
)

class PlayerPreferencesStore(private val context: Context) {

    private object Keys {
        val SUB_SIZE = stringPreferencesKey("sub_size")
        val SUB_COLOR = stringPreferencesKey("sub_color")
        val SUB_BG_ALPHA = floatPreferencesKey("sub_bg_alpha")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
    }

    val prefsFlow: Flow<PlayerStylePrefs> = context.playerPrefsDataStore.data.map { p ->
        val size = p[Keys.SUB_SIZE]?.let { name -> SubtitleSizeOption.entries.firstOrNull { it.name == name } }
            ?: SubtitleSizeOption.NORMAL
        val color = p[Keys.SUB_COLOR]?.let { name -> SubtitleColorOption.entries.firstOrNull { it.name == name } }
            ?: SubtitleColorOption.WHITE
        val alpha = (p[Keys.SUB_BG_ALPHA] ?: 0.65f).coerceIn(0f, 0.9f)
        val aspect = p[Keys.ASPECT_RATIO]?.let { name -> AspectRatioMode.entries.firstOrNull { it.name == name } }
            ?: AspectRatioMode.FIT
        PlayerStylePrefs(size, color, alpha, aspect)
    }

    suspend fun updateSubtitleSize(size: SubtitleSizeOption) {
        context.playerPrefsDataStore.edit { it[Keys.SUB_SIZE] = size.name }
    }

    suspend fun updateSubtitleColor(color: SubtitleColorOption) {
        context.playerPrefsDataStore.edit { it[Keys.SUB_COLOR] = color.name }
    }

    suspend fun updateSubtitleBgOpacity(alpha: Float) {
        context.playerPrefsDataStore.edit { it[Keys.SUB_BG_ALPHA] = alpha.coerceIn(0f, 0.9f) }
    }

    suspend fun updateDefaultAspectRatio(mode: AspectRatioMode) {
        context.playerPrefsDataStore.edit { it[Keys.ASPECT_RATIO] = mode.name }
    }
}
