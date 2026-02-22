package com.example.aicustomtheme

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class BackgroundRepository(private val context: Context) {

    private val BACKGROUND_KEY = stringPreferencesKey("app_background")

    val backgroundFlow: Flow<AppBackground> = context.dataStore.data
        .map { preferences ->
            val savedValue = preferences[BACKGROUND_KEY] ?: "SOLID:4281545523" // Default color
            parseBackground(savedValue)
        }

    suspend fun saveBackground(background: AppBackground) {
        context.dataStore.edit { preferences ->
            preferences[BACKGROUND_KEY] = serializeBackground(background)
        }
    }

    // STRICT RULE: No Regex used for parsing
    private fun parseBackground(data: String): AppBackground {
        val separatorIndex = data.indexOf(':')
        if (separatorIndex == -1) return AppBackground.SolidColor(0xFF1E1E1E)

        val type = data.substring(0, separatorIndex)
        val values = data.substring(separatorIndex + 1)

        return when (type) {
            "SOLID" -> {
                val color = values.toLongOrNull() ?: 0xFF1E1E1E
                AppBackground.SolidColor(color)
            }
            "GRADIENT" -> {
                val commaIndex = values.indexOf(',')
                if (commaIndex == -1) return AppBackground.SolidColor(0xFF1E1E1E)
                val start = values.substring(0, commaIndex).toLongOrNull() ?: 0xFF1E1E1E
                val end = values.substring(commaIndex + 1).toLongOrNull() ?: 0xFF000000
                AppBackground.Gradient(start, end)
            }
            "SHADER" -> AppBackground.ShaderCanvas
            else -> AppBackground.SolidColor(0xFF1E1E1E)
        }
    }

    private fun serializeBackground(background: AppBackground): String {
        return when (background) {
            is AppBackground.SolidColor -> "SOLID:${background.color}"
            is AppBackground.Gradient -> "GRADIENT:${background.startColor},${background.endColor}"
            is AppBackground.ShaderCanvas -> "SHADER:NONE"
        }
    }
}