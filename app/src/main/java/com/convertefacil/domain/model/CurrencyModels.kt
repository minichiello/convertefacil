package com.convertefacil.domain.model

import androidx.compose.runtime.Immutable
import java.math.BigDecimal

@Immutable
data class Currency(
    val code: String,
    val namePtBr: String,
    val symbol: String,
    val flagEmoji: String,
    val searchKeywords: String
)

@Immutable
data class ExchangeQuote(
    val fromCode: String,
    val toCode: String,
    val rate: BigDecimal,
    val timestampMillis: Long,
    val isFromCache: Boolean
)

@Immutable
data class ConversionResult(
    val sourceAmount: BigDecimal,
    val convertedAmount: BigDecimal,
    val rate: BigDecimal,
    val timestampMillis: Long,
    val isFromCache: Boolean
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Immutable
data class UserPreferences(
    val fromCurrencyCode: String = DEFAULT_FROM_CURRENCY,
    val toCurrencyCode: String = DEFAULT_TO_CURRENCY,
    val lastRawInput: String = DEFAULT_INPUT_AMOUNT,
    val favoriteCodes: Set<String> = DEFAULT_FAVORITES,
    val recentCodes: List<String> = DEFAULT_RECENTS,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
) {
    companion object {
        const val DEFAULT_FROM_CURRENCY = "USD"
        const val DEFAULT_TO_CURRENCY = "BRL"
        const val DEFAULT_INPUT_AMOUNT = "100"
        val DEFAULT_FAVORITES = setOf("BRL", "USD", "EUR", "GBP")
        val DEFAULT_RECENTS = listOf("USD", "BRL", "EUR")
    }
}
