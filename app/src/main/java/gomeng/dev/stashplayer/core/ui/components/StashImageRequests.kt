package gomeng.dev.stashplayer.core.ui.components

import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest

/** Adds HTTP headers (e.g. the Stash ApiKey) to an image request; nothing when [headers] is empty. */
fun ImageRequest.Builder.stashHeaders(headers: Map<String, String>): ImageRequest.Builder =
    if (headers.isEmpty()) this else httpHeaders(NetworkHeaders.Builder().apply { headers.forEach { (k, v) -> set(k, v) } }.build())
