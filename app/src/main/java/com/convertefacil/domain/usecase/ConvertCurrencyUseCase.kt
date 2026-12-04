package com.convertefacil.domain.usecase

import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

/**
 * Performs exact currency conversion using [BigDecimal].
 */
class ConvertCurrencyUseCase @Inject constructor() {

    /**
     * Forward conversion: target = sourceAmount * rate.
     */
    fun convertForward(sourceAmount: BigDecimal, rate: BigDecimal): BigDecimal {
        if (sourceAmount <= BigDecimal.ZERO || rate <= BigDecimal.ZERO) {
            return BigDecimal.ZERO.setScale(FINAL_DISPLAY_SCALE, RoundingMode.HALF_UP)
        }
        return sourceAmount
            .multiply(rate)
            .setScale(FINAL_DISPLAY_SCALE, RoundingMode.HALF_UP)
    }

    /**
     * Reverse conversion when editing the target field: source = targetAmount / rate.
     */
    fun convertReverse(targetAmount: BigDecimal, rate: BigDecimal): BigDecimal {
        if (targetAmount <= BigDecimal.ZERO || rate <= BigDecimal.ZERO) {
            return BigDecimal.ZERO.setScale(FINAL_DISPLAY_SCALE, RoundingMode.HALF_UP)
        }
        return targetAmount
            .divide(rate, INTERMEDIATE_SCALE, RoundingMode.HALF_UP)
            .setScale(FINAL_DISPLAY_SCALE, RoundingMode.HALF_UP)
    }

    companion object {
        private const val FINAL_DISPLAY_SCALE = 2
        private const val INTERMEDIATE_SCALE = 10
    }
}
