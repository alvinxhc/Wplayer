package dev.wplayer.app.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.wplayer.app.data.local.AppDatabase
import dev.wplayer.app.data.local.VideoFramingEntity
import dev.wplayer.app.data.model.MediaRef
import dev.wplayer.app.data.model.VideoFraming
import dev.wplayer.app.data.model.mediaKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class PlaybackHistoryForgetTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    @After
    fun close() = database.close()

    @Test
    fun forgettingAFolderForgetsEveryFileBelowItButNotItsNamesakes() = runTest {
        val history = PlaybackHistoryRepository(
            database.playbackPositionDao(),
            database.readingPositionDao(),
            database.recentMediaDao(),
            database.subtitleChoiceDao(),
            database.videoFramingDao(),
            LockedFolders(database.lockedFolderDao(), backgroundScope),
        )
        val paths = listOf("/Series_1/e01.mkv", "/Series_1/자막/e02.mkv", "/Seriesx1/e01.mkv", "/Series_1 외전/e01.mkv")
        val lowerCaseKey = mediaKey(SOURCE, "/series_1/e01.mkv")
        database.videoFramingDao().upsert(VideoFramingEntity(lowerCaseKey, VideoFraming(zoom = 2f)))
        for (path in paths) {
            database.videoFramingDao().upsert(VideoFramingEntity(mediaKey(SOURCE, path), VideoFraming(zoom = 2f)))
            history.save(mediaKey(SOURCE, path), positionSeconds = 300.0, durationSeconds = 3_000.0)
            history.recordPlayed(MediaRef(SOURCE, path, path.substringAfterLast('/'), isDirectory = false))
        }

        history.forget(MediaRef(SOURCE, "/Series_1", "Series_1", isDirectory = true))

        assertNull(history.resumePosition(mediaKey(SOURCE, paths[0])))
        assertNull(history.resumePosition(mediaKey(SOURCE, paths[1])))
        assertNotNull(history.resumePosition(mediaKey(SOURCE, paths[2])))
        assertNotNull(history.resumePosition(mediaKey(SOURCE, paths[3])))
        assertNotNull(database.videoFramingDao().get(lowerCaseKey))
        assertNull(database.videoFramingDao().get(mediaKey(SOURCE, paths[1])))
        assertNotNull(database.videoFramingDao().get(mediaKey(SOURCE, paths[2])))
        assertEquals(
            listOf(paths[3], paths[2]),
            history.recent().first().map { it.ref.path }.sorted(),
        )
        history.clearAll()
        assertNull(database.videoFramingDao().get(mediaKey(SOURCE, paths[2])))
    }

    private companion object {
        const val SOURCE = "source-1"
    }
}
