package com.convertefacil.ui.converter.components

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.convertefacil.R
import com.convertefacil.core.designsystem.ConverteFacilTheme
import com.convertefacil.core.designsystem.OfflineBannerDark
import com.convertefacil.core.designsystem.OfflineBannerLight
import com.convertefacil.core.designsystem.OnOfflineBannerDark
import com.convertefacil.core.designsystem.OnOfflineBannerLight
import com.convertefacil.core.util.BigDecimalFormatters
import com.convertefacil.domain.model.ThemeMode

@Composable
fun RateStatusBar(
    fromCode: String,
    toCode: String,
    formattedUnitRate: String?,
    timestampMillis: Long?,
    isInitialLoading: Boolean,
    isRefreshing: Boolean,
    isOfflineFallback: Boolean,
    themeMode: ThemeMode,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isInitialLoading) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Box(
                    modifier = Modifier
                        .width(190.dp)
                        .height(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.label_updating),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (formattedUnitRate != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.label_rate_reference,
                            fromCode,
                            formattedUnitRate,
                            toCode
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (isRefreshing) {
            LinearProgressIndicator(
                modifier = Modifier
                    .width(140.dp)
                    .height(2.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        } else if (timestampMillis != null) {
            if (isOfflineFallback) {
                val useDarkBanner = when (themeMode) {
                    ThemeMode.DARK -> true
                    ThemeMode.LIGHT -> false
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                }
                val bgColor = if (useDarkBanner) OfflineBannerDark else OfflineBannerLight
                val fgColor = if (useDarkBanner) OnOfflineBannerDark else OnOfflineBannerLight

                Surface(
                    shape = RoundedCornerShape(50),
                    color = bgColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.label_offline_cached,
                                BigDecimalFormatters.formatEpochToPtBrDateTime(timestampMillis)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = fgColor
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.label_updated_at,
                            BigDecimalFormatters.formatEpochToPtBrTime(timestampMillis)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun RateStatusBarPreview() {
    ConverteFacilTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RateStatusBar(
                fromCode = "USD",
                toCode = "BRL",
                formattedUnitRate = "5,4215",
                timestampMillis = 1_764_800_000_000L,
                isInitialLoading = false,
                isRefreshing = false,
                isOfflineFallback = false,
                themeMode = ThemeMode.SYSTEM
            )
            RateStatusBar(
                fromCode = "USD",
                toCode = "BRL",
                formattedUnitRate = "5,4215",
                timestampMillis = 1_764_800_000_000L,
                isInitialLoading = false,
                isRefreshing = false,
                isOfflineFallback = true,
                themeMode = ThemeMode.SYSTEM
            )
        }
    }
}
