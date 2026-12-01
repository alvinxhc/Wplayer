package dev.wplayer.app.data

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.datastore.core.DataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.wplayer.app.data.local.AppDatabase
import dev.wplayer.app.data.model.AspectRatio
import dev.wplayer.app.data.model.FramingMode
import dev.wplayer.app.data.model.ScaleMode
import dev.wplayer.app.data.model.VideoFraming
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class VideoFramingRepositoryTest {
    private val global = VideoFraming(AspectRatio.RATIO_16_9, ScaleMode.CROP, 1.5f)
    private val episode = VideoFraming(AspectRatio.RATIO_4_3, ScaleMode.FIT, 2f)

    @Test
    fun theSameWebVideoRemembersFramingAcrossOpenLinkAndOpenWith() = runTest {
        val address = "https://media.example/movie.mp4?signature=example"
        assertEquals(true, framingKey(address).matches(Regex("uri:[0-9a-f]{64}")))
        withReopenedStores { repository ->
            repository.remember(FramingMode.PER_VIDEO, "link:$address", episode)
            assertEquals(episode, repository.restore(FramingMode.PER_VIDEO, address, global))
        }
    }

    @Test
    fun externalLocalFileSharesTheBrowserKey() {
        val file = File(Environment.getExternalStorageDirectory(), "Movies/episode 1.mp4")
        assertEquals("local:/Movies/episode 1.mp4", framingKey(Uri.fromFile(file).toString()))
    }

    @Test
    fun globalAndIndividualChoicesSurviveReopeningBothStores() = runTest {
        withReopenedStores { repository ->
            repository.remember(FramingMode.GLOBAL, "ep1", global)
            repository.remember(FramingMode.PER_VIDEO, "ep1", episode)
            assertEquals(global, repository.restore(FramingMode.GLOBAL, "ep2", episode))
        }
        withReopenedStores { repository ->
            assertEquals(global, repository.restore(FramingMode.GLOBAL, "ep2", VideoFraming()))
            assertEquals(episode, repository.restore(FramingMode.PER_VIDEO, "ep1", global))
            assertEquals(VideoFraming(), repository.restore(FramingMode.PER_VIDEO, "ep2", episode))
            assertEquals(episode.copy(zoom = 1f), repository.restore(FramingMode.OFF, "ep2", episode))
        }
    }

    private suspend fun withReopenedStores(block: suspend (VideoFramingRepository) -> Unit) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = DataStoreFactory.create(AppSettingsSerializer, scope = scope) { File(context.filesDir, "framing.json") }
        val database = Room.databaseBuilder(context, AppDatabase::class.java, "framing.db").allowMainThreadQueries().build()
        try {
            block(VideoFramingRepository(SettingsRepository(store, scope), database.videoFramingDao(), scope))
        } finally {
            scope.coroutineContext[Job]!!.cancelAndJoin()
            database.close()
        }
    }
}
