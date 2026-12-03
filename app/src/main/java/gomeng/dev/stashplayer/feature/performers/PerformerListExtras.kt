package gomeng.dev.stashplayer.feature.performers

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.graphQlData
import gomeng.dev.stashplayer.core.network.optNullableString
import gomeng.dev.stashplayer.core.ui.designsystem.StashHaptic
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.rememberStashHaptics
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressable
import gomeng.dev.stashplayer.core.ui.i18n.stashString

/** Letters of the A–Z index; "#" stands for names that start with a digit or a sign. */
val PerformerIndexLetters: List<Char> = listOf('#') + ('A'..'Z')

/** The index letter a name belongs to. */
fun performerIndexLetter(name: String): Char {
    val first = name.trim().firstOrNull()?.uppercaseChar() ?: return '#'
    val plain = java.text.Normalizer.normalize(first.toString(), java.text.Normalizer.Form.NFD).first()
    return if (plain in 'A'..'Z') plain else '#'
}

/** Position of the first name at or after [letter] in a name-sorted list, or null if not loaded yet. */
fun firstIndexAtOrAfter(names: List<String>, letter: Char): Int? {
    if (letter == '#') return if (names.isEmpty()) null else 0
    val index = names.indexOfFirst { name -> performerIndexLetter(name).let { it != '#' && it >= letter } }
    return index.takeIf { it >= 0 }
}

/** Slim A–Z strip on the right edge: tap or slide to a letter. Shows the letter big while you touch it. */
@Composable
internal fun PerformerAlphabetRail(onLetter: (Char) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberStashHaptics()
    var active by remember { mutableStateOf<Char?>(null) }
    var heightPx by remember { mutableStateOf(1f) }
    fun letterAt(y: Float): Char {
        val index = ((y / heightPx) * PerformerIndexLetters.size).toInt().coerceIn(0, PerformerIndexLetters.lastIndex)
        return PerformerIndexLetters[index]
    }
    fun pick(letter: Char) {
        if (letter != active) {
            active = letter
            haptics.tick()
            onLetter(letter)
        }
    }
    Box(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(24.dp)
                .pointerInput(Unit) {
                    heightPx = size.height.toFloat()
                    detectTapGestures(onPress = { offset ->
                        pick(letterAt(offset.y))
                        tryAwaitRelease()
                        active = null
                    })
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { pick(letterAt(it.y)) },
                        onVerticalDrag = { change, _ -> change.consume(); pick(letterAt(change.position.y)) },
                        onDragEnd = { active = null },
                        onDragCancel = { active = null },
                    )
                },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PerformerIndexLetters.forEach { letter ->
                Text(
                    letter.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (letter == active) FontWeight.Bold else FontWeight.Medium,
                    color = if (letter == active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        active?.let { letter ->
            Text(
                letter.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(end = 48.dp)
                    .size(56.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(StashRadius.M))
                    .padding(top = 8.dp),
            )
        }
    }
}

data class RecentPerformer(val id: String, val name: String, val imageUrl: String?)

/** Performers whose scenes you played most recently (needs a Stash version that sorts by last play). */
suspend fun StashGraphQlClient.recentlyPlayedPerformers(limit: Int = 15): List<RecentPerformer> {
    val gql = """
        query RecentPerformers(${'$'}filter: FindFilterType, ${'$'}pf: PerformerFilterType) {
          findPerformers(filter: ${'$'}filter, performer_filter: ${'$'}pf) { performers { id name image_path } }
        }
    """
    val vars = mapOf(
        "filter" to mapOf("per_page" to limit, "sort" to "last_played_at", "direction" to "DESC"),
        "pf" to mapOf("play_count" to mapOf("value" to 0, "modifier" to "GREATER_THAN")),
    )
    val list = graphQlData(executeRaw(gql, vars)).optJSONObject("findPerformers")?.optJSONArray("performers") ?: return emptyList()
    return (0 until list.length()).mapNotNull { list.optJSONObject(it) }.mapNotNull { p ->
        RecentPerformer(
            id = p.optNullableString("id") ?: return@mapNotNull null,
            name = p.optNullableString("name") ?: return@mapNotNull null,
            imageUrl = p.optNullableString("image_path"),
        )
    }
}

/** "Recently watched": round avatars like stories; hidden when empty or unsupported. */
@Composable
internal fun RecentPerformersRow(profile: StashServerProfile?, onOpenPerformer: (String) -> Unit) {
    var performers by remember(profile) { mutableStateOf<List<RecentPerformer>>(emptyList()) }
    LaunchedEffect(profile) {
        val active = profile ?: return@LaunchedEffect
        performers = runCatching { StashGraphQlClient(active).recentlyPlayedPerformers() }.getOrDefault(emptyList())
    }
    if (performers.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stashString(R.string.performers_recently_watched), style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(performers, key = { it.id }) { performer ->
                Column(
                    modifier = Modifier.width(68.dp).stashPressable(haptic = StashHaptic.None) { onOpenPerformer(performer.id) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PerformerImage(
                        name = performer.name,
                        imageUrl = performer.imageUrl,
                        serverProfile = profile,
                        shape = CircleShape,
                        modifier = Modifier.size(60.dp),
                    )
                    Text(
                        performer.name,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
