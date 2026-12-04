package com.convertefacil.data.remote

import com.convertefacil.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import javax.inject.Inject
import javax.inject.Singleton

interface AwesomeApiRemoteDataSource {
    suspend fun fetchLastQuotes(pairs: List<String>): Map<String, AwesomeQuoteDto>
}

@Singleton
class AwesomeApiDataSource @Inject constructor(
    private val httpClient: HttpClient
) : AwesomeApiRemoteDataSource {

    override suspend fun fetchLastQuotes(pairs: List<String>): Map<String, AwesomeQuoteDto> {
        require(pairs.isNotEmpty()) { "At least one currency pair is required" }
        val joinedPairs = pairs.distinct().joinToString(",")
        return httpClient.get("$BASE_URL/json/last/$joinedPairs") {
            val token = BuildConfig.AWESOME_API_TOKEN.trim()
            if (token.isNotEmpty()) {
                header(HEADER_API_KEY, token)
            }
        }.body()
    }

    companion object {
        const val BASE_URL = "https://economia.awesomeapi.com.br"
        const val HEADER_API_KEY = "x-api-key"
    }
}
