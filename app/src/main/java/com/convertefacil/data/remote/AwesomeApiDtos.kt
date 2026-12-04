package com.convertefacil.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AwesomeQuoteDto(
    @SerialName("code") val code: String,
    @SerialName("codein") val codein: String,
    @SerialName("name") val name: String = "",
    @SerialName("high") val high: String = "",
    @SerialName("low") val low: String = "",
    @SerialName("bid") val bid: String,
    @SerialName("ask") val ask: String = "",
    @SerialName("timestamp") val timestamp: String = "0",
    @SerialName("create_date") val createDate: String = ""
)
