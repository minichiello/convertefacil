package com.convertefacil.core.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formatting and parsing utilities strictly adhering to Brazilian Portuguese (pt-BR)
 * numeric and date conventions using [BigDecimal].
 */
object BigDecimalFormatters {

    private val ptBrLocale: Locale = Locale.forLanguageTag("pt-BR")
    private val ptBrSymbols: DecimalFormatSymbols = DecimalFormatSymbols(ptBrLocale).apply {
        decimalSeparator = ','
        groupingSeparator = '.'
    }

    private val timeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", ptBrLocale)

    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm", ptBrLocale)

    /**
     * Parses a canonical raw input string (using '.' as decimal separator) into a [BigDecimal].
     * Returns [BigDecimal.ZERO] for blank or incomplete values.
     */
    fun parseRawInput(rawInput: String): BigDecimal {
        val sanitized = rawInput.trim().trimEnd('.')
        if (sanitized.isEmpty()) return BigDecimal.ZERO
        return sanitized.toBigDecimalOrNull() ?: BigDecimal.ZERO
    }

    /**
     * Formats an active canonical input string (e.g. "1234.5" or "1000.") into pt-BR display
     * ("1.234,5" or "1.000,") without truncating in-progress decimal digits.
     */
    fun formatPtBrInput(rawInput: String): String {
        if (rawInput.isBlank()) return "0"

        val hasDot = rawInput.contains('.')
        val parts = rawInput.split('.', limit = 2)
        val integerDigits = parts[0].ifEmpty { "0" }
        val decimalDigits = if (parts.size > 1) parts[1] else ""

        val groupedInteger = groupIntegerDigitsPtBr(integerDigits)
        return if (hasDot) {
            "$groupedInteger,$decimalDigits"
        } else {
            groupedInteger
        }
    }

    /**
     * Formats a final monetary [BigDecimal] amount in pt-BR with [decimals] decimal places.
     */
    fun formatPtBrAmount(amount: BigDecimal, decimals: Int = 2): String {
        val rounded = amount.setScale(decimals, RoundingMode.HALF_UP)
        val formatter = DecimalFormat().apply {
            decimalFormatSymbols = ptBrSymbols
            isGroupingUsed = true
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        return formatter.format(rounded)
    }

    /**
     * Formats a unit exchange rate in pt-BR with 2 to 4 decimal places depending on magnitude.
     */
    fun formatPtBrRate(rate: BigDecimal): String {
        val absRate = rate.abs()
        val maxFractionDigits = when {
            absRate == BigDecimal.ZERO -> 2
            absRate < BigDecimal("0.01") -> 6
            else -> 4
        }
        val rounded = rate.setScale(maxFractionDigits, RoundingMode.HALF_UP)
        val formatter = DecimalFormat().apply {
            decimalFormatSymbols = ptBrSymbols
            isGroupingUsed = true
            minimumFractionDigits = 2
            maximumFractionDigits = maxFractionDigits
        }
        return formatter.format(rounded)
    }

    /**
     * Converts a formatted [BigDecimal] back into a canonical raw input string (up to 2 decimals,
     * trailing zeros trimmed if exact integer) for smooth bidirectional editing.
     */
    fun toCanonicalInput(amount: BigDecimal): String {
        if (amount.compareTo(BigDecimal.ZERO) == 0) return "0"
        val scaled = amount.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        val plain = if (scaled.scale() < 0) {
            scaled.setScale(0, RoundingMode.UNNECESSARY).toPlainString()
        } else {
            scaled.toPlainString()
        }
        return plain
    }

    /**
     * Extracts a clean canonical numeric string from arbitrary clipboard text
     * (supports "1.234,56", "1,234.56", "R$ 500,90", etc.).
     */
    fun parseClipboardAmount(clipboardText: String): String? {
        val cleaned = clipboardText.replace(Regex("[^0-9.,]"), "")
        if (cleaned.isEmpty()) return null

        val lastComma = cleaned.lastIndexOf(',')
        val lastDot = cleaned.lastIndexOf('.')

        val normalized = when {
            lastComma != -1 && lastDot != -1 -> {
                if (lastComma > lastDot) {
                    // pt-BR: 1.234,56
                    cleaned.replace(".", "").replace(",", ".")
                } else {
                    // en-US: 1,234.56
                    cleaned.replace(",", "")
                }
            }
            lastComma != -1 -> {
                // Assume comma is decimal separator unless strictly 3 digits after single comma?
                // In Brazil, comma is overwhelmingly decimal separator.
                val afterComma = cleaned.substring(lastComma + 1)
                if (cleaned.count { it == ',' } > 1) {
                    cleaned.replace(",", "")
                } else if (afterComma.length == 3 && cleaned.substring(0, lastComma).isNotEmpty() && cleaned.length > 4) {
                    cleaned.replace(",", "")
                } else {
                    cleaned.replace(",", ".")
                }
            }
            lastDot != -1 -> {
                if (cleaned.count { it == '.' } > 1) {
                    cleaned.replace(".", "")
                } else {
                    val afterDot = cleaned.substring(lastDot + 1)
                    if (afterDot.length == 3 && cleaned.substring(0, lastDot).isNotEmpty()) {
                        // In pt-BR "1.000" is thousand; still keep safe heuristic
                        cleaned.replace(".", "")
                    } else {
                        cleaned
                    }
                }
            }
            else -> cleaned
        }

        val decimal = normalized.toBigDecimalOrNull() ?: return null
        if (decimal < BigDecimal.ZERO) return null
        return toCanonicalInput(decimal)
    }

    fun formatEpochToPtBrTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(zoneId)
            .format(timeFormatter)
    }

    fun formatEpochToPtBrDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(zoneId)
            .format(dateTimeFormatter)
    }

    private fun groupIntegerDigitsPtBr(digits: String): String {
        val clean = digits.trimStart('0').ifEmpty { "0" }
        val sb = StringBuilder()
        var count = 0
        for (i in clean.length - 1 downTo 0) {
            sb.append(clean[i])
            count++
            if (count % 3 == 0 && i != 0) {
                sb.append('.')
            }
        }
        return sb.reverse().toString()
    }
}
