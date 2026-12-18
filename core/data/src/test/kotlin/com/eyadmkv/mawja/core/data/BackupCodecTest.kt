package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.podcast.SubscribedShow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A backup round trip has to be lossless, and anything that is not one of ours has to be refused
 * whole. Both are tested here, because a restore that half-applies is worse than one that refuses.
 */
class BackupCodecTest {

    private val backup = MawjaBackup(
        createdAtEpochMs = 1_700_000_000_000,
        appVersionName = "0.4.1",
        favorites = listOf(
            BackupStation.of(
                Station(id = "s1", name = "نيل إف إم", streamUrl = "https://stream.example/nile.mp3", countryCode = "EG"),
            ),
            BackupStation.of(
                Station(id = "custom:abc", name = "Mine", streamUrl = "http://192.168.1.5:8000/live", isCustom = true),
            ),
        ),
        subscriptions = listOf(
            BackupSubscription.of(
                SubscribedShow(id = "1535026338", title = "الضاحك", feedUrl = "https://feeds.example/daheeh.xml"),
            ),
        ),
        downloads = listOf(
            BackupDownload.of(
                    DownloadedEpisode(
                    episodeId = "ep-1",
                    showId = "1535026338",
                    title = "الحلقة الأولى",
                    showTitle = "الضاحك",
                    path = "/data/user/0/com.eyadmkv.mawja/files/episodes/ep-1.mp3",
                    audioUrl = "https://audio.example/1.mp3",
                ),
            ),
        ),
        settings = BackupSettings(
            countryCode = "EG",
            themeMode = "DARK",
            layoutMode = "GRID",
            downloadsOverMobileData = true,
        ),
    )

    @Test
    fun `a round trip keeps every field`() {
        val text = BackupCodec.encode(backup)
        val read = BackupCodec.decode(text)
        assertTrue(read is BackupReadResult.Ok)
        assertEquals(backup, (read as BackupReadResult.Ok).backup)
    }

    @Test
    fun `a file that is not ours is refused`() {
        assertTrue(BackupCodec.decode("""{"hello":"world"}""") is BackupReadResult.Refused)
        assertTrue(BackupCodec.decode("not json at all") is BackupReadResult.Refused)
        assertTrue(BackupCodec.decode("[]") is BackupReadResult.Refused)
    }

    @Test
    fun `a backup from a newer app is refused rather than partly read`() {
        val text = BackupCodec.encode(backup).replace("\"version\": 1", "\"version\": 9")
        val read = BackupCodec.decode(text)
        assertTrue(read is BackupReadResult.Refused)
    }

    @Test
    fun `an empty backup is still a valid one`() {
        val read = BackupCodec.decode(BackupCodec.encode(MawjaBackup()))
        assertTrue(read is BackupReadResult.Ok)
        assertEquals(0, (read as BackupReadResult.Ok).backup.favorites.size)
    }
}
