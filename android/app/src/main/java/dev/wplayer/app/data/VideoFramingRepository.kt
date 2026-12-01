package dev.wplayer.app.data

import dev.wplayer.app.data.local.VideoFramingDao
import dev.wplayer.app.data.local.VideoFramingEntity
import dev.wplayer.app.data.model.FramingMode
import dev.wplayer.app.data.model.VideoFraming
import dev.wplayer.app.di.ApplicationScope
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class VideoFramingRepository @Inject constructor(
    private val settings: SettingsRepository,
    private val choices: VideoFramingDao,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val mutex = Mutex()

    suspend fun restore(mode: FramingMode, mediaKey: String, previous: VideoFraming): VideoFraming = mutex.withLock {
        when (mode) {
            FramingMode.OFF -> previous.copy(zoom = 1f)
            FramingMode.GLOBAL -> settings.settings.first().screen.globalFraming
            FramingMode.PER_VIDEO -> choices.get(mediaKey)?.framing ?: VideoFraming()
        }
    }

    fun remember(mode: FramingMode, mediaKey: String, framing: VideoFraming) {
        // Queue this write before an immediate Next (or a new player) can read the old value.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            mutex.withLock {
                when (mode) {
                    FramingMode.OFF -> Unit
                    FramingMode.GLOBAL -> settings.update { it.copy(screen = it.screen.copy(globalFraming = framing)) }
                    FramingMode.PER_VIDEO -> choices.upsert(VideoFramingEntity(mediaKey, framing))
                }
            }
        }
    }
}
