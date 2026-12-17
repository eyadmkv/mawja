package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.podcast.DownloadSource
import com.eyadmkv.mawja.core.podcast.PodcastEpisode
import com.eyadmkv.mawja.core.podcast.PodcastShow
import java.io.File
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * The download rules that matter: a finished download is one file and one index entry, a failed or
 * cancelled one leaves nothing, and the size shown is the size on disk.
 */
class EpisodeDownloadsTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val show = PodcastShow(id = "show-1", title = "Mr Cairo")

    private val episode = PodcastEpisode(
        id = "ep-1",
        showId = "show-1",
        title = "سيفار مدينة الجن",
        audioUrl = "https://example.invalid/ep1.mp3",
    )

    private class FakeSource(
        private val bytes: ByteArray? = ByteArray(2_048) { 7 },
        private val fails: Boolean = false,
    ) : DownloadSource {
        var lastTarget: File? = null
        override fun download(url: String, target: File, onProgress: (Long, Long) -> Unit) {
            lastTarget = target
            if (fails) throw IOException("signal lost")
            target.parentFile?.mkdirs()
            target.writeBytes(bytes ?: ByteArray(0))
            onProgress((bytes ?: ByteArray(0)).size.toLong(), (bytes ?: ByteArray(0)).size.toLong())
        }
    }

    @Test
    fun aFinishedDownloadIsOneFileAndOneEntry() = runTest {
        val index = InMemoryDownloadIndex()
        val downloads = EpisodeDownloads(FakeSource(), index, folder.root, io = kotlinx.coroutines.Dispatchers.Unconfined)

        val outcome = downloads.download(episode, show)

        assertTrue(outcome is DownloadOutcome.Done)
        val file = downloads.fileFor(episode.id)
        assertTrue(file != null && file.exists())
        assertFalse("the part file must not survive", File(folder.root, "${episode.id}.part").exists())
        assertEquals(2_048L, file!!.length())
        assertEquals(1, index.load().size)
        assertEquals(2_048L, downloads.downloaded().single().file()!!.length())
    }

    @Test
    fun aFailedDownloadLeavesNothingBehind() = runTest {
        val index = InMemoryDownloadIndex()
        val downloads = EpisodeDownloads(FakeSource(fails = true), index, folder.root, io = kotlinx.coroutines.Dispatchers.Unconfined)

        val outcome = downloads.download(episode, show)

        assertTrue(outcome is DownloadOutcome.Failed)
        assertFalse(File(folder.root, "${episode.id}.part").exists())
        assertEquals(emptyList<DownloadedEpisode>(), index.load())
        assertNull(downloads.fileFor(episode.id))
        assertTrue(folder.root.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun removingADownloadDeletesTheFileAndTheEntry() = runTest {
        val index = InMemoryDownloadIndex()
        val downloads = EpisodeDownloads(FakeSource(), index, folder.root, io = kotlinx.coroutines.Dispatchers.Unconfined)
        downloads.download(episode, show)
        val path = downloads.fileFor(episode.id)!!

        downloads.remove(episode.id)

        assertFalse(path.exists())
        assertEquals(emptyList<DownloadedEpisode>(), index.load())
        assertEquals(emptyList<DownloadedEpisode>(), downloads.downloaded())
    }

    @Test
    fun anEntryWhoseFileHasGoneIsNotShown() = runTest {
        val index = InMemoryDownloadIndex()
        val downloads = EpisodeDownloads(FakeSource(), index, folder.root, io = kotlinx.coroutines.Dispatchers.Unconfined)
        downloads.download(episode, show)
        downloads.fileFor(episode.id)!!.delete()

        assertEquals(emptyList<DownloadedEpisode>(), downloads.downloaded())
        assertEquals(emptyList<DownloadedEpisode>(), index.load())
    }
}
