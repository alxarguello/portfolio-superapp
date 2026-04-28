package com.demo.vertical.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.demo.lib.navigation.AppRoute
import com.demo.lib.storage.BottomNavConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class UpdateNavConfigUseCase @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    fun observe(): Flow<BottomNavConfig> = dataStore.data.map { prefs ->
        BottomNavConfig(
            mainVertical = prefs[KEY_MAIN] ?: BottomNavConfig.DEFAULT.mainVertical,
            quickLeftVertical = prefs[KEY_LEFT] ?: BottomNavConfig.DEFAULT.quickLeftVertical,
            quickRightVertical = prefs[KEY_RIGHT] ?: BottomNavConfig.DEFAULT.quickRightVertical,
        )
    }

    suspend fun update(config: BottomNavConfig): Result<Unit> {
        val error = validate(config)
        if (error != null) return Result.failure(IllegalArgumentException(error))

        dataStore.edit { prefs ->
            prefs[KEY_MAIN] = config.mainVertical
            prefs[KEY_LEFT] = config.quickLeftVertical
            prefs[KEY_RIGHT] = config.quickRightVertical
        }
        return Result.success(Unit)
    }

    suspend fun resetToDefaults() {
        update(BottomNavConfig.DEFAULT)
    }

    companion object {
        private val KEY_MAIN = stringPreferencesKey("nav_main")
        private val KEY_LEFT = stringPreferencesKey("nav_left")
        private val KEY_RIGHT = stringPreferencesKey("nav_right")

        fun validate(config: BottomNavConfig): String? {
            val slots = listOf(config.mainVertical, config.quickLeftVertical, config.quickRightVertical)

            // No duplicates
            if (slots.distinct().size != slots.size) {
                return "Each slot must have a different vertical"
            }

            // Settings not assignable
            if (AppRoute.Settings.path in slots) {
                return "Settings cannot be assigned to a navigation slot"
            }

            // All slots must be valid configurable verticals
            val validPaths = AppRoute.configurableVerticals.map { it.path }.toSet()
            val invalid = slots.firstOrNull { it !in validPaths }
            if (invalid != null) {
                return "Invalid vertical: $invalid"
            }

            return null
        }
    }
}
