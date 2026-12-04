package com.convertefacil.ui.converter.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.convertefacil.R
import com.convertefacil.core.designsystem.ConverteFacilTheme

@Composable
fun NumericKeypad(
    onDigitClick: (Char) -> Unit,
    onDecimalClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    onClearClick: () -> Unit,
    onPasteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val decimalLabel = stringResource(R.string.keypad_decimal_separator)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Quick action pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionButton(
                label = stringResource(R.string.action_clear),
                contentDescription = stringResource(R.string.cd_clear_input),
                icon = Icons.Rounded.ClearAll,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClearClick()
                },
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                label = stringResource(R.string.action_paste),
                contentDescription = stringResource(R.string.cd_paste_input),
                icon = Icons.Rounded.ContentPaste,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPasteClick()
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Digits 7-9
        KeypadRow(
            keys = listOf('7', '8', '9'),
            onDigitClick = { digit ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDigitClick(digit)
            }
        )

        // Digits 4-6
        KeypadRow(
            keys = listOf('4', '5', '6'),
            onDigitClick = { digit ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDigitClick(digit)
            }
        )

        // Digits 1-3
        KeypadRow(
            keys = listOf('1', '2', '3'),
            onDigitClick = { digit ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDigitClick(digit)
            }
        )

        // Bottom row: ',' , '0', Backspace
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KeypadTextButton(
                label = decimalLabel,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDecimalClick()
                },
                modifier = Modifier.weight(1f)
            )
            KeypadTextButton(
                label = "0",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitClick('0')
                },
                modifier = Modifier.weight(1f)
            )
            BackspaceKeyButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBackspaceClick()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClearClick()
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KeypadRow(
    keys: List<Char>,
    onDigitClick: (Char) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        keys.forEach { digit ->
            KeypadTextButton(
                label = digit.toString(),
                onClick = { onDigitClick(digit) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KeypadTextButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.headlineSmall
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BackspaceKeyButton(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backspaceDesc = stringResource(R.string.cd_backspace)
    Surface(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics {
                contentDescription = backspaceDesc
                role = Role.Button
            },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    contentDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(42.dp)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun NumericKeypadPreview() {
    ConverteFacilTheme(dynamicColor = false) {
        Box(modifier = Modifier.padding(16.dp)) {
            NumericKeypad(
                onDigitClick = {},
                onDecimalClick = {},
                onBackspaceClick = {},
                onClearClick = {},
                onPasteClick = {}
            )
        }
    }
}
