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
internal fun ServerSettingsContent(onOpenOnboarding: () -> Unit) {
    val context = LocalContext.current
    val repository = remember(context) { StashSettingsRepository(context) }
    val savedProfile by repository.savedServerProfile.collectAsState(initial = null)
    val runtimeProfile by repository.serverProfile.collectAsState(initial = null)
    val coroutineScope = rememberCoroutineScope()

    var serverName by remember { mutableStateOf("Home") }
    var serverUrl by remember { mutableStateOf("") }
    var fallbackServerUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var authMode by remember { mutableStateOf(SettingsServerAuthModeOption.LinkOnly) }
    var allowInsecureLocalApiKey by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var recommendationStatusText by remember { mutableStateOf<String?>(null) }
    var recommendationStatusIsSuccess by remember { mutableStateOf(true) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(savedProfile) {
        savedProfile?.let {
            serverName = it.name
            serverUrl = it.baseUrl
            fallbackServerUrl = it.fallbackBaseUrl
            apiKey = it.apiKey
            username = it.username
            password = it.password
            allowInsecureLocalApiKey = it.allowInsecureLocalApiKey
            authMode = when (it.authMode) {
                StashServerAuthMode.None -> SettingsServerAuthModeOption.LinkOnly
                StashServerAuthMode.ApiKey -> SettingsServerAuthModeOption.ApiKey
                StashServerAuthMode.SessionCookie -> SettingsServerAuthModeOption.Password
            }
        }
    }

    SettingsCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.settings_stash_server_section_title), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = serverName,
                onValueChange = { serverName = it },
                label = { Text(stringResource(R.string.settings_server_name_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text(stringResource(R.string.settings_server_url_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = fallbackServerUrl,
                onValueChange = { fallbackServerUrl = it },
                label = { Text(stringResource(R.string.settings_fallback_server_url_label)) },
                supportingText = { Text(stringResource(R.string.settings_fallback_server_url_description)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            SettingsServerAuthModeRow(
                selected = authMode == SettingsServerAuthModeOption.LinkOnly,
                label = R.string.setup_auth_mode_link_only_label,
                description = R.string.setup_auth_mode_link_only_description,
                onClick = { authMode = SettingsServerAuthModeOption.LinkOnly },
            )
            SettingsServerAuthModeRow(
                selected = authMode == SettingsServerAuthModeOption.ApiKey,
                label = R.string.setup_auth_mode_api_key_label,
                description = R.string.setup_auth_mode_api_key_description,
                onClick = { authMode = SettingsServerAuthModeOption.ApiKey },
            )
            SettingsServerAuthModeRow(
                selected = authMode == SettingsServerAuthModeOption.Password,
                label = R.string.setup_auth_mode_password_label,
                description = R.string.setup_auth_mode_password_description,
                onClick = { authMode = SettingsServerAuthModeOption.Password },
            )
            if (authMode == SettingsServerAuthModeOption.ApiKey) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(stringResource(R.string.settings_api_key_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
            } else if (authMode == SettingsServerAuthModeOption.Password) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(stringResource(R.string.setup_username_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.setup_password_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
            if (statusText != null) Text(statusText!!, color = MaterialTheme.colorScheme.primary)
            if (errorText != null) Text(errorText!!, color = MaterialTheme.colorScheme.error)
            Button(
                onClick = {
                    coroutineScope.launch {
                        val profile = buildSettingsServerProfile(
                            serverName = serverName,
                            serverUrl = serverUrl,
                            fallbackServerUrl = fallbackServerUrl,
                            apiKey = apiKey,
                            username = username,
                            password = password,
                            authMode = authMode,
                            allowInsecureLocalApiKey = allowInsecureLocalApiKey,
                        )
                        errorText = null
                        if (!profile.isConfigured()) {
                            statusText = null
                            errorText = context.getString(R.string.auto_kr_0532)
                            return@launch
                        }
                        if (
                            !canAttemptStashCredentialTransport(profile.baseUrl, profile.authMode, profile.allowInsecureLocalApiKey) ||
                            (
                                profile.fallbackBaseUrl.isNotBlank() &&
                                    !canAttemptStashCredentialTransport(
                                        profile.fallbackBaseUrl,
                                        profile.authMode,
                                        profile.allowInsecureLocalApiKey,
                                    )
                            )
                        ) {
                            statusText = null
                            errorText = context.getString(R.string.settings_insecure_auth_blocked)
                            return@launch
                        }
                        isSaving = true
                        statusText = context.getString(R.string.settings_save_in_progress)
                        val saveResult = if (authMode == SettingsServerAuthModeOption.Password) {
                            if (username.isBlank() || password.isBlank()) {
                                Result.failure(IllegalArgumentException(context.getString(R.string.setup_username_password_required)))
                            } else {
                                runCatching {
                                    val login = StashLoginClient().loginWithPassword(serverUrl, username, password)
                                    profile.copy(
                                        apiKey = "",
                                        authMode = StashServerAuthMode.SessionCookie,
                                        sessionCookie = login.sessionCookie,
                                        username = username,
                                        password = password,
                                    )
                                }
                            }
                        } else {
                            Result.success(profile)
                        }
                        saveResult
                            .onSuccess { authenticatedProfile ->
                                repository.saveServerProfile(authenticatedProfile)
                                password = ""
                                statusText = context.getString(R.string.settings_save_complete)
                            }
                            .onFailure {
                                StashDebugLogBuffer.record("Settings", "Stash server save failed", it)
                                statusText = null
                                errorText = it.message ?: context.getString(R.string.settings_connection_failed)
                            }
                        isSaving = false
                    }
                },
                enabled = !isSaving && serverUrl.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.settings_save_button)) }
            Button(
                onClick = {
                    coroutineScope.launch {
                        val profile = buildSettingsServerProfile(
                            serverName = serverName,
                            serverUrl = serverUrl,
                            fallbackServerUrl = fallbackServerUrl,
                            apiKey = apiKey,
                            username = username,
                            password = password,
                            authMode = authMode,
                            allowInsecureLocalApiKey = allowInsecureLocalApiKey,
                        )
                        errorText = null
                        if (!profile.isConfigured()) {
                            statusText = null
                            errorText = context.getString(R.string.auto_kr_0532)
                            return@launch
                        }
                        if (
                            !canAttemptStashCredentialTransport(profile.baseUrl, profile.authMode, profile.allowInsecureLocalApiKey) ||
                            (
                                profile.fallbackBaseUrl.isNotBlank() &&
                                    !canAttemptStashCredentialTransport(
                                        profile.fallbackBaseUrl,
                                        profile.authMode,
                                        profile.allowInsecureLocalApiKey,
                                    )
                            )
                        ) {
                            statusText = null
                            errorText = context.getString(R.string.settings_insecure_auth_blocked)
                            return@launch
                        }
                        isSaving = true
                        statusText = context.getString(R.string.settings_connection_testing)
                        val testProfileResult = if (authMode == SettingsServerAuthModeOption.Password) {
                            if (username.isBlank() || password.isBlank()) {
                                Result.failure(IllegalArgumentException(context.getString(R.string.setup_username_password_required)))
                            } else {
                                runCatching {
                                    val login = StashLoginClient().loginWithPassword(serverUrl, username, password)
                                    profile.copy(
                                        apiKey = "",
                                        authMode = StashServerAuthMode.SessionCookie,
                                        sessionCookie = login.sessionCookie,
                                        username = username,
                                        password = password,
                                    )
                                }
                            }
                        } else {
                            Result.success(profile)
                        }
                        testProfileResult
                            .mapCatching { StashGraphQlClient(it).testConnection() }
                            .onSuccess {
                                statusText = context.getString(R.string.settings_connection_success, it)
                            }
                            .onFailure {
                                StashDebugLogBuffer.record("Settings", "Stash server test failed", it)
                                statusText = null
                                errorText = it.message ?: context.getString(R.string.settings_connection_failed)
                            }
                        isSaving = false
                    }
                },
                enabled = !isSaving && serverUrl.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.settings_connection_test_button)) }
            Button(
                onClick = onOpenOnboarding,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.settings_open_onboarding_button)) }
            Button(
                onClick = {
                    coroutineScope.launch {
                        repository.clearServerProfile()
                        serverUrl = ""
                        fallbackServerUrl = ""
                        apiKey = ""
                        username = ""
                        password = ""
                        authMode = SettingsServerAuthModeOption.LinkOnly
                        allowInsecureLocalApiKey = true
                        statusText = context.getString(R.string.settings_server_clear_complete)
                        errorText = null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.settings_server_clear_button)) }
        }
    }

    SettingsCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(HybridRecommendationSettingCopy.sectionTitle), style = MaterialTheme.typography.titleMedium)
            recommendationStatusText?.let { text ->
                Text(
                    text,
                    color = if (recommendationStatusIsSuccess) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
            Button(
                onClick = {
                    coroutineScope.launch {
                        recommendationStatusText = context.getString(R.string.settings_recommendation_testing)
                        recommendationStatusIsSuccess = true
                        val activeProfile = runtimeProfile
                        if (activeProfile == null) {
                            recommendationStatusText = context.getString(R.string.settings_recommendation_no_stash_server)
                            recommendationStatusIsSuccess = false
                            return@launch
                        }
                        val copy = StashPluginRecommendationStatusClient(
                            StashGraphQlClient(activeProfile),
                        ).check().toSettingsStatusCopy()
                        recommendationStatusText = copy.message
                        recommendationStatusIsSuccess = copy.isSuccess
                        if (!copy.isSuccess) {
                            StashDebugLogBuffer.record("Settings", "Hybrid recommendation status failed: ${copy.message}")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(HybridRecommendationSettingCopy.testButton)) }
        }
    }
}

internal enum class SettingsServerAuthModeOption {
    LinkOnly,
    ApiKey,
    Password,
}

internal fun SettingsServerAuthModeOption.toServerAuthMode(): StashServerAuthMode = when (this) {
    SettingsServerAuthModeOption.LinkOnly -> StashServerAuthMode.None
    SettingsServerAuthModeOption.ApiKey -> StashServerAuthMode.ApiKey
    SettingsServerAuthModeOption.Password -> StashServerAuthMode.SessionCookie
}

internal fun buildSettingsServerProfile(
    serverName: String,
    serverUrl: String,
    fallbackServerUrl: String,
    apiKey: String,
    username: String,
    password: String,
    authMode: SettingsServerAuthModeOption,
    allowInsecureLocalApiKey: Boolean,
): StashServerProfile = StashServerProfile(
    name = serverName,
    baseUrl = serverUrl,
    fallbackBaseUrl = fallbackServerUrl,
    apiKey = if (authMode == SettingsServerAuthModeOption.ApiKey) apiKey else "",
    username = if (authMode == SettingsServerAuthModeOption.Password) username else "",
    password = if (authMode == SettingsServerAuthModeOption.Password) password else "",
    authMode = authMode.toServerAuthMode(),
    allowInsecureLocalApiKey = allowInsecureLocalApiKey,
)

@Composable
internal fun SettingsServerAuthModeRow(
    selected: Boolean,
    @StringRes label: Int,
    @StringRes description: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
internal fun SecuritySettingsContent() {
    val context = LocalContext.current
    val repository = remember(context) { StashSettingsRepository(context) }
    val biometricAppLockEnabled by repository.biometricAppLockEnabled.collectAsState(
        initial = StashSettingsRepository.DEFAULT_BIOMETRIC_APP_LOCK_ENABLED,
    )
    val recentAppsPrivacyEnabled by repository.recentAppsPrivacyEnabled.collectAsState(
        initial = StashSettingsRepository.DEFAULT_RECENT_APPS_PRIVACY_ENABLED,
    )
    val availability = rememberDeviceAuthenticationAvailability()
    val coroutineScope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val authenticate = rememberDeviceAuthenticationLauncher(
        onAuthenticated = {
            coroutineScope.launch {
                repository.setBiometricAppLockEnabled(true)
                statusMessage = context.getString(R.string.settings_biometric_app_lock_enabled_status)
            }
        },
        onAuthenticationError = { message ->
            statusMessage = message.toString()
        },
    )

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
                Text(stringResource(BiometricAppLockSettingCopy.title), style = MaterialTheme.typography.titleMedium)
                Text(
                    statusMessage ?: stringResource(deviceAuthenticationAvailabilityDescriptionRes(availability)),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (availability == DeviceAuthenticationAvailability.Available) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
            Switch(
                checked = biometricAppLockEnabled,
                enabled = biometricAppLockEnabled || availability == DeviceAuthenticationAvailability.Available,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        if (availability == DeviceAuthenticationAvailability.Available) {
                            authenticate?.invoke()
                        } else {
                            statusMessage = context.getString(deviceAuthenticationAvailabilityDescriptionRes(availability))
                        }
                    } else {
                        coroutineScope.launch {
                            repository.setBiometricAppLockEnabled(false)
                            statusMessage = context.getString(R.string.settings_biometric_app_lock_disabled_status)
                        }
                    }
                },
            )
        }
    }

    SettingsSwitchCard(
        title = RecentAppsPrivacySettingCopy.title,
        description = RecentAppsPrivacySettingCopy.description,
        checked = recentAppsPrivacyEnabled,
        onCheckedChange = { enabled ->
            coroutineScope.launch {
                repository.setRecentAppsPrivacyEnabled(enabled)
            }
        },
    )
}

@Composable
internal fun PlaybackSettingsContent() {
    val context = LocalContext.current
    val repository = remember(context) { StashSettingsRepository(context) }
    val localRepository = remember(context) { StashLocalLibraryRepository(context) }
    val defaultStreamPreference by repository.defaultStreamPreference.collectAsState(
        initial = StashSettingsRepository.DEFAULT_STREAM_PREFERENCE,
    )
    val playbackEndAction by repository.playbackEndAction.collectAsState(
        initial = StashSettingsRepository.DEFAULT_PLAYBACK_END_ACTION,
    )
    val fastPlaybackHoldSpeed by repository.fastPlaybackHoldSpeed.collectAsState(
        initial = StashSettingsRepository.DEFAULT_FAST_PLAYBACK_HOLD_SPEED,
    )
    val playerSideGestureLayout by repository.playerSideGestureLayout.collectAsState(
        initial = StashSettingsRepository.DEFAULT_PLAYER_SIDE_GESTURE_LAYOUT,
    )
    val backgroundPlaybackEnabled by repository.backgroundPlaybackEnabled.collectAsState(
        initial = StashSettingsRepository.DEFAULT_BACKGROUND_PLAYBACK_ENABLED,
    )
    val pictureInPictureEnabled by repository.pictureInPictureEnabled.collectAsState(
        initial = StashSettingsRepository.DEFAULT_PICTURE_IN_PICTURE_ENABLED,
    )
    val shortsMaxDurationSeconds by repository.shortsMaxDurationSeconds.collectAsState(
        initial = StashSettingsRepository.DEFAULT_SHORTS_MAX_DURATION_SECONDS,
    )
    val subtitleLanguage by repository.subtitleLanguage.collectAsState(
        initial = StashSettingsRepository.DEFAULT_SUBTITLE_LANGUAGE,
    )
    val subtitleFontScale by repository.subtitleFontScale.collectAsState(
        initial = StashSettingsRepository.DEFAULT_SUBTITLE_FONT_SCALE,
    )
    val subtitlePosition by repository.subtitlePosition.collectAsState(
        initial = StashSettingsRepository.DEFAULT_SUBTITLE_POSITION,
    )
    val subtitleTextAlignment by repository.subtitleTextAlignment.collectAsState(
        initial = StashSettingsRepository.DEFAULT_SUBTITLE_TEXT_ALIGNMENT,
    )
    val coroutineScope = rememberCoroutineScope()
    var showShortsResetDialog by remember { mutableStateOf(false) }
    var shortsResetFeedback by remember { mutableStateOf<Int?>(null) }

    SettingsRadioGroupCard(
        title = DefaultStreamPreferenceSettingCopy.title,
        description = DefaultStreamPreferenceSettingCopy.description,
    ) {
        DefaultStreamPreferenceSettingCopy.options.forEach { option ->
            SettingsRadioRow(
                selected = defaultStreamPreference == option.preference,
                label = option.label,
                description = option.description,
                onClick = {
                    coroutineScope.launch {
                        repository.setDefaultStreamPreference(option.preference)
                    }
                },
            )
        }
    }

    SettingsRadioGroupCard(
        title = PlaybackEndActionSettingCopy.title,
        description = PlaybackEndActionSettingCopy.description,
    ) {
        PlaybackEndActionSettingCopy.options.forEach { option ->
            SettingsRadioRow(
                selected = playbackEndAction == option.action,
                label = option.label,
                description = option.description,
                onClick = {
                    coroutineScope.launch {
                        repository.setPlaybackEndAction(option.action)
                    }
                },
            )
        }
    }

    SettingsRadioGroupCard(
        title = FastPlaybackHoldSpeedSettingCopy.title,
        description = FastPlaybackHoldSpeedSettingCopy.description,
    ) {
        FastPlaybackHoldSpeedSettingCopy.options.forEach { option ->
            SettingsRadioRow(
                selected = fastPlaybackHoldSpeed == option.speedPreference,
                label = option.label,
                description = option.description,
                onClick = {
                    coroutineScope.launch {
                        repository.setFastPlaybackHoldSpeed(option.speedPreference)
                    }
                },
            )
        }
    }

    SettingsRadioGroupCard(
        title = PlayerSideGestureLayoutSettingCopy.title,
        description = PlayerSideGestureLayoutSettingCopy.description,
    ) {
        PlayerSideGestureLayoutSettingCopy.options.forEach { option ->
            SettingsRadioRow(
                selected = playerSideGestureLayout == option.layout,
                label = option.label,
                description = option.description,
                onClick = {
                    coroutineScope.launch {
                        repository.setPlayerSideGestureLayout(option.layout)
                    }
                },
            )
        }
    }

    SettingsSwitchCard(
        title = BackgroundPlaybackSettingCopy.title,
        description = BackgroundPlaybackSettingCopy.description,
        checked = backgroundPlaybackEnabled,
        onCheckedChange = { enabled ->
            coroutineScope.launch { repository.setBackgroundPlaybackEnabled(enabled) }
        },
    )

    SettingsSwitchCard(
        title = PictureInPictureSettingCopy.title,
        description = PictureInPictureSettingCopy.description,
        checked = pictureInPictureEnabled,
        onCheckedChange = { enabled ->
            coroutineScope.launch { repository.setPictureInPictureEnabled(enabled) }
        },
    )

    ShortsMaxDurationSliderCard(
        maxDurationSeconds = shortsMaxDurationSeconds,
        onMaxDurationChange = { seconds ->
            coroutineScope.launch {
                repository.setShortsMaxDurationSeconds(seconds)
            }
        },
    )

    ShortsRecommendationResetCard(
        feedback = shortsResetFeedback,
        onRequestReset = { showShortsResetDialog = true },
    )

    if (showShortsResetDialog) {
        AlertDialog(
            onDismissRequest = { showShortsResetDialog = false },
            title = { Text(stringResource(ShortsRecommendationResetSettingCopy.confirmTitle)) },
            text = { Text(stringResource(ShortsRecommendationResetSettingCopy.confirmMessage)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showShortsResetDialog = false
                        coroutineScope.launch {
                            localRepository.clearShortsRecommendationHistory()
                            shortsResetFeedback = ShortsRecommendationResetSettingCopy.success
                        }
                    },
                ) {
                    Text(stringResource(ShortsRecommendationResetSettingCopy.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showShortsResetDialog = false }) {
                    Text(stringResource(ShortsRecommendationResetSettingCopy.cancel))
                }
            },
        )
    }

    SettingsRadioGroupCard(
        title = SubtitleLanguageSettingCopy.title,
        description = SubtitleLanguageSettingCopy.description,
    ) {
        SubtitleLanguageSettingCopy.options.forEach { option ->
            SettingsRadioRow(
                selected = subtitleLanguage == option.language,
                label = option.label,
                description = option.description,
                onClick = {
                    coroutineScope.launch {
                        repository.setSubtitleLanguage(option.language)
                    }
                },
            )
        }
    }

    SettingsSubtitleFontScaleSliderCard(
        fontScale = subtitleFontScale,
        onFontScaleChange = { scale ->
            coroutineScope.launch {
                repository.setSubtitleFontScale(scale)
            }
        },
    )

    SettingsRadioGroupCard(
        title = SubtitlePositionSettingCopy.title,
        description = SubtitlePositionSettingCopy.description,
    ) {
        SubtitlePositionSettingCopy.options.forEach { option ->
            SettingsRadioRow(
                selected = subtitlePosition == option.position,
                label = option.label,
                description = option.description,
                onClick = {
                    coroutineScope.launch {
                        repository.setSubtitlePosition(option.position)
                    }
                },
            )
        }
    }

    SettingsRadioGroupCard(
        title = SubtitleTextAlignmentSettingCopy.title,
        description = SubtitleTextAlignmentSettingCopy.description,
    ) {
        SubtitleTextAlignmentSettingCopy.options.forEach { option ->
            SettingsRadioRow(
                selected = subtitleTextAlignment == option.alignment,
                label = option.label,
                description = option.description,
                onClick = {
                    coroutineScope.launch {
                        repository.setSubtitleTextAlignment(option.alignment)
                    }
                },
            )
        }
    }
}

@Composable
internal fun AppearanceSettingsContent() {
    val context = LocalContext.current
    val repository = remember(context) { StashSettingsRepository(context) }
    val themeMode by repository.themeMode.collectAsState(
        initial = StashSettingsRepository.DEFAULT_THEME_MODE,
    )
    val accentColor by repository.accentColor.collectAsState(
        initial = StashSettingsRepository.DEFAULT_ACCENT_COLOR,
    )
    val uiScale by repository.uiScale.collectAsState(
        initial = StashSettingsRepository.DEFAULT_UI_SCALE,
    )
    val uiStyle by repository.uiStyle.collectAsState(initial = StashUiStyle.default)
    val coroutineScope = rememberCoroutineScope()

    SettingsRadioGroupCard(
        title = R.string.settings_ui_style_title,
        description = R.string.settings_ui_style_description,
    ) {
        StashUiStyle.entries.forEach { style ->
            SettingsRadioRow(
                selected = uiStyle == style,
                label = when (style) {
                    StashUiStyle.SocialDark -> R.string.settings_ui_style_social_label
                    StashUiStyle.MaterialYou -> R.string.settings_ui_style_material_label
                },
                description = when (style) {
                    StashUiStyle.SocialDark -> R.string.settings_ui_style_social_description
                    StashUiStyle.MaterialYou -> R.string.settings_ui_style_material_description
                },
                onClick = { coroutineScope.launch { repository.setUiStyle(style) } },
            )
        }
    }

    SettingsRadioGroupCard(
        title = AccentColorSettingCopy.title,
        description = AccentColorSettingCopy.description,
    ) {
        AccentColorSettingCopy.options.forEach { option ->
            SettingsAccentColorRow(
                selected = accentColor == option.accentColor,
                label = option.label,
                description = option.description,
                swatchColor = stashAccentSwatch(option.accentColor),
                onClick = {
                    coroutineScope.launch {
                        repository.setAccentColor(option.accentColor)
                    }
                },
            )
        }
    }

    SettingsUiScaleSliderCard(
        uiScale = uiScale,
        onUiScaleChange = { scale ->
            coroutineScope.launch {
                repository.setUiScale(scale)
            }
        },
    )
}

@Composable
internal fun InterfaceSettingsContent() {
    val context = LocalContext.current
    val repository = remember(context) { StashSettingsRepository(context) }
    val appLanguage by repository.appLanguage.collectAsState(
        initial = StashSettingsRepository.DEFAULT_APP_LANGUAGE,
    )
    val coroutineScope = rememberCoroutineScope()

    SettingsRadioGroupCard(
        title = LanguageSettingCopy.title,
        description = LanguageSettingCopy.description,
    ) {
        LanguageSettingCopy.options.forEach { option ->
            SettingsRadioRow(
                selected = appLanguage == option.language,
                label = option.label,
                description = option.description,
                onClick = {
                    coroutineScope.launch {
                        repository.setAppLanguage(option.language)
                    }
                },
            )
        }
    }
}

@Composable
internal fun DevelopmentSettingsContent() {
    val context = LocalContext.current
    val repository = remember(context) { StashSettingsRepository(context) }
    val playerDebugOverlayEnabled by repository.playerDebugOverlayEnabled.collectAsState(
        initial = StashSettingsRepository.DEFAULT_PLAYER_DEBUG_OVERLAY_ENABLED,
    )
    val debugEntries by StashDebugLogBuffer.entries.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    var logStatus by remember { mutableStateOf<String?>(null) }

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
                Text(stringResource(PlayerDebugOverlaySettingCopy.title), style = MaterialTheme.typography.bodyLarge)
            }
            Switch(
                checked = playerDebugOverlayEnabled,
                onCheckedChange = { enabled ->
                    coroutineScope.launch {
                        repository.setPlayerDebugOverlayEnabled(enabled)
                    }
                },
            )
        }
    }

    SettingsCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(DebugLogSettingCopy.title), style = MaterialTheme.typography.titleMedium)
            if (debugEntries.isEmpty()) {
                Text(
                    stringResource(DebugLogSettingCopy.empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                debugEntries.take(30).forEach { entry ->
                    Text(
                        entry.formatForCopy(),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            logStatus?.let {
                Text(it, color = MaterialTheme.colorScheme.primary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText(
                                context.getString(R.string.settings_debug_log_clipboard_label),
                                StashDebugLogBuffer.copyText(),
                            ),
                        )
                        logStatus = context.getString(R.string.settings_debug_log_copy_complete)
                    },
                    enabled = debugEntries.isNotEmpty(),
                ) {
                    Text(stringResource(DebugLogSettingCopy.copy))
                }
                TextButton(
                    onClick = {
                        StashDebugLogBuffer.clear()
                        logStatus = context.getString(R.string.settings_debug_log_clear_complete)
                    },
                    enabled = debugEntries.isNotEmpty(),
                ) {
                    Text(stringResource(DebugLogSettingCopy.clear))
                }
            }
        }
    }
}

@Composable
internal fun SupportSettingsContent(
    availableUpdateNotice: AppUpdateNotice?,
    onUpdateNoticeChange: (AppUpdateNotice?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updateChecker = remember { AppUpdateChecker() }
    val updateInstaller = remember { AppUpdateInstaller() }
    val currentVersion = currentAppVersionName(context)
    var statusText by remember { mutableStateOf<String?>(null) }
    var updateStatusText by remember { mutableStateOf<String?>(null) }
    var isCheckingForUpdate by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }

    if (availableUpdateNotice != null) {
        SettingsActionCard(
            title = SupportSettingCopy.versionTitle,
            descriptionText = stringResource(
                R.string.settings_support_update_available,
                availableUpdateNotice.latestVersionName,
                availableUpdateNotice.currentVersionName,
            ),
            buttonText = when {
                isDownloadingUpdate -> stringResource(R.string.settings_support_update_downloading)
                availableUpdateNotice.apkAsset != null -> stringResource(R.string.settings_support_update_download_button)
                else -> stringResource(R.string.settings_support_update_open_action)
            },
            enabled = !isDownloadingUpdate,
            onClick = {
                val apkAsset = availableUpdateNotice.apkAsset
                if (apkAsset == null) {
                    statusText = openSupportUrl(context, availableUpdateNotice.releaseUrl)
                } else if (!updateInstaller.canRequestPackageInstalls(context)) {
                    updateInstaller.openUnknownAppSourcesSettings(context)
                    updateStatusText = context.getString(R.string.settings_support_update_install_permission_required)
                } else {
                    scope.launch {
                        isDownloadingUpdate = true
                        updateStatusText = context.getString(R.string.settings_support_update_downloading)
                        runCatching {
                            val apkFile = updateInstaller.downloadApk(context, apkAsset)
                            updateInstaller.launchInstaller(context, apkFile)
                        }.onSuccess {
                            updateStatusText = context.getString(R.string.settings_support_update_install_started)
                        }.onFailure {
                            updateStatusText = context.getString(R.string.settings_support_update_download_failed)
                        }
                        isDownloadingUpdate = false
                    }
                }
            },
        )
    } else {
        SettingsLinkCard(
            title = SupportSettingCopy.versionTitle,
            descriptionText = stringResource(R.string.settings_support_version_description, currentVersion),
            onClick = {
                statusText = openSupportUrl(context, SupportSettingCopy.releasesUrl)
            },
        )
    }
    SettingsActionCard(
        title = SupportSettingCopy.updateCheckTitle,
        descriptionText = updateStatusText,
        buttonText = if (isCheckingForUpdate) {
            stringResource(R.string.settings_support_update_checking)
        } else {
            stringResource(R.string.settings_support_update_check_button)
        },
        enabled = !isCheckingForUpdate,
        onClick = {
            scope.launch {
                isCheckingForUpdate = true
                updateStatusText = context.getString(R.string.settings_support_update_checking)
                runCatching { updateChecker.checkForUpdate(currentVersion) }
                    .onSuccess { notice ->
                        onUpdateNoticeChange(notice)
                        updateStatusText = if (notice != null) {
                            context.getString(
                                R.string.settings_support_update_available,
                                notice.latestVersionName,
                                notice.currentVersionName,
                            )
                        } else {
                            context.getString(R.string.settings_support_update_current, currentVersion)
                        }
                    }
                    .onFailure {
                        updateStatusText = context.getString(R.string.settings_support_update_failed)
                    }
                isCheckingForUpdate = false
            }
        },
    )
    SettingsLinkCard(
        title = SupportSettingCopy.issueTitle,
        descriptionText = null,
        onClick = {
            statusText = openSupportUrl(context, SupportSettingCopy.issuesUrl)
        },
    )
    statusText?.let {
        Text(it, color = MaterialTheme.colorScheme.error)
    }
}
