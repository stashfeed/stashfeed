package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration

/** Width of the pane a screen sits in on wide windows (list or detail); null when it fills the window. */
val LocalStashPaneWidthDp = compositionLocalOf<Int?> { null }

/** The width a screen really has: its pane on wide windows, else the window. */
@Composable
fun stashAvailableWidthDp(): Int = LocalStashPaneWidthDp.current ?: LocalConfiguration.current.screenWidthDp
