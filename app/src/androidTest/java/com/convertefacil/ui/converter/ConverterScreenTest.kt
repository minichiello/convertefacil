package com.convertefacil.ui.converter

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.convertefacil.core.designsystem.ConverteFacilTheme
import com.convertefacil.data.local.FiatCurrencyCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class ConverterScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun converterScreen_keypadAndSwapAndPickerFlow_worksProperly() {
        var swapped = false
        val typedDigits = mutableListOf<Char>()

        composeTestRule.setContent {
            var uiState by remember {
                mutableStateOf(
                    ConverterUiState(
                        sourceDisplayText = "100",
                        targetDisplayText = "542,00",
                        currentRate = BigDecimal("5.42"),
                        formattedUnitRate = "5,42",
                        quoteTimestampMillis = 1_764_800_000_000L,
                        isInitialLoading = false
                    )
                )
            }

            ConverteFacilTheme(dynamicColor = false) {
                ConverterScreenContent(
                    state = uiState,
                    snackbarHostState = remember { SnackbarHostState() },
                    onRefreshClick = {},
                    onOpenThemeDialog = {},
                    onDismissThemeDialog = {},
                    onThemeSelected = {},
                    onActiveFieldChanged = {},
                    onOpenCurrencyPicker = { target ->
                        uiState = uiState.copy(pickerTarget = target, searchQuery = "")
                    },
                    onDismissCurrencyPicker = {
                        uiState = uiState.copy(pickerTarget = CurrencyPickerTarget.NONE)
                    },
                    onSearchQueryChanged = { query ->
                        uiState = uiState.copy(searchQuery = query)
                    },
                    onCurrencySelected = { code ->
                        val picked = FiatCurrencyCatalog.findByCode(code)!!
                        uiState = uiState.copy(
                            toCurrency = picked,
                            pickerTarget = CurrencyPickerTarget.NONE
                        )
                    },
                    onToggleFavorite = {},
                    onSwapClick = {
                        swapped = true
                        uiState = uiState.copy(
                            fromCurrency = uiState.toCurrency,
                            toCurrency = uiState.fromCurrency
                        )
                    },
                    onCopyClick = {},
                    onDigitClick = { digit -> typedDigits.add(digit) },
                    onDecimalClick = {},
                    onBackspaceClick = {},
                    onClearClick = {},
                    onPasteClick = {}
                )
            }
        }

        // Verify initial values displayed
        composeTestRule.onNodeWithText("100").assertIsDisplayed()
        composeTestRule.onNodeWithText("542,00").assertIsDisplayed()

        // Tap keypad digit '5'
        composeTestRule.onNodeWithText("5").performClick()
        assertEquals(listOf('5'), typedDigits)

        // Tap Swap button
        composeTestRule.onNodeWithContentDescription("Inverter moedas de origem e destino")
            .performClick()
        assertTrue(swapped)

        // Open currency picker from destination card and search Euro
        composeTestRule.onNodeWithContentDescription("Selecionar moeda de destino: Dólar Americano")
            .performClick()
        composeTestRule.onNodeWithText("Selecionar moeda").assertIsDisplayed()
        composeTestRule.onNodeWithText("Buscar moeda, código ou país")
            .performTextInput("Euro")
        composeTestRule.onNodeWithText("EUR").assertIsDisplayed()
        composeTestRule.onNodeWithText("EUR").performClick()
        composeTestRule.onNodeWithText("Euro").assertIsDisplayed()
    }
}
