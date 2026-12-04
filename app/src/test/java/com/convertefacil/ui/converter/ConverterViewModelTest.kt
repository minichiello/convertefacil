package com.convertefacil.ui.converter

import app.cash.turbine.test
import com.convertefacil.core.network.NetworkMonitor
import com.convertefacil.data.local.FiatCurrencyCatalog
import com.convertefacil.data.repository.OfflineNoCacheException
import com.convertefacil.domain.model.Currency
import com.convertefacil.domain.model.ExchangeQuote
import com.convertefacil.domain.model.ThemeMode
import com.convertefacil.domain.model.UserPreferences
import com.convertefacil.domain.repository.CurrencyRepository
import com.convertefacil.domain.usecase.ConvertCurrencyUseCase
import com.convertefacil.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class ConverterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `initial load populates converted amount and unit rate`() = runTest {
        val repo = FakeCurrencyRepository()
        val viewModel = ConverterViewModel(
            repository = repo,
            convertCurrencyUseCase = ConvertCurrencyUseCase(),
            networkMonitor = FakeNetworkMonitor(online = true)
        )

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isInitialLoading)
            assertEquals("USD", state.fromCurrency.code)
            assertEquals("BRL", state.toCurrency.code)
            assertEquals("100", state.sourceDisplayText)
            assertEquals("542,00", state.targetDisplayText)
            assertEquals("5,42", state.formattedUnitRate)
        }
    }

    @Test
    fun `typing digits updates target display immediately`() = runTest {
        val repo = FakeCurrencyRepository()
        val viewModel = ConverterViewModel(
            repository = repo,
            convertCurrencyUseCase = ConvertCurrencyUseCase(),
            networkMonitor = FakeNetworkMonitor(online = true)
        )

        viewModel.onClearPressed()
        viewModel.onDigitPressed('2')
        viewModel.onDigitPressed('5')
        viewModel.onDecimalSeparatorPressed()
        viewModel.onDigitPressed('5')

        val state = viewModel.uiState.value
        assertEquals("25,5", state.sourceDisplayText)
        assertEquals("138,21", state.targetDisplayText)
    }

    @Test
    fun `editing target field calculates reverse conversion`() = runTest {
        val repo = FakeCurrencyRepository()
        val viewModel = ConverterViewModel(
            repository = repo,
            convertCurrencyUseCase = ConvertCurrencyUseCase(),
            networkMonitor = FakeNetworkMonitor(online = true)
        )

        viewModel.onActiveFieldChanged(ActiveInputField.TARGET)
        viewModel.onClearPressed()
        viewModel.onDigitPressed('5')
        viewModel.onDigitPressed('4')
        viewModel.onDigitPressed('2')

        val state = viewModel.uiState.value
        assertEquals(ActiveInputField.TARGET, state.activeField)
        assertEquals("542", state.targetDisplayText)
        assertEquals("100,00", state.sourceDisplayText)
    }

    @Test
    fun `swap currencies switches from and to currencies and fetches new rate`() = runTest {
        val repo = FakeCurrencyRepository()
        val viewModel = ConverterViewModel(
            repository = repo,
            convertCurrencyUseCase = ConvertCurrencyUseCase(),
            networkMonitor = FakeNetworkMonitor(online = true)
        )

        viewModel.onSwapCurrencies()

        val state = viewModel.uiState.value
        assertEquals("BRL", state.fromCurrency.code)
        assertEquals("USD", state.toCurrency.code)
        assertEquals("18,45", state.targetDisplayText)
    }

    @Test
    fun `search filter handles accents and country keywords in pt-BR`() = runTest {
        val repo = FakeCurrencyRepository()
        val viewModel = ConverterViewModel(
            repository = repo,
            convertCurrencyUseCase = ConvertCurrencyUseCase(),
            networkMonitor = FakeNetworkMonitor(online = true)
        )

        viewModel.onOpenCurrencyPicker(CurrencyPickerTarget.TO)
        viewModel.onSearchQueryChanged("suica")
        val matches = viewModel.uiState.value.filteredCurrencies
        assertEquals(1, matches.size)
        assertEquals("CHF", matches.first().code)
    }

    @Test
    fun `offline without cache exposes offline empty error state`() = runTest {
        val repo = FakeCurrencyRepository(failWithOfflineNoCache = true)
        val viewModel = ConverterViewModel(
            repository = repo,
            convertCurrencyUseCase = ConvertCurrencyUseCase(),
            networkMonitor = FakeNetworkMonitor(online = false)
        )

        val state = viewModel.uiState.value
        assertTrue(state.hasOfflineNoCacheError)
        assertFalse(state.isInitialLoading)
    }

    private class FakeNetworkMonitor(online: Boolean) : NetworkMonitor {
        val onlineFlow = MutableStateFlow(online)
        override fun isOnline(): Boolean = onlineFlow.value
        override val isOnlineFlow: Flow<Boolean> = onlineFlow
    }

    private class FakeCurrencyRepository(
        private val failWithOfflineNoCache: Boolean = false
    ) : CurrencyRepository {
        private val prefs = MutableStateFlow(UserPreferences())
        override val preferencesFlow: Flow<UserPreferences> = prefs

        override fun getSupportedFiatCurrencies(): List<Currency> = FiatCurrencyCatalog.currencies

        override fun findCurrency(code: String): Currency? = FiatCurrencyCatalog.findByCode(code)

        override suspend fun getQuote(
            fromCode: String,
            toCode: String,
            forceRefresh: Boolean
        ): Result<ExchangeQuote> {
            if (failWithOfflineNoCache) {
                return Result.failure(OfflineNoCacheException())
            }
            val rate = when ("$fromCode-$toCode") {
                "USD-BRL" -> BigDecimal("5.42")
                "BRL-USD" -> BigDecimal("0.1845018450")
                else -> BigDecimal("1.00")
            }
            return Result.success(
                ExchangeQuote(
                    fromCode = fromCode,
                    toCode = toCode,
                    rate = rate,
                    timestampMillis = 1_764_800_000_000L,
                    isFromCache = false
                )
            )
        }

        override suspend fun getCachedQuote(fromCode: String, toCode: String): ExchangeQuote? = null

        override suspend fun saveSelectedPair(fromCode: String, toCode: String) {
            prefs.value = prefs.value.copy(fromCurrencyCode = fromCode, toCurrencyCode = toCode)
        }

        override suspend fun saveLastInput(rawInput: String) {
            prefs.value = prefs.value.copy(lastRawInput = rawInput)
        }

        override suspend fun toggleFavorite(code: String) {
            val current = prefs.value.favoriteCodes
            prefs.value = prefs.value.copy(
                favoriteCodes = if (code in current) current - code else current + code
            )
        }

        override suspend fun recordRecentCurrency(code: String) = Unit

        override suspend fun setThemeMode(themeMode: ThemeMode) {
            prefs.value = prefs.value.copy(themeMode = themeMode)
        }
    }
}
