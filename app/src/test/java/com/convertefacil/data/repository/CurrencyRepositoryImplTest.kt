package com.convertefacil.data.repository

import com.convertefacil.core.network.NetworkClientFactory
import com.convertefacil.core.network.NetworkMonitor
import com.convertefacil.data.local.CachedQuoteEntry
import com.convertefacil.data.local.CurrencyPreferencesDataSource
import com.convertefacil.data.local.FiatCurrencyCatalog
import com.convertefacil.data.local.LocalStorageDataSource
import com.convertefacil.data.remote.AwesomeApiDataSource
import com.convertefacil.domain.model.ThemeMode
import com.convertefacil.domain.model.UserPreferences
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CurrencyRepositoryImplTest {

    @Test
    fun `fiat catalog strictly excludes crypto and non-fiat variants`() {
        val codes = FiatCurrencyCatalog.currencies.map { it.code }
        assertEquals(codes.size, codes.distinct().size)
        assertTrue(codes.size >= 140)
        assertTrue(FiatCurrencyCatalog.isFiatSupported("BRL"))
        assertTrue(FiatCurrencyCatalog.isFiatSupported("USD"))
        assertTrue(FiatCurrencyCatalog.isFiatSupported("EUR"))
        assertTrue(FiatCurrencyCatalog.isFiatSupported("AOA"))
        assertTrue(FiatCurrencyCatalog.isFiatSupported("MZN"))
        assertFalse(FiatCurrencyCatalog.isFiatSupported("BTC"))
        assertFalse(FiatCurrencyCatalog.isFiatSupported("ETH"))
        assertFalse(FiatCurrencyCatalog.isFiatSupported("XAU"))
        assertFalse(FiatCurrencyCatalog.isFiatSupported("BRLT"))
        assertFalse(FiatCurrencyCatalog.isFiatSupported("BRLPTAX"))
    }

    @Test
    fun `getQuote fetches direct pair from AwesomeAPI and caches it`() = runTest {
        val engine = MockEngine { request ->
            assertTrue(request.url.encodedPath.endsWith("/json/last/USD-BRL"))
            respond(
                content = """
                    {
                      "USDBRL": {
                        "code": "USD",
                        "codein": "BRL",
                        "name": "Dólar Americano/Real Brasileiro",
                        "bid": "5.4500",
                        "timestamp": "1764800000"
                      }
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        val local = FakeLocalStorageDataSource()
        val repo = CurrencyRepositoryImpl(
            remoteDataSource = AwesomeApiDataSource(NetworkClientFactory.create(engine)),
            localStorage = local,
            networkMonitor = FakeNetworkMonitor(online = true),
            timeProvider = FakeTimeProvider(1_000_000L)
        )

        val result = repo.getQuote("USD", "BRL", forceRefresh = true)
        assertTrue(result.isSuccess)
        val quote = result.getOrThrow()
        assertEquals(BigDecimal("5.4500"), quote.rate)
        assertFalse(quote.isFromCache)
        assertTrue(local.getCachedQuotes().containsKey("USD-BRL"))
    }

    @Test
    fun `getQuote calculates cross-rate via BRL pivot when direct pair fails`() = runTest {
        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            when {
                path.endsWith("/json/last/ARS-CLP") -> respond(
                    content = """{"status":404,"code":"CoinNotExists","message":"moeda nao encontrada"}""",
                    status = HttpStatusCode.NotFound,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                path.endsWith("/json/last/ARS-BRL,CLP-BRL") -> respond(
                    content = """
                        {
                          "ARSBRL": {"code": "ARS", "codein": "BRL", "bid": "0.0055"},
                          "CLPBRL": {"code": "CLP", "codein": "BRL", "bid": "0.0055"}
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                else -> error("Unexpected request: $path")
            }
        }
        val repo = CurrencyRepositoryImpl(
            remoteDataSource = AwesomeApiDataSource(NetworkClientFactory.create(engine)),
            localStorage = FakeLocalStorageDataSource(),
            networkMonitor = FakeNetworkMonitor(online = true),
            timeProvider = FakeTimeProvider(2_000_000L)
        )

        val result = repo.getQuote("ARS", "CLP", forceRefresh = true)
        assertTrue(result.isSuccess)
        assertEquals(0, result.getOrThrow().rate.compareTo(BigDecimal.ONE))
    }

    @Test
    fun `getQuote returns cached fallback when offline`() = runTest {
        val engine = MockEngine { error("Should not call network when offline") }
        val local = FakeLocalStorageDataSource().apply {
            upsertCachedQuotes(
                listOf(
                    CachedQuoteEntry("USD", "BRL", "5.35", fetchedAtMillis = 500_000L)
                )
            )
        }
        val repo = CurrencyRepositoryImpl(
            remoteDataSource = AwesomeApiDataSource(NetworkClientFactory.create(engine)),
            localStorage = local,
            networkMonitor = FakeNetworkMonitor(online = false),
            timeProvider = FakeTimeProvider(1_000_000L)
        )

        val result = repo.getQuote("USD", "BRL")
        assertTrue(result.isSuccess)
        val quote = result.getOrThrow()
        assertTrue(quote.isFromCache)
        assertEquals(BigDecimal("5.35"), quote.rate)
    }

    @Test
    fun `getQuote returns OfflineNoCacheException when offline without cache`() = runTest {
        val engine = MockEngine { error("Should not call network") }
        val repo = CurrencyRepositoryImpl(
            remoteDataSource = AwesomeApiDataSource(NetworkClientFactory.create(engine)),
            localStorage = FakeLocalStorageDataSource(),
            networkMonitor = FakeNetworkMonitor(online = false),
            timeProvider = FakeTimeProvider(1_000_000L)
        )

        val result = repo.getQuote("USD", "BRL")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is OfflineNoCacheException)
    }

    @Test
    fun `getQuote returns same currency rate of 1 without network call`() = runTest {
        val engine = MockEngine { error("Should not call network for identical currency") }
        val repo = CurrencyRepositoryImpl(
            remoteDataSource = AwesomeApiDataSource(NetworkClientFactory.create(engine)),
            localStorage = FakeLocalStorageDataSource(),
            networkMonitor = FakeNetworkMonitor(online = true),
            timeProvider = FakeTimeProvider(1_000_000L)
        )

        val result = repo.getQuote("BRL", "BRL")
        assertTrue(result.isSuccess)
        assertEquals(BigDecimal.ONE, result.getOrThrow().rate)
    }

    private class FakeTimeProvider(var current: Long) : TimeProvider {
        override fun nowMillis(): Long = current
    }

    private class FakeNetworkMonitor(online: Boolean) : NetworkMonitor {
        private val flow = MutableStateFlow(online)
        override fun isOnline(): Boolean = flow.value
        override val isOnlineFlow: Flow<Boolean> = flow
    }

    private class FakeLocalStorageDataSource : LocalStorageDataSource {
        private val prefs = MutableStateFlow(UserPreferences())
        private val quotes = mutableMapOf<String, CachedQuoteEntry>()

        override val preferencesFlow: Flow<UserPreferences> = prefs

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

        override suspend fun recordRecentCurrency(code: String) {
            val updated = (listOf(code) + prefs.value.recentCodes.filterNot { it == code }).take(6)
            prefs.value = prefs.value.copy(recentCodes = updated)
        }

        override suspend fun setThemeMode(themeMode: ThemeMode) {
            prefs.value = prefs.value.copy(themeMode = themeMode)
        }

        override suspend fun getCachedQuotes(): Map<String, CachedQuoteEntry> = quotes.toMap()

        override suspend fun upsertCachedQuotes(entries: List<CachedQuoteEntry>) {
            entries.forEach { entry ->
                quotes[CurrencyPreferencesDataSource.pairKey(entry.fromCode, entry.toCode)] = entry
            }
        }
    }
}
