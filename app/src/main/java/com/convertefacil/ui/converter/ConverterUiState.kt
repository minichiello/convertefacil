package com.convertefacil.ui.converter

import androidx.compose.runtime.Immutable
import com.convertefacil.data.local.FiatCurrencyCatalog
import com.convertefacil.domain.model.Currency
import com.convertefacil.domain.model.ThemeMode
import com.convertefacil.domain.model.UserPreferences
import java.math.BigDecimal

enum class ActiveInputField {
    SOURCE,
    TARGET
}

enum class CurrencyPickerTarget {
    NONE,
    FROM,
    TO
}

@Immutable
data class ConverterUiState(
    val fromCurrency: Currency = FiatCurrencyCatalog.findByCode(UserPreferences.DEFAULT_FROM_CURRENCY)
        ?: FiatCurrencyCatalog.currencies.first(),
    val toCurrency: Currency = FiatCurrencyCatalog.findByCode(UserPreferences.DEFAULT_TO_CURRENCY)
        ?: FiatCurrencyCatalog.currencies[1],
    val activeField: ActiveInputField = ActiveInputField.SOURCE,
    val sourceRawInput: String = UserPreferences.DEFAULT_INPUT_AMOUNT,
    val targetRawInput: String = "0",
    val sourceDisplayText: String = UserPreferences.DEFAULT_INPUT_AMOUNT,
    val targetDisplayText: String = "0,00",
    val currentRate: BigDecimal? = null,
    val formattedUnitRate: String? = null,
    val quoteTimestampMillis: Long? = null,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val isOnline: Boolean = true,
    val hasOfflineNoCacheError: Boolean = false,
    val hasTransientError: Boolean = false,
    val copiedFeedbackActive: Boolean = false,
    val pickerTarget: CurrencyPickerTarget = CurrencyPickerTarget.NONE,
    val searchQuery: String = "",
    val allCurrencies: List<Currency> = FiatCurrencyCatalog.currencies,
    val favoriteCodes: Set<String> = UserPreferences.DEFAULT_FAVORITES,
    val recentCodes: List<String> = UserPreferences.DEFAULT_RECENTS,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isThemeDialogOpen: Boolean = false
) {
    val favoriteCurrencies: List<Currency>
        get() = allCurrencies.filter { it.code in favoriteCodes }

    val recentCurrencies: List<Currency>
        get() = recentCodes
            .mapNotNull { code -> allCurrencies.find { it.code == code } }
            .filter { it.code !in favoriteCodes }

    val filteredCurrencies: List<Currency>
        get() {
            val query = searchQuery.normalizeForSearch()
            if (query.isEmpty()) return allCurrencies
            return allCurrencies.filter { currency ->
                currency.code.normalizeForSearch().contains(query) ||
                    currency.namePtBr.normalizeForSearch().contains(query) ||
                    currency.searchKeywords.normalizeForSearch().contains(query)
            }
        }
}

private val DIACRITICS_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()

internal fun String.normalizeForSearch(): String {
    val normalized = java.text.Normalizer.normalize(this.trim(), java.text.Normalizer.Form.NFD)
    return DIACRITICS_REGEX.replace(normalized, "").lowercase()
}
