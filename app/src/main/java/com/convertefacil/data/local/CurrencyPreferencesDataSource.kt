package com.convertefacil.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.convertefacil.domain.model.ThemeMode
import com.convertefacil.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class CachedQuoteEntry(
    val fromCode: String,
    val toCode: String,
    val rate: String,
    val fetchedAtMillis: Long
)

interface LocalStorageDataSource {
    val preferencesFlow: Flow<UserPreferences>
    suspend fun saveSelectedPair(fromCode: String, toCode: String)
    suspend fun saveLastInput(rawInput: String)
    suspend fun toggleFavorite(code: String)
    suspend fun recordRecentCurrency(code: String)
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun getCachedQuotes(): Map<String, CachedQuoteEntry>
    suspend fun upsertCachedQuotes(entries: List<CachedQuoteEntry>)
}

@Singleton
class CurrencyPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json
) : LocalStorageDataSource {

    override val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        val fromCode = prefs[KEY_FROM_CURRENCY]
            ?.takeIf { FiatCurrencyCatalog.isFiatSupported(it) }
            ?: UserPreferences.DEFAULT_FROM_CURRENCY

        val toCode = prefs[KEY_TO_CURRENCY]
            ?.takeIf { FiatCurrencyCatalog.isFiatSupported(it) }
            ?: UserPreferences.DEFAULT_TO_CURRENCY

        val rawInput = prefs[KEY_LAST_INPUT] ?: UserPreferences.DEFAULT_INPUT_AMOUNT

        val favorites = prefs[KEY_FAVORITES]
            ?.filter { FiatCurrencyCatalog.isFiatSupported(it) }
            ?.toSet()
            ?: UserPreferences.DEFAULT_FAVORITES

        val recents = prefs[KEY_RECENTS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() && FiatCurrencyCatalog.isFiatSupported(it) }
            ?.ifEmpty { UserPreferences.DEFAULT_RECENTS }
            ?: UserPreferences.DEFAULT_RECENTS

        val themeMode = prefs[KEY_THEME_MODE]
            ?.let { raw -> runCatching { ThemeMode.valueOf(raw) }.getOrNull() }
            ?: ThemeMode.SYSTEM

        UserPreferences(
            fromCurrencyCode = fromCode,
            toCurrencyCode = toCode,
            lastRawInput = rawInput,
            favoriteCodes = favorites,
            recentCodes = recents,
            themeMode = themeMode
        )
    }

    override suspend fun saveSelectedPair(fromCode: String, toCode: String) {
        dataStore.edit { prefs ->
            prefs[KEY_FROM_CURRENCY] = fromCode
            prefs[KEY_TO_CURRENCY] = toCode
        }
    }

    override suspend fun saveLastInput(rawInput: String) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_INPUT] = rawInput
        }
    }

    override suspend fun toggleFavorite(code: String) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_FAVORITES] ?: UserPreferences.DEFAULT_FAVORITES
            prefs[KEY_FAVORITES] = if (code in current) {
                current - code
            } else {
                current + code
            }
        }
    }

    override suspend fun recordRecentCurrency(code: String) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_RECENTS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: UserPreferences.DEFAULT_RECENTS
            val updated = (listOf(code) + current.filterNot { it == code }).take(MAX_RECENTS)
            prefs[KEY_RECENTS] = updated.joinToString(",")
        }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = themeMode.name
        }
    }

    override suspend fun getCachedQuotes(): Map<String, CachedQuoteEntry> {
        val raw = dataStore.data.first()[KEY_QUOTES_CACHE] ?: return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, CachedQuoteEntry>>(raw)
        }.getOrDefault(emptyMap())
    }

    override suspend fun upsertCachedQuotes(entries: List<CachedQuoteEntry>) {
        if (entries.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[KEY_QUOTES_CACHE]
                ?.let { raw -> runCatching { json.decodeFromString<Map<String, CachedQuoteEntry>>(raw) }.getOrNull() }
                ?.toMutableMap()
                ?: mutableMapOf()

            entries.forEach { entry ->
                current[pairKey(entry.fromCode, entry.toCode)] = entry
            }
            prefs[KEY_QUOTES_CACHE] = json.encodeToString(current)
        }
    }

    companion object {
        private const val MAX_RECENTS = 6
        private val KEY_FROM_CURRENCY = stringPreferencesKey("from_currency")
        private val KEY_TO_CURRENCY = stringPreferencesKey("to_currency")
        private val KEY_LAST_INPUT = stringPreferencesKey("last_input")
        private val KEY_FAVORITES = stringSetPreferencesKey("favorite_currencies")
        private val KEY_RECENTS = stringPreferencesKey("recent_currencies")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_QUOTES_CACHE = stringPreferencesKey("quotes_cache_json")

        fun pairKey(fromCode: String, toCode: String): String =
            "${fromCode.uppercase()}-${toCode.uppercase()}"
    }
}
