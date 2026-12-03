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



object SettingsDestinations {
    const val Root = "settings"
    const val Server = "settings/server"
    const val Tasks = "settings/tasks"
    const val Security = "settings/security"
    const val Playback = "settings/playback"
    const val Appearance = "settings/appearance"
    const val Interface = "settings/interface"
    const val Development = "settings/development"
    const val Support = "settings/support"

    fun isSettingsRoute(route: String?): Boolean = route == Root || route?.startsWith("$Root/") == true
}

enum class SettingsSection(
    val route: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
) {
    Server(
        SettingsDestinations.Server,
        R.string.settings_category_server_title,
        R.string.settings_category_server_description,
    ),
    Tasks(
        SettingsDestinations.Tasks,
        R.string.settings_category_tasks_title,
        R.string.settings_category_tasks_description,
    ),
    Security(
        SettingsDestinations.Security,
        R.string.settings_category_security_title,
        R.string.settings_category_security_description,
    ),
    Playback(
        SettingsDestinations.Playback,
        R.string.settings_category_playback_title,
        R.string.settings_category_playback_description,
    ),
    Appearance(
        SettingsDestinations.Appearance,
        R.string.settings_category_appearance_title,
        R.string.settings_category_appearance_description,
    ),
    Interface(
        SettingsDestinations.Interface,
        R.string.settings_category_interface_title,
        R.string.settings_category_interface_description,
    ),
    Support(
        SettingsDestinations.Support,
        R.string.settings_category_support_title,
        R.string.settings_category_support_description,
    ),
    Development(
        SettingsDestinations.Development,
        R.string.settings_category_development_title,
        R.string.settings_category_development_description,
    );
}

@Composable
fun SettingsRoute(
    isFoldLikeLayout: Boolean,
    hasAvailableUpdate: Boolean = false,
    onOpenSection: (String) -> Unit,
    onNavigateBack: (() -> Unit)? = null,
) {
    SettingsScreenScaffold(
        title = stringResource(R.string.settings_title),
        isFoldLikeLayout = isFoldLikeLayout,
        onNavigateBack = onNavigateBack,
    ) {
        StashListGroup {
            val sections = SettingsListCopy.sections
            sections.forEachIndexed { index, section ->
                StashListRow(
                    title = stringResource(section.title),
                    supporting = stringResource(section.description),
                    showBadge = hasAvailableUpdate && section == SettingsSection.Support,
                    showDivider = index != sections.lastIndex,
                    onClick = { onOpenSection(section.route) },
                )
            }
        }
    }
}

@Composable
fun SettingsDetailRoute(
    section: SettingsSection,
    isFoldLikeLayout: Boolean,
    availableUpdateNotice: AppUpdateNotice? = null,
    onUpdateNoticeChange: (AppUpdateNotice?) -> Unit = {},
    onNavigateBack: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenDownloads: () -> Unit = {},
) {
    SettingsScreenScaffold(
        title = stringResource(section.title),
        isFoldLikeLayout = isFoldLikeLayout,
        onNavigateBack = onNavigateBack,
    ) {
        when (section) {
            SettingsSection.Server -> ServerSettingsContent(onOpenOnboarding = onOpenOnboarding)
            SettingsSection.Tasks -> ServerTasksContent(onOpenDownloads = onOpenDownloads)
            SettingsSection.Security -> SecuritySettingsContent()
            SettingsSection.Playback -> PlaybackSettingsContent()
            SettingsSection.Appearance -> AppearanceSettingsContent()
            SettingsSection.Interface -> InterfaceSettingsContent()
            SettingsSection.Development -> DevelopmentSettingsContent()
            SettingsSection.Support -> SupportSettingsContent(
                availableUpdateNotice = availableUpdateNotice,
                onUpdateNoticeChange = onUpdateNoticeChange,
            )
        }
    }
}

/** Settings pages: the shared top bar with back, then a scrolling column of cards. */
@Composable
internal fun SettingsScreenScaffold(
    title: String,
    isFoldLikeLayout: Boolean,
    onNavigateBack: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        StashTopBar(
            title = title,
            navigation = onNavigateBack?.let { back ->
                {
                    IconButton(onClick = back) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.settings_back_button))
                    }
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isFoldLikeLayout) StashSpacing.ScreenHorizontalExpanded else StashSpacing.ScreenHorizontalCompact)
                .padding(top = StashSpace.S, bottom = StashSpacing.BottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(StashSpace.M),
            content = content,
        )
    }
}

/** The card every setting sits on: the first surface step, the card radius, no shadow. */
@Composable
internal fun SettingsCard(
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(StashRadius.M)
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    if (onClick != null) {
        Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = shape, colors = colors, content = content)
    } else {
        Card(modifier = Modifier.fillMaxWidth(), shape = shape, colors = colors, content = content)
    }
}
