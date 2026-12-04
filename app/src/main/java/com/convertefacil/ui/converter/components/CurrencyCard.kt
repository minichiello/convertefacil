package com.convertefacil.ui.converter.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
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

@Composable
fun CurrencyCard(
    label: String,
    currency: Currency,
    amountText: String,
    isActive: Boolean,
    selectCurrencyContentDescription: String,
    onCardClick: () -> Unit,
    onCurrencySelectorClick: () -> Unit,
    modifier: Modifier = Modifier,
    showCopyAction: Boolean = false,
    isCopied: Boolean = false,
    onCopyClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current

    val containerColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.surfaceContainerLowest
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(durationMillis = 200),
        label = "cardContainerColor"
    )

    val borderColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        },
        animationSpec = tween(durationMillis = 200),
        label = "cardBorderColor"
    )

    Surface(
        onClick = onCardClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = borderColor
        ),
        tonalElevation = if (isActive) 3.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (isActive) {
                        val activeDesc = stringResource(R.string.cd_active_input_badge)
                        Surface(
                            modifier = Modifier
                                .size(6.dp)
                                .semantics { contentDescription = activeDesc },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary
                        ) {}
                    }
                }

                if (showCopyAction && onCopyClick != null) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCopyClick()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        AnimatedContent(
                            targetState = isCopied,
                            label = "copyIconTransition"
                        ) { copied ->
                            Icon(
                                imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(
                                    if (copied) R.string.cd_copied_result else R.string.cd_copy_result
                                ),
                                tint = if (copied) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CurrencySelectorPill(
                    currency = currency,
                    contentDescription = selectCurrencyContentDescription,
                    onClick = onCurrencySelectorClick
                )

                Spacer(modifier = Modifier.width(12.dp))

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = currency.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 6.dp, bottom = 4.dp)
                    )
                    val adaptiveFontSize = when {
                        amountText.length >= 15 -> 22.sp
                        amountText.length >= 12 -> 26.sp
                        amountText.length >= 9 -> 30.sp
                        else -> 34.sp
                    }
                    Text(
                        text = amountText,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = adaptiveFontSize,
                            lineHeight = (adaptiveFontSize.value + 6).sp
                        ),
                        color = if (isActive) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                        },
                        maxLines = 1,
                        textAlign = TextAlign.End
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = currency.namePtBr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CurrencySelectorPill(
    currency: Currency,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.semantics(mergeDescendants = true) {
            this.contentDescription = contentDescription
        },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = currency.flagEmoji,
                fontSize = 20.sp
            )
            Text(
                text = currency.code,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun CurrencyCardPreview() {
    ConverteFacilTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CurrencyCard(
                label = "Origem",
                currency = FiatCurrencyCatalog.findByCode("USD")!!,
                amountText = "1.250,50",
                isActive = true,
                selectCurrencyContentDescription = "Selecionar moeda de origem",
                onCardClick = {},
                onCurrencySelectorClick = {}
            )
            CurrencyCard(
                label = "Destino",
                currency = FiatCurrencyCatalog.findByCode("BRL")!!,
                amountText = "6.777,71",
                isActive = false,
                selectCurrencyContentDescription = "Selecionar moeda de destino",
                onCardClick = {},
                onCurrencySelectorClick = {},
                showCopyAction = true,
                onCopyClick = {}
            )
        }
    }
}
