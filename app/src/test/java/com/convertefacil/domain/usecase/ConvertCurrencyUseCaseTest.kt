package com.convertefacil.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ConvertCurrencyUseCaseTest {

    private val useCase = ConvertCurrencyUseCase()

    @Test
    fun `convertForward calculates exact BigDecimal value with HALF_UP rounding`() {
        val result = useCase.convertForward(
            sourceAmount = BigDecimal("100.50"),
            rate = BigDecimal("5.4321")
        )
        assertEquals(BigDecimal("545.93"), result)
    }

    @Test
    fun `convertForward handles zero and negative amounts safely`() {
        assertEquals(BigDecimal("0.00"), useCase.convertForward(BigDecimal.ZERO, BigDecimal("5.50")))
        assertEquals(BigDecimal("0.00"), useCase.convertForward(BigDecimal("-10"), BigDecimal("5.50")))
    }

    @Test
    fun `convertForward handles invalid zero rate safely`() {
        assertEquals(BigDecimal("0.00"), useCase.convertForward(BigDecimal("100"), BigDecimal.ZERO))
    }

    @Test
    fun `convertForward handles high precision large values without Double loss`() {
        val result = useCase.convertForward(
            sourceAmount = BigDecimal("999999999.99"),
            rate = BigDecimal("5.1234")
        )
        assertEquals(BigDecimal("5123399999.95"), result)
    }

    @Test
    fun `convertReverse calculates inverse conversion accurately`() {
        val result = useCase.convertReverse(
            targetAmount = BigDecimal("542.00"),
            rate = BigDecimal("5.42")
        )
        assertEquals(BigDecimal("100.00"), result)
    }

    @Test
    fun `convertReverse returns zero when rate is zero`() {
        assertEquals(BigDecimal("0.00"), useCase.convertReverse(BigDecimal("100"), BigDecimal.ZERO))
    }
}
