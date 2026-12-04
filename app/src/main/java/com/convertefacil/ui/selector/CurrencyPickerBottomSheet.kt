package com.convertefacil.ui.selector

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.convertefacil.R
import com.convertefacil.core.designsystem.ConverteFacilTheme
import com.convertefacil.data.local.FiatCurrencyCatalog
import com.convertefacil.domain.model.Currency

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPickerBottomSheet(
    selectedCurrencyCode: String,
    searchQuery: String,
    favoriteCurrencies: List<Currency>,
    recentCurrencies: List<Currency>,
    allCurrencies: List<Currency>,
    filteredCurrencies: List<Currency>,
    favoriteCodes: Set<String>,
    onSearchQueryChanged: (String) -> Unit,
    onCurrencySelected: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        CurrencyPickerSheetContent(
            selectedCurrencyCode = selectedCurrencyCode,
            searchQuery = searchQuery,
            favoriteCurrencies = favoriteCurrencies,
            recentCurrencies = recentCurrencies,
            allCurrencies = allCurrencies,
            filteredCurrencies = filteredCurrencies,
            favoriteCodes = favoriteCodes,
            onSearchQueryChanged = onSearchQueryChanged,
            onCurrencySelected = onCurrencySelected,
            onToggleFavorite = onToggleFavorite,
            modifier = Modifier
                .fillMaxHeight(0.85f)
                .navigationBarsPadding()
        )
    }
}

@Composable
fun CurrencyPickerSheetContent(
    selectedCurrencyCode: String,
    searchQuery: String,
    favoriteCurrencies: List<Currency>,
    recentCurrencies: List<Currency>,
    allCurrencies: List<Currency>,
    filteredCurrencies: List<Currency>,
    favoriteCodes: Set<String>,
    onSearchQueryChanged: (String) -> Unit,
    onCurrencySelected: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Text(
            text = stringResource(R.string.picker_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = {
                Text(text = stringResource(R.string.picker_search_placeholder))
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChanged("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search)
                        )
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (searchQuery.isNotBlank()) {
                if (filteredCurrencies.isEmpty()) {
                    item(key = "empty_search") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.picker_empty_search, searchQuery.trim()),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredCurrencies,
                        key = { "filtered_${it.code}" }
                    ) { currency ->
                        CurrencyPickerRow(
                            currency = currency,
                            isSelected = currency.code == selectedCurrencyCode,
                            isFavorite = currency.code in favoriteCodes,
                            onSelect = { onCurrencySelected(currency.code) },
                            onToggleFavorite = { onToggleFavorite(currency.code) }
                        )
                    }
                }
            } else {
                if (favoriteCurrencies.isNotEmpty()) {
                    item(key = "header_favorites") {
                        SectionHeader(title = stringResource(R.string.picker_section_favorites))
                    }
                    items(
                        items = favoriteCurrencies,
                        key = { "fav_${it.code}" }
                    ) { currency ->
                        CurrencyPickerRow(
                            currency = currency,
                            isSelected = currency.code == selectedCurrencyCode,
                            isFavorite = true,
                            onSelect = { onCurrencySelected(currency.code) },
                            onToggleFavorite = { onToggleFavorite(currency.code) }
                        )
                    }
                }

                if (recentCurrencies.isNotEmpty()) {
                    item(key = "header_recents") {
                        SectionHeader(title = stringResource(R.string.picker_section_recents))
                    }
                    items(
                        items = recentCurrencies,
                        key = { "recent_${it.code}" }
                    ) { currency ->
                        CurrencyPickerRow(
                            currency = currency,
                            isSelected = currency.code == selectedCurrencyCode,
                            isFavorite = currency.code in favoriteCodes,
                            onSelect = { onCurrencySelected(currency.code) },
                            onToggleFavorite = { onToggleFavorite(currency.code) }
                        )
                    }
                }

                item(key = "header_all") {
                    SectionHeader(title = stringResource(R.string.picker_section_all))
                }
                items(
                    items = allCurrencies,
                    key = { "all_${it.code}" }
                ) { currency ->
                    CurrencyPickerRow(
                        currency = currency,
                        isSelected = currency.code == selectedCurrencyCode,
                        isFavorite = currency.code in favoriteCodes,
                        onSelect = { onCurrencySelected(currency.code) },
                        onToggleFavorite = { onToggleFavorite(currency.code) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp, start = 4.dp)
    )
}

@Composable
private fun CurrencyPickerRow(
    currency: Currency,
    isSelected: Boolean,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(16.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = currency.flagEmoji,
                            fontSize = 20.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = currency.code,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = currency.symbol,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = currency.namePtBr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleFavorite()
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.cd_unfavorite_currency else R.string.cd_favorite_currency,
                        currency.namePtBr
                    ),
                    tint = if (isFavorite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun CurrencyPickerSheetPreview() {
    ConverteFacilTheme(dynamicColor = false) {
        Surface {
            CurrencyPickerSheetContent(
                selectedCurrencyCode = "USD",
                searchQuery = "",
                favoriteCurrencies = listOf(
                    FiatCurrencyCatalog.findByCode("BRL")!!,
                    FiatCurrencyCatalog.findByCode("USD")!!
                ),
                recentCurrencies = listOf(FiatCurrencyCatalog.findByCode("EUR")!!),
                allCurrencies = FiatCurrencyCatalog.currencies.take(6),
                filteredCurrencies = FiatCurrencyCatalog.currencies,
                favoriteCodes = setOf("BRL", "USD"),
                onSearchQueryChanged = {},
                onCurrencySelected = {},
                onToggleFavorite = {},
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}
