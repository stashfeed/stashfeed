package gomeng.dev.stashplayer.feature.review

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import gomeng.dev.stashplayer.core.network.PerformerReviewSettings
import gomeng.dev.stashplayer.core.network.ReviewGroup
import gomeng.dev.stashplayer.core.network.ReviewMagnet
import gomeng.dev.stashplayer.core.network.ReviewSummary
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import javax.inject.Inject

/**
 * State of the performer review that should survive rotation and leaving the screen: the open tab and performer,
 * the last summary and the progress of this session.
 */
@HiltViewModel
class PerformerReviewViewModel @Inject constructor(
    @ApplicationContext context: Context,
    val stashSettings: StashSettingsRepository,
) : ViewModel() {
    val reviewSettings = PerformerReviewSettings(context)

    var tab by mutableStateOf(ReviewTab.Open)
    var reload by mutableIntStateOf(0)
    var magnetReload by mutableIntStateOf(0)
    var summary by mutableStateOf<ReviewSummary?>(null)
    var error by mutableStateOf<String?>(null)
    var needsKey by mutableStateOf(false)
    var openGroup by mutableStateOf<ReviewGroup?>(null)
    var openMagnet by mutableStateOf<ReviewMagnet?>(null)
    var doneInSession by mutableIntStateOf(0)
}
