package gomeng.dev.stashplayer.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** The library ("You") screen and the queue screen: favorites, history, queue and the server, all from the singletons. */
@HiltViewModel
class LibraryViewModel @Inject constructor(
    val repository: StashLocalLibraryRepository,
    settings: StashSettingsRepository,
) : ViewModel() {
    val profile: StateFlow<StashServerProfile?> = settings.serverProfile.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val queueScenes: StateFlow<List<SceneCardModel>> = repository.queueScenes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val favoriteScenes: StateFlow<List<SceneCardModel>> = repository.favoriteScenes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val historyScenes: StateFlow<List<SceneCardModel>> = repository.playbackHistoryScenes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
