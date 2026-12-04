package com.convertefacil.ui.converter

import android.content.ClipData
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.convertefacil.R
import com.convertefacil.core.designsystem.ConverteFacilTheme
import com.convertefacil.domain.model.ThemeMode
import com.convertefacil.ui.converter.components.CurrencyCard
import com.convertefacil.ui.converter.components.NumericKeypad
import com.convertefacil.ui.converter.components.RateStatusBar
import com.convertefacil.ui.converter.components.SwapCurrenciesButton
import com.convertefacil.ui.converter.components.ThemePickerDialog
import com.convertefacil.ui.selector.CurrencyPickerBottomSheet
import kotlinx.coroutines.launch
import java.math.BigDecimal

@Composable
fun ConverterRoute(
    viewModel: ConverterViewModel = hiltViewModel(),
    onThemeChanged: ((ThemeMode) -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.themeMode) {
        onThemeChanged?.invoke(uiState.themeMode)
    }

    ConverterScreenContent(
        state = uiState,
        snackbarHostState = snackbarHostState,
        onRefreshClick = viewModel::onRefresh,
        onOpenThemeDialog = viewModel::onOpenThemeDialog,
        onDismissThemeDialog = viewModel::onDismissThemeDialog,
        onThemeSelected = viewModel::onThemeModeSelected,
        onActiveFieldChanged = viewModel::onActiveFieldChanged,
        onOpenCurrencyPicker = viewModel::onOpenCurrencyPicker,
        onDismissCurrencyPicker = viewModel::onDismissCurrencyPicker,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onCurrencySelected = viewModel::onCurrencySelected,
        onToggleFavorite = viewModel::onToggleFavorite,
        onSwapClick = viewModel::onSwapCurrencies,
        onCopyClick = {
            val formattedValue = "${uiState.toCurrency.symbol} ${uiState.targetDisplayText}"
            scope.launch {
                clipboard.setClipEntry(
                    ClipEntry(ClipData.newPlainText(context.getString(R.string.app_name), uiState.targetDisplayText))
                )
                viewModel.onResultCopied()
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    context.getString(R.string.snackbar_copied, formattedValue)
                )
            }
        },
        onDigitClick = viewModel::onDigitPressed,
        onDecimalClick = viewModel::onDecimalSeparatorPressed,
        onBackspaceClick = viewModel::onBackspacePressed,
        onClearClick = viewModel::onClearPressed,
        onPasteClick = {
            scope.launch {
                val clipText = clipboard.getClipEntry()
                    ?.clipData
                    ?.getItemAt(0)
                    ?.coerceToText(context)
                    ?.toString()
                    .orEmpty()
                val pasted = viewModel.onPasteAmount(clipText)
                if (!pasted) {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_paste_empty))
                }
            }
        }
    )
}

@Composable
fun ConverterScreenContent(
    state: ConverterUiState,
    snackbarHostState: SnackbarHostState,
    onRefreshClick: () -> Unit,
    onOpenThemeDialog: () -> Unit,
    onDismissThemeDialog: () -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onActiveFieldChanged: (ActiveInputField) -> Unit,
    onOpenCurrencyPicker: (CurrencyPickerTarget) -> Unit,
    onDismissCurrencyPicker: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onCurrencySelected: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSwapClick: () -> Unit,
    onCopyClick: () -> Unit,
    onDigitClick: (Char) -> Unit,
    onDecimalClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    onClearClick: () -> Unit,
    onPasteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            ConverterTopBar(
                isRefreshing = state.isRefreshing,
                themeMode = state.themeMode,
                onRefreshClick = onRefreshClick,
                onThemeClick = onOpenThemeDialog
            )

            if (state.hasOfflineNoCacheError) {
                OfflineEmptyState(
                    onRetryClick = onRefreshClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CurrencyCard(
                                label = stringResource(R.string.label_from),
                                currency = state.fromCurrency,
                                amountText = state.sourceDisplayText,
                                isActive = state.activeField == ActiveInputField.SOURCE,
                                selectCurrencyContentDescription = stringResource(
                                    R.string.cd_select_from_currency,
                                    state.fromCurrency.namePtBr
                                ),
                                onCardClick = { onActiveFieldChanged(ActiveInputField.SOURCE) },
                                onCurrencySelectorClick = {
                                    onOpenCurrencyPicker(CurrencyPickerTarget.FROM)
                                }
                            )

                            CurrencyCard(
                                label = stringResource(R.string.label_to),
                                currency = state.toCurrency,
                                amountText = state.targetDisplayText,
                                isActive = state.activeField == ActiveInputField.TARGET,
                                selectCurrencyContentDescription = stringResource(
                                    R.string.cd_select_to_currency,
                                    state.toCurrency.namePtBr
                                ),
                                onCardClick = { onActiveFieldChanged(ActiveInputField.TARGET) },
                                onCurrencySelectorClick = {
                                    onOpenCurrencyPicker(CurrencyPickerTarget.TO)
                                },
                                showCopyAction = true,
                                isCopied = state.copiedFeedbackActive,
                                onCopyClick = onCopyClick
                            )
                        }

                        SwapCurrenciesButton(onSwapClick = onSwapClick)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    RateStatusBar(
                        fromCode = state.fromCurrency.code,
                        toCode = state.toCurrency.code,
                        formattedUnitRate = state.formattedUnitRate,
                        timestampMillis = state.quoteTimestampMillis,
                        isInitialLoading = state.isInitialLoading,
                        isRefreshing = state.isRefreshing,
                        isOfflineFallback = state.isOfflineFallback,
                        themeMode = state.themeMode
                    )

                    if (state.hasTransientError) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TransientErrorChip(onRetryClick = onRefreshClick)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                NumericKeypad(
                    onDigitClick = onDigitClick,
                    onDecimalClick = onDecimalClick,
                    onBackspaceClick = onBackspaceClick,
                    onClearClick = onClearClick,
                    onPasteClick = onPasteClick,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }

    if (state.pickerTarget != CurrencyPickerTarget.NONE) {
        val selectedCode = if (state.pickerTarget == CurrencyPickerTarget.FROM) {
            state.fromCurrency.code
        } else {
            state.toCurrency.code
        }
        CurrencyPickerBottomSheet(
            selectedCurrencyCode = selectedCode,
            searchQuery = state.searchQuery,
            favoriteCurrencies = state.favoriteCurrencies,
            recentCurrencies = state.recentCurrencies,
            allCurrencies = state.allCurrencies,
            filteredCurrencies = state.filteredCurrencies,
            favoriteCodes = state.favoriteCodes,
            onSearchQueryChanged = onSearchQueryChanged,
            onCurrencySelected = onCurrencySelected,
            onToggleFavorite = onToggleFavorite,
            onDismiss = onDismissCurrencyPicker
        )
    }

    if (state.isThemeDialogOpen) {
        ThemePickerDialog(
            selectedTheme = state.themeMode,
            onThemeSelected = onThemeSelected,
            onDismiss = onDismissThemeDialog
        )
    }
}

@Composable
private fun ConverterTopBar(
    isRefreshing: Boolean,
    themeMode: ThemeMode,
    onRefreshClick: () -> Unit,
    onThemeClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "refreshSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "refreshAngle"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.brand_logo),
                contentDescription = null,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onRefreshClick) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = if (isRefreshing) Modifier.rotate(spinAngle) else Modifier
                )
            }
            IconButton(onClick = onThemeClick) {
                val icon = when (themeMode) {
                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                    ThemeMode.SYSTEM -> Icons.Rounded.Palette
                }
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(R.string.cd_theme),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TransientErrorChip(
    onRetryClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.error_generic_load),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onRetryClick) {
                Text(
                    text = stringResource(R.string.action_retry),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun OfflineEmptyState(
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(72.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.error_offline_no_cache_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.error_offline_no_cache_message),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = onRetryClick) {
            Text(text = stringResource(R.string.action_retry))
        }
    }
}

@PreviewLightDark
@Composable
private fun ConverterScreenPreview() {
    ConverteFacilTheme(dynamicColor = false) {
        ConverterScreenContent(
            state = ConverterUiState(
                sourceDisplayText = "100",
                targetDisplayText = "542,15",
                currentRate = BigDecimal("5.4215"),
                formattedUnitRate = "5,4215",
                quoteTimestampMillis = 1_764_800_000_000L,
                isInitialLoading = false
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onRefreshClick = {},
            onOpenThemeDialog = {},
            onDismissThemeDialog = {},
            onThemeSelected = {},
            onActiveFieldChanged = {},
            onOpenCurrencyPicker = {},
            onDismissCurrencyPicker = {},
            onSearchQueryChanged = {},
            onCurrencySelected = {},
            onToggleFavorite = {},
            onSwapClick = {},
            onCopyClick = {},
            onDigitClick = {},
            onDecimalClick = {},
            onBackspaceClick = {},
            onClearClick = {},
            onPasteClick = {}
        )
    }
}
