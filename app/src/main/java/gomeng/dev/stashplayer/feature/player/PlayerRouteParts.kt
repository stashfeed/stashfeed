package gomeng.dev.stashplayer.feature.player

import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import androidx.compose.runtime.CompositionLocalProvider
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.util.Rational
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.session.MediaSession
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteConfirmationState
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteResult
import gomeng.dev.stashplayer.core.model.SimilarSceneRecommendation
import gomeng.dev.stashplayer.core.model.SimilarVideosRecommendationSource
import gomeng.dev.stashplayer.core.network.StashSenseAvailability
import gomeng.dev.stashplayer.core.network.GraphQlStashStreamResolver
import gomeng.dev.stashplayer.core.network.ResolvedStashStreamCandidate
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashJobStatus
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashStreamPreference
import gomeng.dev.stashplayer.core.network.StashTagFailureGuidance
import gomeng.dev.stashplayer.core.network.StashTagPrediction
import gomeng.dev.stashplayer.core.network.StashTagSuggestionResult
import gomeng.dev.stashplayer.core.network.STASH_TAG_DEFAULT_REVIEW_THRESHOLD
import gomeng.dev.stashplayer.core.network.STASH_TAG_MAX_REVIEW_THRESHOLD
import gomeng.dev.stashplayer.core.network.STASH_TAG_MIN_REVIEW_THRESHOLD
import gomeng.dev.stashplayer.core.network.normalizeStashTagReviewThreshold
import gomeng.dev.stashplayer.core.network.classifyStashTagFailureForGuidance
import gomeng.dev.stashplayer.core.network.excludeStashTagPrediction
import gomeng.dev.stashplayer.core.network.selectStashTagPredictionsForReview
import gomeng.dev.stashplayer.core.network.StashStreamSourceCategory
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.StashStream
import gomeng.dev.stashplayer.core.network.buildSimilarScenesRepository
import gomeng.dev.stashplayer.core.network.findStashSpriteAtTime
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.network.spritePreviewHeadersFor
import gomeng.dev.stashplayer.core.player.AspectRatioMode
import gomeng.dev.stashplayer.core.player.allowsPlayerPresentationModeChanges
import gomeng.dev.stashplayer.core.player.BrightnessController
import gomeng.dev.stashplayer.core.player.FastPlaybackHoldSpeedPreference
import gomeng.dev.stashplayer.core.player.PLAYER_CONTROLS_AUTO_HIDE_MS
import gomeng.dev.stashplayer.core.player.PlaybackEndAction
import gomeng.dev.stashplayer.core.player.PlaybackOrientationMode
import gomeng.dev.stashplayer.core.player.PlayerAutoAdvanceDecision
import gomeng.dev.stashplayer.core.player.PlayerBackAction
import gomeng.dev.stashplayer.core.player.PlayerNextAction
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.player.PlayerPlaybackUiStatus
import gomeng.dev.stashplayer.core.player.PlayerPresentationDragRelease
import gomeng.dev.stashplayer.core.player.PlayerPresentationDragUpdate
import gomeng.dev.stashplayer.core.player.PlayerPresentationMode
import gomeng.dev.stashplayer.core.player.PlayerFastPlaybackHoldState
import gomeng.dev.stashplayer.core.player.PlayerGestureExclusionBounds
import gomeng.dev.stashplayer.core.player.PlayerInfoDrawerState
import gomeng.dev.stashplayer.core.player.PlayerPlaylistDrawerHostScope
import gomeng.dev.stashplayer.core.player.PlayerPresentationRouteState
import gomeng.dev.stashplayer.core.player.PlayerPictureInPictureAspectRatio
import gomeng.dev.stashplayer.core.player.PlayerPreviousAction
import gomeng.dev.stashplayer.core.player.PlayerRatingState
import gomeng.dev.stashplayer.core.player.PlayerSideGestureLayout
import gomeng.dev.stashplayer.core.player.PlayerSimilarRecommendationsRequestKey
import gomeng.dev.stashplayer.core.player.PlayerSimilarRecommendationsRequestState
import gomeng.dev.stashplayer.core.player.PlayerResumeSaveEffectState
import gomeng.dev.stashplayer.core.player.PlayerResumeSaveReason
import gomeng.dev.stashplayer.core.player.PlayerResumeSyncPolicy
import gomeng.dev.stashplayer.core.player.PlayerSceneAddPlaySyncPolicy
import gomeng.dev.stashplayer.core.player.PlayerSceneAddPlaySyncState
import gomeng.dev.stashplayer.core.player.PlayerStreamFallbackDecision
import gomeng.dev.stashplayer.core.player.PlayerStreamSelectionController
import gomeng.dev.stashplayer.core.player.PlayerStreamSourceCandidateLabel
import gomeng.dev.stashplayer.core.player.StashPictureInPictureActionHandler
import gomeng.dev.stashplayer.core.player.StashPictureInPictureController
import gomeng.dev.stashplayer.core.player.StashPictureInPictureRequest
import gomeng.dev.stashplayer.core.player.StashPlayerController
import gomeng.dev.stashplayer.core.player.StashPlaybackSessionRegistry
import gomeng.dev.stashplayer.core.player.StashPlaybackSessionService
import gomeng.dev.stashplayer.core.player.SubtitleLanguagePreference
import gomeng.dev.stashplayer.core.player.SubtitlePosition
import gomeng.dev.stashplayer.core.player.SubtitleTextAlignment
import gomeng.dev.stashplayer.core.player.VolumeController
import gomeng.dev.stashplayer.core.player.applyPlayerPlaylistDeleteResult
import gomeng.dev.stashplayer.core.player.buildPlayerPlaylistUiItems
import gomeng.dev.stashplayer.core.player.buildPlayerOverlayQuickActionStates
import gomeng.dev.stashplayer.core.player.buildPlayerPresentationMotionState
import gomeng.dev.stashplayer.core.player.buildPlayerOverlayTitle
import gomeng.dev.stashplayer.core.player.appendSimilarSceneToPlaybackQueue
import gomeng.dev.stashplayer.core.player.buildPlayerDebugInfoUiState
import gomeng.dev.stashplayer.core.player.buildPlayerInfoDrawerContentState
import gomeng.dev.stashplayer.core.player.buildResumePlaybackPromptState
import gomeng.dev.stashplayer.core.player.buildPlayerStreamPreferenceOptions
import gomeng.dev.stashplayer.core.player.buildPlayerStreamSourceOptions
import gomeng.dev.stashplayer.core.player.buildSingleScenePlaybackQueue
import gomeng.dev.stashplayer.core.player.canShowPlayerPlaylistAction
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.player.playerDebugOverlayText
import gomeng.dev.stashplayer.core.player.playerAspectRatioHudText
import gomeng.dev.stashplayer.core.player.playerPlaybackInfoLoadStartLogMessage
import gomeng.dev.stashplayer.core.player.playerPlaybackInfoLoadSuccessLogMessage
import gomeng.dev.stashplayer.core.player.playerPlaybackSpeedHudText
import gomeng.dev.stashplayer.core.player.resolvePlayerPictureInPictureAspectRatio
import gomeng.dev.stashplayer.core.player.playerSimilarRecommendationClickLogMessage
import gomeng.dev.stashplayer.core.player.playerSimilarRecommendationQueueLogMessage
import gomeng.dev.stashplayer.core.player.playerSimilarRecommendationsLoadedLogMessage
import gomeng.dev.stashplayer.core.player.playerSimilarRecommendationsRequestStartLogMessage
import gomeng.dev.stashplayer.core.player.removePlayerPlaylistItem
import gomeng.dev.stashplayer.core.player.reorderPlayerPlaylistItem
import gomeng.dev.stashplayer.core.player.selectSimilarSceneForPlayback
import gomeng.dev.stashplayer.core.player.PlayerTransportController
import gomeng.dev.stashplayer.core.player.PlayerWatchPageController
import gomeng.dev.stashplayer.core.player.StashTagResourceGenerationTerminalAction
import gomeng.dev.stashplayer.core.player.resolvePlayerPlaylistDrawerPresentationPolicy
import gomeng.dev.stashplayer.core.player.resolvePlayerPresentationOverlayAlpha
import gomeng.dev.stashplayer.core.player.resolvePlayerResumeStartPositionMs
import gomeng.dev.stashplayer.core.player.sanitizePlaybackErrorText
import gomeng.dev.stashplayer.core.player.shouldAutoHidePlayerControls
import gomeng.dev.stashplayer.core.player.shouldAutoFallbackPlaybackSource
import gomeng.dev.stashplayer.core.player.shouldExitPlayerFromFullscreenBack
import gomeng.dev.stashplayer.core.player.shouldHidePlayerSystemBars
import gomeng.dev.stashplayer.core.player.shouldPausePlayerForLifecycleStop
import gomeng.dev.stashplayer.core.player.shouldExposePictureInPictureButton
import gomeng.dev.stashplayer.core.player.shouldRequestSimilarRecommendationsForWatchPage
import gomeng.dev.stashplayer.core.player.shouldPromptForPlayerResumePosition
import gomeng.dev.stashplayer.core.player.markSimilarRecommendationsRequestCancelled
import gomeng.dev.stashplayer.core.player.markSimilarRecommendationsRequestCompleted
import gomeng.dev.stashplayer.core.player.markSimilarRecommendationsRequestStarted
import gomeng.dev.stashplayer.core.player.nextPlayerMediaSessionId
import gomeng.dev.stashplayer.core.player.nextPlaybackOrientationMode
import gomeng.dev.stashplayer.core.player.playerPlaybackOrientationHudText
import gomeng.dev.stashplayer.core.player.togglePlayerLockState
import gomeng.dev.stashplayer.core.player.subtitleTrackLanguageCode
import gomeng.dev.stashplayer.core.player.toPlayerSceneCardModel
import gomeng.dev.stashplayer.core.ui.components.SceneBulkDeleteConfirmationDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.ui.i18n.stashString

internal suspend fun waitForStashTagResourceGeneration(
    client: StashGraphQlClient,
    jobId: String,
): StashJobStatus {
    repeat(STASH_TAG_RESOURCE_GENERATION_MAX_POLLS) { attempt ->
        val status = client.findJobStatus(jobId)
        val action = PlayerWatchPageController.resolveStashTagResourceGenerationTerminalAction(status)
        if (action != StashTagResourceGenerationTerminalAction.KeepPolling) return status
        if (attempt < STASH_TAG_RESOURCE_GENERATION_MAX_POLLS - 1) {
            delay(STASH_TAG_RESOURCE_GENERATION_POLL_INTERVAL_MS)
        }
    }
    error("Stash metadata generation job timed out")
}

@Composable
internal fun StashTagDialog(
    state: StashTagDialogState,
    onDismiss: () -> Unit,
    onThresholdChange: (Float) -> Unit,
    onRemovePrediction: (String) -> Unit,
    onGenerateResourcesAndRetry: () -> Unit,
    onApply: (List<StashTagPrediction>) -> Unit,
) {
    when (state) {
        StashTagDialogState.Hidden -> Unit
        StashTagDialogState.Loading -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stashString(R.string.player_stash_tag_action_label)) },
            text = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator()
                    Text(stashString(R.string.player_stash_tag_loading_message))
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stashString(R.string.player_stash_tag_dismiss_button)) }
            },
        )
        is StashTagDialogState.Error -> {
            val isMissingResources = state.guidance == StashTagFailureGuidance.MissingGeneratedResources
            val generationRunning = state.resourceGenerationState == StashTagResourceGenerationState.Running
            AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                    Text(
                        stashString(
                            if (isMissingResources) {
                                R.string.player_stash_tag_missing_resources_title
                            } else {
                                R.string.player_stash_tag_error_title
                            },
                        ),
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (isMissingResources) {
                                stashString(R.string.player_stash_tag_missing_resources_message)
                            } else {
                                state.message.ifBlank { stashString(R.string.player_stash_tag_generic_error) }
                            },
                        )
                        if (generationRunning) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator()
                                Text(stashString(R.string.player_stash_tag_generating_resources_message))
                            }
                        } else if (state.resourceGenerationState == StashTagResourceGenerationState.Failed) {
                            Text(
                                stashString(
                                    R.string.player_stash_tag_generate_resources_failed_message,
                                    state.message.ifBlank { stashString(R.string.player_stash_tag_generic_error) },
                                ),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    if (isMissingResources) {
                        TextButton(
                            enabled = !generationRunning,
                            onClick = onGenerateResourcesAndRetry,
                        ) { Text(stashString(R.string.player_stash_tag_generate_resources_button)) }
                    } else {
                        TextButton(onClick = onDismiss) { Text(stashString(R.string.player_stash_tag_ok_button)) }
                    }
                },
                dismissButton = {
                    if (isMissingResources) {
                        TextButton(
                            enabled = !generationRunning,
                            onClick = onDismiss,
                        ) { Text(stashString(R.string.player_stash_tag_dismiss_button)) }
                    }
                },
            )
        }
        is StashTagDialogState.Review -> {
            val selectedPredictions = selectStashTagPredictionsForReview(
                predictions = state.result.predictions,
                threshold = state.threshold,
                excludedTagNames = state.excludedTagNames,
            )
            AlertDialog(
                onDismissRequest = { if (!state.applying) onDismiss() },
                title = { Text(stashString(R.string.player_stash_tag_action_label)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stashString(R.string.player_stash_tag_review_message))
                        Text(stashString(R.string.player_stash_tag_threshold_label, (state.threshold * 100).roundToInt()))
                        Slider(
                            value = state.threshold,
                            onValueChange = { value ->
                                onThresholdChange(normalizeStashTagReviewThreshold(value))
                            },
                            valueRange = STASH_TAG_MIN_REVIEW_THRESHOLD..STASH_TAG_MAX_REVIEW_THRESHOLD,
                            steps = 8,
                            enabled = !state.applying,
                        )
                        if (state.result.predictions.isEmpty()) {
                            Text(stashString(R.string.player_stash_tag_no_predictions))
                        } else if (selectedPredictions.isEmpty()) {
                            Text(stashString(R.string.player_stash_tag_none_at_threshold))
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                selectedPredictions.forEach { prediction ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stashString(
                                                R.string.player_stash_tag_candidate_label,
                                                prediction.name,
                                                (prediction.probability * 100).roundToInt(),
                                            ),
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            enabled = !state.applying,
                                            onClick = { onRemovePrediction(prediction.name) },
                                        ) {
                                            Text(stashString(R.string.player_stash_tag_remove_candidate_button))
                                        }
                                    }
                                }
                            }
                        }
                        state.errorMessage?.takeIf { it.isNotBlank() }?.let { message ->
                            Text(
                                text = message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !state.applying && selectedPredictions.isNotEmpty(),
                        onClick = { onApply(selectedPredictions) },
                    ) {
                        Text(
                            if (state.applying) {
                                stashString(R.string.player_stash_tag_applying_button)
                            } else {
                                stashString(R.string.player_stash_tag_apply_button)
                            },
                        )
                    }
                },
                dismissButton = {
                    TextButton(enabled = !state.applying, onClick = onDismiss) {
                        Text(stashString(R.string.settings_server_metadata_scan_cancel_button))
                    }
                },
            )
        }
    }
}

@Composable
internal fun ResumePlaybackPrompt(
    resumePositionMs: Long,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = buildResumePlaybackPromptState(
        resumePositionMs = resumePositionMs,
        restartLabel = stashString(R.string.auto_kr_0489),
    )
    Column(
        modifier = modifier
            .padding(24.dp)
            .widthIn(max = 360.dp)
            .background(StashColors.ScrimStrong, MaterialTheme.shapes.medium)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stashString(R.string.auto_kr_0488),
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = formatPlayerPosition(resumePositionMs),
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onRestart) {
                Text(state.restartLabel)
            }
            if (state.showResumeButton) {
                Button(onClick = onResume) {
                    Text(stashString(R.string.auto_kr_0059))
                }
            }
        }
    }
}

@Composable
internal fun PlayerLoadingMessage(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator()
            Text(message, color = Color.White)
        }
    }
}

@Composable
internal fun PlayerActionMessage(
    message: String,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(message, color = Color.White, style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPrimaryAction) {
                    Text(primaryActionLabel)
                }
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    OutlinedButton(onClick = onSecondaryAction) {
                        Text(secondaryActionLabel)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlayerSystemBarsEffect(
    activity: Activity?,
    hideSystemBars: Boolean,
) {
    DisposableEffect(activity, hideSystemBars) {
        val window = activity?.window
        val decorView = window?.decorView
        val controller = if (window != null && decorView != null) {
            WindowInsetsControllerCompat(window, decorView)
        } else {
            null
        }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hideSystemBars) {
            controller?.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.statusBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.statusBars())
        }
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun PlayerPictureInPictureAspectRatio.toAndroidRational(): Rational =
    Rational(width, height)
