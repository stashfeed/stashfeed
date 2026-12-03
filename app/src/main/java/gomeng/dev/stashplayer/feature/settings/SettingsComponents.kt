package gomeng.dev.stashplayer.feature.settings

import gomeng.dev.stashplayer.core.ui.designsystem.stashClickable
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import androidx.compose.material.icons.Icons
import gomeng.dev.stashplayer.core.ui.designsystem.StashTopBar
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpace
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.StashListRow
import gomeng.dev.stashplayer.core.ui.designsystem.StashListGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CardDefaults
import gomeng.dev.stashplayer.core.network.AppUpdateChecker
import gomeng.dev.stashplayer.core.network.AppUpdateInstaller
import gomeng.dev.stashplayer.core.network.AppUpdateNotice
import gomeng.dev.stashplayer.core.network.STASH_ANDROID_LATEST_RELEASE_API_URL
import gomeng.dev.stashplayer.core.network.STASH_ANDROID_RELEASES_URL
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashLoginClient
import gomeng.dev.stashplayer.core.network.StashPluginRecommendationStatusClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.StashStreamPreference
import gomeng.dev.stashplayer.core.network.canAttemptStashCredentialTransport
import gomeng.dev.stashplayer.core.network.StashServerAuthMode
import gomeng.dev.stashplayer.core.network.toSettingsStatusCopy
import gomeng.dev.stashplayer.core.player.FastPlaybackHoldSpeedPreference
import gomeng.dev.stashplayer.core.player.PlaybackOrientationMode
import gomeng.dev.stashplayer.core.player.PlaybackEndAction
import gomeng.dev.stashplayer.core.player.PlayerSideGestureLayout
import gomeng.dev.stashplayer.core.player.SUBTITLE_FONT_SCALE_DEFAULT
import gomeng.dev.stashplayer.core.player.SUBTITLE_FONT_SCALE_MAX
import gomeng.dev.stashplayer.core.player.SUBTITLE_FONT_SCALE_MIN
import gomeng.dev.stashplayer.core.player.SubtitleLanguagePreference
import gomeng.dev.stashplayer.core.player.SubtitlePosition
import gomeng.dev.stashplayer.core.player.SubtitleTextAlignment
import gomeng.dev.stashplayer.core.player.coerceSubtitleFontScale
import gomeng.dev.stashplayer.core.security.DeviceAuthenticationAvailability
import gomeng.dev.stashplayer.core.ui.i18n.StashAppLanguage
import gomeng.dev.stashplayer.core.ui.theme.StashAccentColor
import gomeng.dev.stashplayer.core.ui.theme.StashUiStyle
import gomeng.dev.stashplayer.core.ui.theme.stashAccentSwatch
import gomeng.dev.stashplayer.core.ui.theme.StashThemeMode
import gomeng.dev.stashplayer.core.ui.theme.StashUiScale
import gomeng.dev.stashplayer.feature.security.deviceAuthenticationAvailabilityDescriptionRes
import gomeng.dev.stashplayer.feature.security.rememberDeviceAuthenticationAvailability
import gomeng.dev.stashplayer.feature.security.rememberDeviceAuthenticationLauncher
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
internal fun SettingsActionCard(
    @StringRes title: Int,
    descriptionText: String?,
    buttonText: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    SettingsCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            descriptionText?.takeIf { it.isNotBlank() }?.let { text ->
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onClick = onClick, enabled = enabled) {
                Text(buttonText)
            }
        }
    }
}

@Composable
internal fun SettingsLinkCard(
    @StringRes title: Int,
    descriptionText: String?,
    onClick: () -> Unit,
) {
    SettingsCard(onClick = onClick) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            descriptionText?.takeIf { it.isNotBlank() }?.let { text ->
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

internal fun openSupportUrl(context: Context, url: String): String? {
    return runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        null
    }.getOrElse {
        context.getString(R.string.settings_support_link_open_failed)
    }
}

internal fun currentAppVersionName(context: Context): String {
    val fallback = context.getString(R.string.settings_support_unknown_version)
    return runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: fallback
    }.getOrDefault(fallback)
}

@Composable
internal fun SettingsUiScaleSliderCard(
    uiScale: StashUiScale,
    onUiScaleChange: (StashUiScale) -> Unit,
) {
    var sliderValue by remember { mutableFloatStateOf(UiScaleSettingCopy.sliderValueFor(uiScale)) }

    LaunchedEffect(uiScale) {
        sliderValue = UiScaleSettingCopy.sliderValueFor(uiScale)
    }

    val previewOption = UiScaleSettingCopy.optionForSliderValue(sliderValue)
    val previewPercent = (previewOption.uiScale.multiplier * 100).roundToInt()
    val previewLabel = stringResource(previewOption.label)

    SettingsCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(UiScaleSettingCopy.title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (uiScale != StashUiScale.default) {
                    TextButton(
                        onClick = {
                            sliderValue = UiScaleSettingCopy.sliderValueFor(StashUiScale.default)
                            onUiScaleChange(StashUiScale.default)
                        },
                    ) {
                        Text(stringResource(UiScaleSettingCopy.resetButton))
                    }
                }
            }
            Text(
                stringResource(R.string.settings_ui_scale_value_format, previewLabel, previewPercent),
                style = MaterialTheme.typography.bodyLarge,
            )
            Slider(
                value = sliderValue,
                onValueChange = { sliderValue = it },
                onValueChangeFinished = {
                    val selectedScale = UiScaleSettingCopy.optionForSliderValue(sliderValue).uiScale
                    sliderValue = UiScaleSettingCopy.sliderValueFor(selectedScale)
                    if (selectedScale != uiScale) {
                        onUiScaleChange(selectedScale)
                    }
                },
                valueRange = UiScaleSettingCopy.sliderValueRange,
                steps = UiScaleSettingCopy.sliderSteps,
            )
        }
    }
}

@Composable
internal fun SettingsSubtitleFontScaleSliderCard(
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
) {
    var sliderValue by remember { mutableFloatStateOf(coerceSubtitleFontScale(fontScale)) }

    LaunchedEffect(fontScale) {
        sliderValue = coerceSubtitleFontScale(fontScale)
    }

    val previewPercent = (coerceSubtitleFontScale(sliderValue) * 100).roundToInt()

    SettingsCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(SubtitleFontScaleSettingCopy.title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (coerceSubtitleFontScale(fontScale) != SUBTITLE_FONT_SCALE_DEFAULT) {
                    TextButton(
                        onClick = {
                            sliderValue = SUBTITLE_FONT_SCALE_DEFAULT
                            onFontScaleChange(SUBTITLE_FONT_SCALE_DEFAULT)
                        },
                    ) {
                        Text(stringResource(SubtitleFontScaleSettingCopy.resetButton))
                    }
                }
            }
            Text(
                stringResource(R.string.settings_subtitle_font_scale_value_format, previewPercent),
                style = MaterialTheme.typography.bodyLarge,
            )
            Slider(
                value = sliderValue,
                onValueChange = { sliderValue = coerceSubtitleFontScale(it) },
                onValueChangeFinished = {
                    val selectedScale = coerceSubtitleFontScale(sliderValue)
                    sliderValue = selectedScale
                    if (selectedScale != coerceSubtitleFontScale(fontScale)) {
                        onFontScaleChange(selectedScale)
                    }
                },
                valueRange = SUBTITLE_FONT_SCALE_MIN..SUBTITLE_FONT_SCALE_MAX,
                steps = 4,
            )
        }
    }
}

@Composable
internal fun SettingsSwitchCard(
    @StringRes title: Int,
    @StringRes description: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

@Composable
internal fun ShortsRecommendationResetCard(
    @StringRes feedback: Int?,
    onRequestReset: () -> Unit,
) {
    SettingsCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(ShortsRecommendationResetSettingCopy.title),
                style = MaterialTheme.typography.titleMedium,
            )
            Button(onClick = onRequestReset) {
                Text(stringResource(ShortsRecommendationResetSettingCopy.button))
            }
            feedback?.let { message ->
                Text(
                    text = stringResource(message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
internal fun ShortsMaxDurationSliderCard(
    maxDurationSeconds: Int,
    onMaxDurationChange: (Int) -> Unit,
) {
    var localValue by remember(maxDurationSeconds) { mutableFloatStateOf(maxDurationSeconds.toFloat()) }
    SettingsCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(ShortsMaxDurationSettingCopy.title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Text(
                    text = stringResource(ShortsMaxDurationSettingCopy.valueLabel, localValue.roundToInt()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = localValue,
                onValueChange = { localValue = it },
                onValueChangeFinished = { onMaxDurationChange(localValue.roundToInt()) },
                valueRange = ShortsMaxDurationSettingCopy.sliderValueRange,
                steps = ShortsMaxDurationSettingCopy.sliderSteps,
            )
        }
    }
}

@Composable
internal fun SettingsRadioGroupCard(
    @StringRes title: Int,
    @StringRes description: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    SettingsCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
internal fun SettingsRadioRow(
    selected: Boolean,
    @StringRes label: Int,
    @StringRes description: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .stashClickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
internal fun SettingsAccentColorRow(
    selected: Boolean,
    @StringRes label: Int,
    @StringRes description: Int,
    swatchColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .stashClickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
        )
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(swatchColor, CircleShape),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
        }
    }
}
