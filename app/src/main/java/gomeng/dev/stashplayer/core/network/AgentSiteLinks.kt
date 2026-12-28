package gomeng.dev.stashplayer.core.network

/** An Erome or RedGIFs link the Reddit Stash Agent (0.12.0+) downloads; [user] is set when it is a whole profile. */
data class AgentSiteLink(val user: String?) {
    val isProfile: Boolean get() = user != null
}

private val EROME_LINK = Regex("^https?://(?:www\\.)?erome\\.com/(?:a/\\w+|([^/?#]+))/?(?:[?#].*)?$", RegexOption.IGNORE_CASE)
private val REDGIFS_PROFILE = Regex("^https?://(?:\\w+\\.)?redgifs\\.com/users/([^/?#]+)/?(?:[?#].*)?$", RegexOption.IGNORE_CASE)

/** Pages of erome.com that look like a user name; the agent refuses them as well. */
private val EROME_PAGES = setOf(
    "a", "about", "contact", "dmca", "explore", "faq", "login", "logout", "privacy", "register", "search", "terms", "upload", "user",
)

/** Erome albums and users and RedGIFs users. Single RedGIFs videos stay with yt-dlp, which handles them well. */
fun agentSiteLink(url: String): AgentSiteLink? {
    val link = url.trim()
    EROME_LINK.find(link)?.let { match ->
        val user = match.groupValues[1].ifEmpty { null }
        return AgentSiteLink(user).takeIf { user?.lowercase() !in EROME_PAGES }
    }
    return REDGIFS_PROFILE.find(link)?.let { AgentSiteLink(it.groupValues[1]) }
}
