package com.convertefacil.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class BigDecimalFormattersTest {

    @Test
    fun `formatPtBrInput formats integer grouping and preserves trailing comma`() {
        assertEquals("0", BigDecimalFormatters.formatPtBrInput("0"))
        assertEquals("1.234", BigDecimalFormatters.formatPtBrInput("1234"))
        assertEquals("1.234,", BigDecimalFormatters.formatPtBrInput("1234."))
        assertEquals("1.234,5", BigDecimalFormatters.formatPtBrInput("1234.5"))
        assertEquals("1.234,50", BigDecimalFormatters.formatPtBrInput("1234.50"))
    }

    @Test
    fun `formatPtBrAmount uses Brazilian thousand and decimal separators`() {
        assertEquals("5.432,10", BigDecimalFormatters.formatPtBrAmount(BigDecimal("5432.1")))
        assertEquals("0,00", BigDecimalFormatters.formatPtBrAmount(BigDecimal.ZERO))
    }

    @Test
    fun `formatPtBrRate formats unit rates with appropriate decimal precision`() {
        assertEquals("5,4215", BigDecimalFormatters.formatPtBrRate(BigDecimal("5.4215")))
        assertEquals("0,0365", BigDecimalFormatters.formatPtBrRate(BigDecimal("0.0365")))
        assertEquals("1,00", BigDecimalFormatters.formatPtBrRate(BigDecimal.ONE))
    }

    @Test
    fun `parseClipboardAmount parses pt-BR and en-US formatted values`() {
        assertEquals("1234.56", BigDecimalFormatters.parseClipboardAmount("R$ 1.234,56"))
        assertEquals("1234.56", BigDecimalFormatters.parseClipboardAmount("$1,234.56"))
        assertEquals("500.9", BigDecimalFormatters.parseClipboardAmount("500,90"))
        assertEquals("1000", BigDecimalFormatters.parseClipboardAmount("1.000"))
        assertNull(BigDecimalFormatters.parseClipboardAmount("sem numeros"))
    }
}
