package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.AngleUnit
import com.example.engine.BaseDelSpec
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.calculatorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "multibase_calculator_prefs",
)

data class HistoryEntry(
    val id: Long,
    val expression: String,
    val result: String,
    val decimalResult: String,
    val systemLabel: String,
    val timestampMs: Long,
)

data class StoredSettings(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val baseDelRadix: Int = 10,
    val baseDelGroupSize: Int = 3,
)

class CalculatorRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val ANGLE_UNIT = stringPreferencesKey("angle_unit")
        val HISTORY_JSON = stringPreferencesKey("calculation_history")
        val BASE_DEL_RADIX = intPreferencesKey("base_del_radix")
        val BASE_DEL_GROUP = intPreferencesKey("base_del_group")
    }

    val settingsFlow: Flow<StoredSettings> = context.calculatorDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME]?.let { name ->
            ThemePreference.entries.firstOrNull { it.name == name }
        } ?: ThemePreference.SYSTEM
        val angle = prefs[Keys.ANGLE_UNIT]?.let { name ->
            AngleUnit.entries.firstOrNull { it.name == name }
        } ?: AngleUnit.DEG
        val radix = (prefs[Keys.BASE_DEL_RADIX] ?: 10).coerceIn(2, 36)
        val group = (prefs[Keys.BASE_DEL_GROUP] ?: 3).coerceIn(1, 12)
        StoredSettings(
            themePreference = theme,
            angleUnit = angle,
            baseDelRadix = radix,
            baseDelGroupSize = group,
        )
    }

    val historyFlow: Flow<List<HistoryEntry>> = context.calculatorDataStore.data.map { prefs ->
        decodeHistory(prefs[Keys.HISTORY_JSON] ?: "[]")
    }

    suspend fun setThemePreference(pref: ThemePreference) {
        context.calculatorDataStore.edit { it[Keys.THEME] = pref.name }
    }

    suspend fun setAngleUnit(unit: AngleUnit) {
        context.calculatorDataStore.edit { it[Keys.ANGLE_UNIT] = unit.name }
    }

    suspend fun setBaseDelSpec(spec: BaseDelSpec) {
        context.calculatorDataStore.edit {
            it[Keys.BASE_DEL_RADIX] = spec.radix
            it[Keys.BASE_DEL_GROUP] = spec.groupSize
        }
    }

    suspend fun addHistoryEntry(entry: HistoryEntry) {
        context.calculatorDataStore.edit { prefs ->
            val current = decodeHistory(prefs[Keys.HISTORY_JSON] ?: "[]").toMutableList()
            current.add(0, entry)
            val trimmed = current.take(100)
            prefs[Keys.HISTORY_JSON] = encodeHistory(trimmed)
        }
    }

    suspend fun deleteHistoryEntry(id: Long) {
        context.calculatorDataStore.edit { prefs ->
            val current = decodeHistory(prefs[Keys.HISTORY_JSON] ?: "[]").filterNot { it.id == id }
            prefs[Keys.HISTORY_JSON] = encodeHistory(current)
        }
    }

    suspend fun clearHistory() {
        context.calculatorDataStore.edit { prefs ->
            prefs[Keys.HISTORY_JSON] = "[]"
        }
    }

    private fun encodeHistory(list: List<HistoryEntry>): String {
        val arr = JSONArray()
        for (item in list) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("expression", item.expression)
                put("result", item.result)
                put("decimalResult", item.decimalResult)
                put("systemLabel", item.systemLabel)
                put("timestampMs", item.timestampMs)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeHistory(json: String): List<HistoryEntry> {
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        HistoryEntry(
                            id = obj.optLong("id", i.toLong()),
                            expression = obj.optString("expression", ""),
                            result = obj.optString("result", ""),
                            decimalResult = obj.optString("decimalResult", ""),
                            systemLabel = obj.optString("systemLabel", "Decimal"),
                            timestampMs = obj.optLong("timestampMs", 0L),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
