package gomeng.dev.stashplayer.feature.performers

import gomeng.dev.stashplayer.core.network.DownloaderProgress
import gomeng.dev.stashplayer.core.network.OnlineVideo
import gomeng.dev.stashplayer.feature.downloads.DownloadPhase
import gomeng.dev.stashplayer.feature.downloads.StashDownload
import org.junit.Assert.assertEquals
import org.junit.Test

class OnlineVideoStatusTest {
    private val link = "https://xhamster.com/videos/one-xhA1"
    private val free = OnlineVideo("xhA1", "One", link, link)
    private val paid = OnlineVideo("s1", "One", "https://studio.example/1", null)
    private fun download(phase: DownloadPhase, sceneId: String? = null, percent: Float? = null) =
        StashDownload("d", link, "One", "best", phase = phase, sceneId = sceneId, progress = percent?.let { DownloaderProgress(it, null, null, null, null) })

    private fun status(video: OnlineVideo, scene: String? = null, download: StashDownload? = null, canDownload: Boolean = true) =
        onlineVideoStatus(video, scene, listOfNotNull(download), canDownload)

    @Test
    fun theLibraryThenTheDownloadThenTheLinkDecide() {
        assertEquals(OnlineVideoStatus.InStash("7"), status(paid, scene = "7"))
        assertEquals(OnlineVideoStatus.PageOnly, status(paid))
        assertEquals(OnlineVideoStatus.Downloadable, status(free))
        assertEquals(OnlineVideoStatus.PageOnly, status(free, canDownload = false))
        assertEquals(OnlineVideoStatus.Downloading(0.5f), status(free, download = download(DownloadPhase.Downloading, percent = 50f)))
        assertEquals(OnlineVideoStatus.Downloading(null), status(free, download = download(DownloadPhase.Queued)))
        assertEquals(OnlineVideoStatus.InStash("9"), status(free, download = download(DownloadPhase.Done, sceneId = "9")))
        assertEquals(OnlineVideoStatus.Downloaded, status(free, download = download(DownloadPhase.Done)))
        assertEquals(OnlineVideoStatus.Failed, status(free, download = download(DownloadPhase.Failed)))
        assertEquals(OnlineVideoStatus.Downloadable, status(free, download = download(DownloadPhase.Cancelled)))
    }
}
