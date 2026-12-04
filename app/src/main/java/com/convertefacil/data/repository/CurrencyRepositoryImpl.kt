package com.convertefacil.data.repository

import com.convertefacil.core.network.NetworkMonitor
import com.convertefacil.data.local.CachedQuoteEntry
import com.convertefacil.data.local.CurrencyPreferencesDataSource
import com.convertefacil.data.local.FiatCurrencyCatalog
import com.convertefacil.data.local.LocalStorageDataSource
import com.convertefacil.data.remote.AwesomeApiRemoteDataSource
import com.convertefacil.data.remote.AwesomeQuoteDto
import com.convertefacil.domain.model.Currency
import com.convertefacil.domain.model.ExchangeQuote
import com.convertefacil.domain.model.ThemeMode
import com.convertefacil.domain.model.UserPreferences
import com.convertefacil.domain.repository.CurrencyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject
import javax.inject.Singleton

class OfflineNoCacheException : Exception("No internet connection and no cached quote available")

@Singleton
class CurrencyRepositoryImpl @Inject constructor(
    private val remoteDataSource: AwesomeApiRemoteDataSource,
    private val localStorage: LocalStorageDataSource,
    private val networkMonitor: NetworkMonitor,
    private val timeProvider: TimeProvider
) : CurrencyRepository {

    override val preferencesFlow: Flow<UserPreferences> = localStorage.preferencesFlow

    override fun getSupportedFiatCurrencies(): List<Currency> = FiatCurrencyCatalog.currencies

    override fun findCurrency(code: String): Currency? = FiatCurrencyCatalog.findByCode(code)

    override suspend fun getCachedQuote(fromCode: String, toCode: String): ExchangeQuote? {
        val from = fromCode.uppercase()
        val to = toCode.uppercase()
        if (!FiatCurrencyCatalog.isFiatSupported(from) || !FiatCurrencyCatalog.isFiatSupported(to)) {
            return null
        }
        if (from == to) {
            return ExchangeQuote(
                fromCode = from,
                toCode = to,
                rate = BigDecimal.ONE,
                timestampMillis = timeProvider.nowMillis(),
                isFromCache = true
            )
        }
        val cache = localStorage.getCachedQuotes()
        return resolveFromCache(from, to, cache)?.copy(isFromCache = true)
    }

    override suspend fun getQuote(
        fromCode: String,
        toCode: String,
        forceRefresh: Boolean
    ): Result<ExchangeQuote> {
        val from = fromCode.uppercase()
        val to = toCode.uppercase()

        if (!FiatCurrencyCatalog.isFiatSupported(from) || !FiatCurrencyCatalog.isFiatSupported(to)) {
            return Result.failure(IllegalArgumentException("Unsupported currency pair: $from-$to"))
        }

        val now = timeProvider.nowMillis()
        if (from == to) {
            return Result.success(
                ExchangeQuote(
                    fromCode = from,
                    toCode = to,
                    rate = BigDecimal.ONE,
                    timestampMillis = now,
                    isFromCache = false
                )
            )
        }

        val cache = localStorage.getCachedQuotes()
        val cachedQuote = resolveFromCache(from, to, cache)

        if (!forceRefresh && cachedQuote != null && (now - cachedQuote.timestampMillis) < CACHE_TTL_MILLIS) {
            return Result.success(cachedQuote.copy(isFromCache = false))
        }

        if (!networkMonitor.isOnline()) {
            return if (cachedQuote != null) {
                Result.success(cachedQuote.copy(isFromCache = true))
            } else {
                Result.failure(OfflineNoCacheException())
            }
        }

        return try {
            val freshQuote = fetchFromRemoteWithPivot(from, to, now)
            Result.success(freshQuote)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (cachedQuote != null) {
                Result.success(cachedQuote.copy(isFromCache = true))
            } else {
                Result.failure(e)
            }
        }
    }

    private suspend fun fetchFromRemoteWithPivot(
        from: String,
        to: String,
        now: Long
    ): ExchangeQuote {
        // 1. Try direct pair first
        val directResult = runCatchingExceptCancellation {
            remoteDataSource.fetchLastQuotes(listOf("$from-$to"))
        }
        val directDto = directResult.getOrNull()?.let { findDtoForPair(it, from, to) }
        val directRate = directDto?.bid?.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
        if (directRate != null) {
            localStorage.upsertCachedQuotes(
                listOf(
                    CachedQuoteEntry(
                        fromCode = from,
                        toCode = to,
                        rate = directRate.toPlainString(),
                        fetchedAtMillis = now
                    )
                )
            )
            return ExchangeQuote(
                fromCode = from,
                toCode = to,
                rate = directRate,
                timestampMillis = now,
                isFromCache = false
            )
        }

        // 2. If source is BRL, invert TO-BRL
        if (from == PIVOT_BRL) {
            val inverseResponse = remoteDataSource.fetchLastQuotes(listOf("$to-$PIVOT_BRL"))
            val toBrlDto = findDtoForPair(inverseResponse, to, PIVOT_BRL)
            val toBrlRate = toBrlDto?.bid?.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
                ?: throw IllegalStateException("Missing quote for $to-$PIVOT_BRL")
            val invertedRate = BigDecimal.ONE.divide(toBrlRate, INTERMEDIATE_SCALE, RoundingMode.HALF_UP)

            localStorage.upsertCachedQuotes(
                listOf(
                    CachedQuoteEntry(to, PIVOT_BRL, toBrlRate.toPlainString(), now),
                    CachedQuoteEntry(from, to, invertedRate.toPlainString(), now)
                )
            )
            return ExchangeQuote(from, to, invertedRate, now, isFromCache = false)
        }

        // 3. Cross-rate via BRL pivot (or USD fallback pivot)
        val crossViaBrl = if (to != PIVOT_BRL) {
            runCatchingExceptCancellation {
                fetchCrossRateViaPivot(from, to, PIVOT_BRL, now)
            }.getOrNull()
        } else {
            null
        }
        if (crossViaBrl != null) return crossViaBrl

        if (from != PIVOT_USD && to != PIVOT_USD) {
            val crossViaUsd = runCatchingExceptCancellation {
                fetchCrossRateViaPivot(from, to, PIVOT_USD, now)
            }.getOrNull()
            if (crossViaUsd != null) return crossViaUsd
        }

        throw directResult.exceptionOrNull()
            ?: IllegalStateException("Unable to fetch quote for $from-$to")
    }

    private suspend fun fetchCrossRateViaPivot(
        from: String,
        to: String,
        pivot: String,
        now: Long
    ): ExchangeQuote {
        val response = remoteDataSource.fetchLastQuotes(listOf("$from-$pivot", "$to-$pivot"))
        val fromPivot = findDtoForPair(response, from, pivot)
            ?.bid?.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
            ?: throw IllegalStateException("Missing pivot quote $from-$pivot")
        val toPivot = findDtoForPair(response, to, pivot)
            ?.bid?.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
            ?: throw IllegalStateException("Missing pivot quote $to-$pivot")

        val crossRate = fromPivot.divide(toPivot, INTERMEDIATE_SCALE, RoundingMode.HALF_UP)
        localStorage.upsertCachedQuotes(
            listOf(
                CachedQuoteEntry(from, pivot, fromPivot.toPlainString(), now),
                CachedQuoteEntry(to, pivot, toPivot.toPlainString(), now),
                CachedQuoteEntry(from, to, crossRate.toPlainString(), now)
            )
        )
        return ExchangeQuote(from, to, crossRate, now, isFromCache = false)
    }

    private fun resolveFromCache(
        from: String,
        to: String,
        cache: Map<String, CachedQuoteEntry>
    ): ExchangeQuote? {
        // Direct match
        val directKey = CurrencyPreferencesDataSource.pairKey(from, to)
        cache[directKey]?.let { entry ->
            val rate = entry.rate.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
            if (rate != null) {
                return ExchangeQuote(from, to, rate, entry.fetchedAtMillis, isFromCache = true)
            }
        }

        // Inverse match
        val inverseKey = CurrencyPreferencesDataSource.pairKey(to, from)
        cache[inverseKey]?.let { entry ->
            val rate = entry.rate.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
            if (rate != null) {
                val inverted = BigDecimal.ONE.divide(rate, INTERMEDIATE_SCALE, RoundingMode.HALF_UP)
                return ExchangeQuote(from, to, inverted, entry.fetchedAtMillis, isFromCache = true)
            }
        }

        // Cross-rate via BRL or USD in cache
        for (pivot in listOf(PIVOT_BRL, PIVOT_USD)) {
            if (from == pivot || to == pivot) continue
            val fromPivot = resolveSinglePivotRateFromCache(from, pivot, cache) ?: continue
            val toPivot = resolveSinglePivotRateFromCache(to, pivot, cache) ?: continue
            val cross = fromPivot.first.divide(toPivot.first, INTERMEDIATE_SCALE, RoundingMode.HALF_UP)
            val oldestTimestamp = minOf(fromPivot.second, toPivot.second)
            return ExchangeQuote(from, to, cross, oldestTimestamp, isFromCache = true)
        }

        return null
    }

    private fun resolveSinglePivotRateFromCache(
        currency: String,
        pivot: String,
        cache: Map<String, CachedQuoteEntry>
    ): Pair<BigDecimal, Long>? {
        val direct = cache[CurrencyPreferencesDataSource.pairKey(currency, pivot)]
        if (direct != null) {
            val rate = direct.rate.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
            if (rate != null) return rate to direct.fetchedAtMillis
        }
        val inverse = cache[CurrencyPreferencesDataSource.pairKey(pivot, currency)]
        if (inverse != null) {
            val rate = inverse.rate.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
            if (rate != null) {
                return BigDecimal.ONE.divide(rate, INTERMEDIATE_SCALE, RoundingMode.HALF_UP) to inverse.fetchedAtMillis
            }
        }
        return null
    }

    private fun findDtoForPair(
        map: Map<String, AwesomeQuoteDto>,
        from: String,
        to: String
    ): AwesomeQuoteDto? {
        return map["$from$to"] ?: map.values.firstOrNull {
            it.code.equals(from, ignoreCase = true) && it.codein.equals(to, ignoreCase = true)
        }
    }

    private inline fun <T> runCatchingExceptCancellation(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    override suspend fun saveSelectedPair(fromCode: String, toCode: String) {
        localStorage.saveSelectedPair(fromCode.uppercase(), toCode.uppercase())
    }

    override suspend fun saveLastInput(rawInput: String) {
        localStorage.saveLastInput(rawInput)
    }

    override suspend fun toggleFavorite(code: String) {
        localStorage.toggleFavorite(code.uppercase())
    }

    override suspend fun recordRecentCurrency(code: String) {
        localStorage.recordRecentCurrency(code.uppercase())
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        localStorage.setThemeMode(themeMode)
    }

    companion object {
        const val CACHE_TTL_MILLIS = 60_000L
        private const val INTERMEDIATE_SCALE = 10
        private const val PIVOT_BRL = "BRL"
        private const val PIVOT_USD = "USD"
    }
}

interface TimeProvider {
    fun nowMillis(): Long
}

@Singleton
class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
