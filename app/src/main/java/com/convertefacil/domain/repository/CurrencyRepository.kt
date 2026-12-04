package com.convertefacil.domain.repository

import com.convertefacil.domain.model.Currency
import com.convertefacil.domain.model.ExchangeQuote
import com.convertefacil.domain.model.ThemeMode
import com.convertefacil.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface CurrencyRepository {

    val preferencesFlow: Flow<UserPreferences>

    fun getSupportedFiatCurrencies(): List<Currency>

    fun findCurrency(code: String): Currency?

    /**
     * Gets an exchange quote for [fromCode] -> [toCode].
     * Follows an offline-first strategy: attempts network when online and cache is stale or
     * [forceRefresh] is true, and falls back to cached quotes (direct, inverse, or cross-rate)
     * whenever offline or when network fails.
     */
    suspend fun getQuote(
        fromCode: String,
        toCode: String,
        forceRefresh: Boolean = false
    ): Result<ExchangeQuote>

    /**
     * Returns the best locally cached quote without performing network I/O, if available.
     */
    suspend fun getCachedQuote(fromCode: String, toCode: String): ExchangeQuote?

    suspend fun saveSelectedPair(fromCode: String, toCode: String)

    suspend fun saveLastInput(rawInput: String)

    suspend fun toggleFavorite(code: String)

    suspend fun recordRecentCurrency(code: String)

    suspend fun setThemeMode(themeMode: ThemeMode)
}
