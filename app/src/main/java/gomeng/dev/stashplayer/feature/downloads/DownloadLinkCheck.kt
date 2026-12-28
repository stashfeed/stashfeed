package gomeng.dev.stashplayer.feature.downloads

import gomeng.dev.stashplayer.core.network.AgentSiteCheck
import gomeng.dev.stashplayer.core.network.DownloaderMetadata
import gomeng.dev.stashplayer.core.network.RedditPostResolver
import gomeng.dev.stashplayer.core.network.RedditStashAgent
import gomeng.dev.stashplayer.core.network.RedditStashAgentClient
import gomeng.dev.stashplayer.core.network.StashServerAdminClient
import gomeng.dev.stashplayer.core.network.StashDownloaderClient
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashLibraryLinks
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.agentSiteLink
import gomeng.dev.stashplayer.core.network.cleanSourceUrl
import gomeng.dev.stashplayer.core.network.isDirectImageUrl
import gomeng.dev.stashplayer.core.network.isRedditPostLink
import gomeng.dev.stashplayer.core.network.redditPostId

/** Something in the library that already has a link as its source. */
data class LibraryMatch(val sceneId: String? = null, val imageId: String? = null, val galleryId: String? = null)

/**
 * What "Check link" found: details for the form, the number of images (0 for a video or unknown), any library
 * match, and whether the Reddit Stash Agent will download it.
 */
data class DownloadLinkCheck(
    val metadata: DownloaderMetadata,
    val imageCount: Int,
    val duplicate: LibraryMatch?,
    val viaRedditAgent: Boolean = false,
    /** Set for Erome and RedGIFs links the agent downloads: how much is there and how much is new. */
    val site: AgentSiteCheck? = null,
    /** The agent downloads this video, so a performer can be chosen or created for it. */
    val videoViaAgent: Boolean = false,
)

internal const val SITE_LINK_NEEDS_AGENT =
    "Erome and RedGIFs profiles are downloaded by the Reddit Stash Agent. Install its container and enable its plugin in Stash."

/** Whatever the library holds with [url] as its source: a scene, a gallery or an image. */
internal suspend fun findInLibrary(links: StashLibraryLinks, url: String): LibraryMatch? {
    val source = cleanSourceUrl(url)
    return links.findSceneIdByUrl(source)?.let { LibraryMatch(sceneId = it) }
        ?: links.findGalleryIdByUrl(source)?.let { LibraryMatch(galleryId = it) }
        ?: links.findImageIdByUrl(source)?.let { LibraryMatch(imageId = it) }
}

/**
 * Looks at a link before downloading: a Reddit image or gallery post is read on the phone, a direct image link is
 * taken as it is, anything else goes to yt-dlp on the server. Then checks whether the library already has it.
 */
suspend fun checkDownloadLink(profile: StashServerProfile, link: String): DownloadLinkCheck {
    val graph = StashGraphQlClient(profile)
    val links = StashLibraryLinks(graph)
    val source = cleanSourceUrl(link)
    // The Reddit Stash Agent downloads Reddit posts with its login; its details only come with the download.
    val siteLink = agentSiteLink(link)
    val agentInstalled = (siteLink != null || isRedditPostLink(link)) &&
        runCatching { StashServerAdminClient(graph).plugins().any { it.id == RedditStashAgent.PLUGIN_ID && it.enabled } }.getOrDefault(false)
    if (siteLink != null) {
        if (!agentInstalled) error(SITE_LINK_NEEDS_AGENT)
        val site = RedditStashAgentClient(StashServerAdminClient(graph)).checkSiteLink(source)
        return DownloadLinkCheck(
            metadata = DownloaderMetadata(site.title, site.user, null, null, site.thumbnailUrl, emptyList(), emptyList()),
            imageCount = site.images?.takeIf { !siteLink.isProfile } ?: 0,
            duplicate = if (siteLink.isProfile || site.newPosts > 0) null else findInLibrary(links, link),
            site = site,
        )
    }
    if (agentInstalled) {
        return DownloadLinkCheck(
            metadata = DownloaderMetadata(null, null, null, null, null, emptyList(), emptyList()),
            imageCount = 0,
            duplicate = findInLibrary(links, link),
            viaRedditAgent = true,
        )
    }
    val postLookup = redditPostId(link)?.let { runCatching { RedditPostResolver().imagePost(link) } }
    val post = postLookup?.getOrNull()
    return when {
        post != null -> DownloadLinkCheck(
            metadata = DownloaderMetadata(
                title = post.title,
                uploader = listOfNotNull(post.author?.let { "u/$it" }, post.subreddit?.let { "r/$it" }).joinToString(" · ").ifBlank { null },
                durationSeconds = null,
                height = null,
                thumbnailUrl = post.imageUrls.first(),
                performers = emptyList(),
                tags = emptyList(),
            ),
            imageCount = post.imageUrls.size,
            duplicate = if (post.imageUrls.size > 1) {
                links.findGalleryIdByUrl(source)?.let { LibraryMatch(galleryId = it) }
            } else {
                links.findImageIdByUrl(source)?.let { LibraryMatch(imageId = it) }
            },
        )
        isDirectImageUrl(link) -> DownloadLinkCheck(
            metadata = DownloaderMetadata(
                title = null,
                uploader = null,
                durationSeconds = null,
                height = null,
                thumbnailUrl = link,
                performers = emptyList(),
                tags = emptyList(),
            ),
            imageCount = 1,
            duplicate = links.findImageIdByUrl(source)?.let { LibraryMatch(imageId = it) },
        )
        downloadsWithAgent(graph, StashDownloaderClient(graph), link) -> {
            val check = RedditStashAgentClient(StashServerAdminClient(graph)).checkVideoLink(source)
            DownloadLinkCheck(
                metadata = check.metadata,
                videoViaAgent = true,
                imageCount = if (isDirectImageUrl(link)) 1 else 0,
                duplicate = when {
                    check.sceneId != null -> LibraryMatch(sceneId = check.sceneId)
                    check.imageId != null -> LibraryMatch(imageId = check.imageId)
                    else -> null
                },
            )
        }
        else -> {
            val downloader = StashDownloaderClient(graph)
            val metadata = try {
                downloader.extractMetadata(link, downloader.settings())
            } catch (failure: Exception) {
                val refusal = postLookup?.exceptionOrNull()?.message ?: throw failure
                error("$refusal. yt-dlp could not read it either: ${failure.message}")
            }
            DownloadLinkCheck(
                metadata = metadata,
                imageCount = 0,
                duplicate = links.findSceneIdByUrl(source)?.let { LibraryMatch(sceneId = it) },
            )
        }
    }
}
