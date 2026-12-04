package com.convertefacil.ui.converter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.convertefacil.core.network.NetworkMonitor
import com.convertefacil.core.util.BigDecimalFormatters
import com.convertefacil.data.repository.OfflineNoCacheException
import com.convertefacil.domain.model.ThemeMode
import com.convertefacil.domain.repository.CurrencyRepository
import com.convertefacil.domain.usecase.ConvertCurrencyUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

@HiltViewModel
class ConverterViewModel @Inject constructor(
    private val repository: CurrencyRepository,
    private val convertCurrencyUseCase: ConvertCurrencyUseCase,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConverterUiState())
    val uiState: StateFlow<ConverterUiState> = _uiState.asStateFlow()

    private var quoteJob: Job? = null
    private var persistInputJob: Job? = null
    private var copiedResetJob: Job? = null

    init {
        initializeState()
    }

    private fun initializeState() {
        viewModelScope.launch {
            val prefs = repository.preferencesFlow.first()
            val fromCurrency = repository.findCurrency(prefs.fromCurrencyCode)
                ?: repository.getSupportedFiatCurrencies().first()
            val toCurrency = repository.findCurrency(prefs.toCurrencyCode)
                ?: repository.getSupportedFiatCurrencies()[1]
            val initialOnline = networkMonitor.isOnline()

            _uiState.update { state ->
                recalculateAmounts(
                    state.copy(
                        fromCurrency = fromCurrency,
                        toCurrency = toCurrency,
                        sourceRawInput = prefs.lastRawInput,
                        favoriteCodes = prefs.favoriteCodes,
                        recentCodes = prefs.recentCodes,
                        themeMode = prefs.themeMode,
                        isOnline = initialOnline,
                        isInitialLoading = true
                    )
                )
            }

            // Load cached quote synchronously if available for instant display
            val cached = repository.getCachedQuote(fromCurrency.code, toCurrency.code)
            if (cached != null) {
                _uiState.update { state ->
                    recalculateAmounts(
                        state.copy(
                            currentRate = cached.rate,
                            formattedUnitRate = BigDecimalFormatters.formatPtBrRate(cached.rate),
                            quoteTimestampMillis = cached.timestampMillis,
                            isOfflineFallback = !initialOnline,
                            isInitialLoading = false,
                            hasOfflineNoCacheError = false
                        )
                    )
                }
            }

            fetchQuote(forceRefresh = false)

            // Observe subsequent preference updates (favorites, recents, theme)
            launch {
                repository.preferencesFlow.drop(1).collect { updatedPrefs ->
                    _uiState.update { state ->
                        state.copy(
                            favoriteCodes = updatedPrefs.favoriteCodes,
                            recentCodes = updatedPrefs.recentCodes,
                            themeMode = updatedPrefs.themeMode
                        )
                    }
                }
            }

            // Observe connectivity changes to auto-recover when connection returns
            launch {
                networkMonitor.isOnlineFlow.drop(1).collect { online ->
                    val current = _uiState.value
                    _uiState.update { it.copy(isOnline = online) }
                    if (online && (current.isOfflineFallback || current.hasOfflineNoCacheError || current.hasTransientError)) {
                        fetchQuote(forceRefresh = true)
                    }
                }
            }
        }
    }

    fun onRefresh() {
        fetchQuote(forceRefresh = true)
    }

    fun onActiveFieldChanged(field: ActiveInputField) {
        val current = _uiState.value
        if (current.activeField == field) return

        val rate = current.currentRate
        val updatedState = if (field == ActiveInputField.TARGET) {
            val converted = if (rate != null) {
                val sourceVal = BigDecimalFormatters.parseRawInput(current.sourceRawInput)
                convertCurrencyUseCase.convertForward(sourceVal, rate)
            } else {
                BigDecimal.ZERO
            }
            current.copy(
                activeField = ActiveInputField.TARGET,
                targetRawInput = BigDecimalFormatters.toCanonicalInput(converted)
            )
        } else {
            val sourceConverted = if (rate != null) {
                val targetVal = BigDecimalFormatters.parseRawInput(current.targetRawInput)
                convertCurrencyUseCase.convertReverse(targetVal, rate)
            } else {
                BigDecimal.ZERO
            }
            current.copy(
                activeField = ActiveInputField.SOURCE,
                sourceRawInput = BigDecimalFormatters.toCanonicalInput(sourceConverted)
            )
        }

        _uiState.value = recalculateAmounts(updatedState)
    }

    fun onDigitPressed(digit: Char) {
        if (digit !in '0'..'9') return
        updateActiveRawInput { currentRaw ->
            appendDigits(currentRaw, digit.toString())
        }
    }

    fun onDoubleZeroPressed() {
        updateActiveRawInput { currentRaw ->
            appendDigits(currentRaw, "00")
        }
    }

    fun onDecimalSeparatorPressed() {
        updateActiveRawInput { currentRaw ->
            if (currentRaw.contains('.')) {
                currentRaw
            } else if (currentRaw.isEmpty()) {
                "0."
            } else {
                "$currentRaw."
            }
        }
    }

    fun onBackspacePressed() {
        updateActiveRawInput { currentRaw ->
            if (currentRaw.length <= 1) {
                "0"
            } else {
                currentRaw.dropLast(1).ifEmpty { "0" }
            }
        }
    }

    fun onClearPressed() {
        updateActiveRawInput { "0" }
    }

    fun onPasteAmount(clipboardText: String): Boolean {
        val parsed = BigDecimalFormatters.parseClipboardAmount(clipboardText) ?: return false
        updateActiveRawInput { parsed }
        return true
    }

    fun onSwapCurrencies() {
        val current = _uiState.value
        val newFrom = current.toCurrency
        val newTo = current.fromCurrency

        val nextSourceRaw = if (current.activeField == ActiveInputField.TARGET) {
            current.targetRawInput
        } else {
            current.sourceRawInput
        }

        _uiState.update { state ->
            recalculateAmounts(
                state.copy(
                    fromCurrency = newFrom,
                    toCurrency = newTo,
                    activeField = ActiveInputField.SOURCE,
                    sourceRawInput = nextSourceRaw,
                    currentRate = null,
                    formattedUnitRate = null
                )
            )
        }

        viewModelScope.launch {
            repository.saveSelectedPair(newFrom.code, newTo.code)
            repository.saveLastInput(nextSourceRaw)
            val cached = repository.getCachedQuote(newFrom.code, newTo.code)
            if (cached != null) {
                _uiState.update { state ->
                    recalculateAmounts(
                        state.copy(
                            currentRate = cached.rate,
                            formattedUnitRate = BigDecimalFormatters.formatPtBrRate(cached.rate),
                            quoteTimestampMillis = cached.timestampMillis
                        )
                    )
                }
            }
            fetchQuote(forceRefresh = false)
        }
    }

    fun onOpenCurrencyPicker(target: CurrencyPickerTarget) {
        _uiState.update {
            it.copy(pickerTarget = target, searchQuery = "")
        }
    }

    fun onDismissCurrencyPicker() {
        _uiState.update {
            it.copy(pickerTarget = CurrencyPickerTarget.NONE, searchQuery = "")
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onCurrencySelected(currencyCode: String) {
        val current = _uiState.value
        val selected = repository.findCurrency(currencyCode) ?: return
        val target = current.pickerTarget
        if (target == CurrencyPickerTarget.NONE) return

        val (newFrom, newTo) = when (target) {
            CurrencyPickerTarget.FROM -> {
                if (selected.code == current.toCurrency.code) {
                    selected to current.fromCurrency
                } else {
                    selected to current.toCurrency
                }
            }
            CurrencyPickerTarget.TO -> {
                if (selected.code == current.fromCurrency.code) {
                    current.toCurrency to selected
                } else {
                    current.fromCurrency to selected
                }
            }
            CurrencyPickerTarget.NONE -> return
        }

        _uiState.update { state ->
            recalculateAmounts(
                state.copy(
                    fromCurrency = newFrom,
                    toCurrency = newTo,
                    pickerTarget = CurrencyPickerTarget.NONE,
                    searchQuery = "",
                    currentRate = null,
                    formattedUnitRate = null
                )
            )
        }

        viewModelScope.launch {
            repository.saveSelectedPair(newFrom.code, newTo.code)
            repository.recordRecentCurrency(selected.code)
            val cached = repository.getCachedQuote(newFrom.code, newTo.code)
            if (cached != null) {
                _uiState.update { state ->
                    recalculateAmounts(
                        state.copy(
                            currentRate = cached.rate,
                            formattedUnitRate = BigDecimalFormatters.formatPtBrRate(cached.rate),
                            quoteTimestampMillis = cached.timestampMillis
                        )
                    )
                }
            }
            fetchQuote(forceRefresh = false)
        }
    }

    fun onToggleFavorite(code: String) {
        viewModelScope.launch {
            repository.toggleFavorite(code)
        }
    }

    fun onResultCopied() {
        _uiState.update { it.copy(copiedFeedbackActive = true) }
        copiedResetJob?.cancel()
        copiedResetJob = viewModelScope.launch {
            delay(1_800L)
            _uiState.update { it.copy(copiedFeedbackActive = false) }
        }
    }

    fun onOpenThemeDialog() {
        _uiState.update { it.copy(isThemeDialogOpen = true) }
    }

    fun onDismissThemeDialog() {
        _uiState.update { it.copy(isThemeDialogOpen = false) }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode, isThemeDialogOpen = false) }
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    private fun fetchQuote(forceRefresh: Boolean) {
        quoteJob?.cancel()
        quoteJob = viewModelScope.launch {
            val current = _uiState.value
            val hasRateAlready = current.currentRate != null
            _uiState.update {
                it.copy(
                    isInitialLoading = !hasRateAlready,
                    isRefreshing = hasRateAlready || forceRefresh,
                    hasTransientError = false,
                    hasOfflineNoCacheError = false
                )
            }

            val result = repository.getQuote(
                fromCode = current.fromCurrency.code,
                toCode = current.toCurrency.code,
                forceRefresh = forceRefresh
            )

            result.fold(
                onSuccess = { quote ->
                    _uiState.update { state ->
                        recalculateAmounts(
                            state.copy(
                                currentRate = quote.rate,
                                formattedUnitRate = BigDecimalFormatters.formatPtBrRate(quote.rate),
                                quoteTimestampMillis = quote.timestampMillis,
                                isInitialLoading = false,
                                isRefreshing = false,
                                isOfflineFallback = quote.isFromCache,
                                hasOfflineNoCacheError = false,
                                hasTransientError = false
                            )
                        )
                    }
                },
                onFailure = { error ->
                    val latestState = _uiState.value
                    val isOfflineError = error is OfflineNoCacheException || !networkMonitor.isOnline()
                    val stillHasNoCache = latestState.currentRate == null
                    _uiState.update { state ->
                        state.copy(
                            isInitialLoading = false,
                            isRefreshing = false,
                            hasOfflineNoCacheError = isOfflineError && stillHasNoCache,
                            hasTransientError = !isOfflineError || !stillHasNoCache,
                            isOfflineFallback = state.currentRate != null && !networkMonitor.isOnline()
                        )
                    }
                }
            )
        }
    }

    private fun updateActiveRawInput(transform: (String) -> String) {
        val current = _uiState.value
        val updatedState = if (current.activeField == ActiveInputField.SOURCE) {
            val nextSource = transform(current.sourceRawInput)
            schedulePersistInput(nextSource)
            current.copy(sourceRawInput = nextSource)
        } else {
            val nextTarget = transform(current.targetRawInput)
            current.copy(targetRawInput = nextTarget)
        }

        val recalculated = recalculateAmounts(updatedState)
        _uiState.value = recalculated
        if (recalculated.activeField == ActiveInputField.TARGET) {
            schedulePersistInput(recalculated.sourceRawInput)
        }
    }

    private fun schedulePersistInput(rawInput: String) {
        persistInputJob?.cancel()
        persistInputJob = viewModelScope.launch {
            delay(300L)
            repository.saveLastInput(rawInput)
        }
    }

    private fun recalculateAmounts(state: ConverterUiState): ConverterUiState {
        val rate = state.currentRate
        return if (state.activeField == ActiveInputField.SOURCE) {
            val sourceDecimal = BigDecimalFormatters.parseRawInput(state.sourceRawInput)
            val targetDecimal = if (rate != null) {
                convertCurrencyUseCase.convertForward(sourceDecimal, rate)
            } else {
                BigDecimal.ZERO
            }
            state.copy(
                sourceDisplayText = BigDecimalFormatters.formatPtBrInput(state.sourceRawInput),
                targetDisplayText = BigDecimalFormatters.formatPtBrAmount(targetDecimal),
                targetRawInput = BigDecimalFormatters.toCanonicalInput(targetDecimal)
            )
        } else {
            val targetDecimal = BigDecimalFormatters.parseRawInput(state.targetRawInput)
            val sourceDecimal = if (rate != null) {
                convertCurrencyUseCase.convertReverse(targetDecimal, rate)
            } else {
                BigDecimal.ZERO
            }
            state.copy(
                targetDisplayText = BigDecimalFormatters.formatPtBrInput(state.targetRawInput),
                sourceDisplayText = BigDecimalFormatters.formatPtBrAmount(sourceDecimal),
                sourceRawInput = BigDecimalFormatters.toCanonicalInput(sourceDecimal)
            )
        }
    }

    private fun appendDigits(current: String, digits: String): String {
        val normalized = if (current == "0") "" else current
        val parts = normalized.split('.', limit = 2)
        val integerPart = parts[0]
        val hasDot = normalized.contains('.')
        val decimalPart = if (parts.size > 1) parts[1] else ""

        return if (hasDot) {
            val remainingDecimalSlots = MAX_DECIMAL_DIGITS - decimalPart.length
            if (remainingDecimalSlots <= 0) {
                current
            } else {
                val safeInt = integerPart.ifEmpty { "0" }
                val appended = digits.take(remainingDecimalSlots)
                "$safeInt.$decimalPart$appended"
            }
        } else {
            val nextInt = (integerPart + digits).trimStart('0').ifEmpty { "0" }
            if (nextInt.length > MAX_INTEGER_DIGITS) {
                current
            } else {
                nextInt
            }
        }
    }

    companion object {
        private const val MAX_INTEGER_DIGITS = 12
        private const val MAX_DECIMAL_DIGITS = 2
    }
}
