package com.northfield.glossmark.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.northfield.glossmark.domain.DepthUnit
import com.northfield.glossmark.domain.LaborRateMatrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.glossMarkPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "glossmark_prefs")

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
}

data class StudioPreferences(
    val depthUnit: DepthUnit = DepthUnit.MILS,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val shopName: String = "Northfield Detail Studio",
    val techName: String = "Lead Detailer",
    val defaultHourlyRateUsd: Double = 125.0,
    val laborMatrix: LaborRateMatrix = LaborRateMatrix(),
    val lastActiveInspectionId: String = "walkaround-starter-1",
    val proPreviewEnabled: Boolean = false,
    val lastSyncedEpochMs: Long = 0L,
)

class PreferencesRepository(
    context: Context,
) {
    private val dataStore = context.applicationContext.glossMarkPrefsDataStore
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val preferencesFlow: Flow<StudioPreferences> =
        dataStore.data
            .map { prefs -> prefs.toStudioPreferences() }
            .flowOn(Dispatchers.IO)

    suspend fun getSnapshot(): StudioPreferences =
        withContext(Dispatchers.IO) {
            dataStore.data.first().toStudioPreferences()
        }

    suspend fun setDepthUnit(unit: DepthUnit) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_DEPTH_UNIT] = unit.name }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_THEME_MODE] = mode.name }
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
        }
    }

    suspend fun updateShopProfile(
        shopName: String,
        techName: String,
        hourlyRateUsd: Double,
    ) {
        withContext(Dispatchers.IO) {
            dataStore.edit {
                it[KEY_SHOP_NAME] = shopName.take(80)
                it[KEY_TECH_NAME] = techName.take(60)
                it[KEY_HOURLY_RATE] = hourlyRateUsd.coerceIn(25.0, 500.0)
            }
        }
    }

    suspend fun updateLaborMatrix(matrix: LaborRateMatrix) {
        withContext(Dispatchers.IO) {
            dataStore.edit {
                it[KEY_LABOR_MATRIX] = json.encodeToString(matrix)
            }
        }
    }

    suspend fun setLastActiveInspectionId(id: String) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_LAST_INSPECTION_ID] = id }
        }
    }

    suspend fun setProPreviewEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_PRO_PREVIEW] = enabled }
        }
    }

    suspend fun setLastSyncedEpochMs(epochMs: Long) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_LAST_SYNCED] = epochMs }
        }
    }

    private fun Preferences.toStudioPreferences(): StudioPreferences {
        val unit = runCatching {
            DepthUnit.valueOf(this[KEY_DEPTH_UNIT] ?: DepthUnit.MILS.name)
        }.getOrDefault(DepthUnit.MILS)
        val theme = runCatching {
            ThemeMode.valueOf(this[KEY_THEME_MODE] ?: ThemeMode.DARK.name)
        }.getOrDefault(ThemeMode.DARK)
        val matrix = this[KEY_LABOR_MATRIX]?.let {
            runCatching { json.decodeFromString<LaborRateMatrix>(it) }.getOrNull()
        } ?: LaborRateMatrix()
        return StudioPreferences(
            depthUnit = unit,
            themeMode = theme,
            dynamicColor = this[KEY_DYNAMIC_COLOR] ?: false,
            shopName = this[KEY_SHOP_NAME] ?: "Northfield Detail Studio",
            techName = this[KEY_TECH_NAME] ?: "Lead Detailer",
            defaultHourlyRateUsd = this[KEY_HOURLY_RATE] ?: 125.0,
            laborMatrix = matrix,
            lastActiveInspectionId = this[KEY_LAST_INSPECTION_ID] ?: "walkaround-starter-1",
            proPreviewEnabled = this[KEY_PRO_PREVIEW] ?: false,
            lastSyncedEpochMs = this[KEY_LAST_SYNCED] ?: 0L,
        )
    }

    private companion object {
        val KEY_DEPTH_UNIT = stringPreferencesKey("depth_unit")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val KEY_SHOP_NAME = stringPreferencesKey("shop_name")
        val KEY_TECH_NAME = stringPreferencesKey("tech_name")
        val KEY_HOURLY_RATE = doublePreferencesKey("hourly_rate")
        val KEY_LABOR_MATRIX = stringPreferencesKey("labor_matrix")
        val KEY_LAST_INSPECTION_ID = stringPreferencesKey("last_inspection_id")
        val KEY_PRO_PREVIEW = booleanPreferencesKey("pro_preview")
        val KEY_LAST_SYNCED = longPreferencesKey("last_synced")
    }
}
