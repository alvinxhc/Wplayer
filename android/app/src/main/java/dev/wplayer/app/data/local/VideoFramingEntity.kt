package dev.wplayer.app.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Query
import androidx.room.Upsert
import dev.wplayer.app.data.model.VideoFraming

@Entity(tableName = "video_framing", primaryKeys = ["mediaKey"])
data class VideoFramingEntity(val mediaKey: String, @Embedded val framing: VideoFraming)

@Dao
interface VideoFramingDao {
    @Query("SELECT * FROM video_framing WHERE mediaKey = :mediaKey")
    suspend fun get(mediaKey: String): VideoFramingEntity?

    @Upsert
    suspend fun upsert(choice: VideoFramingEntity)

    @Query("DELETE FROM video_framing WHERE mediaKey = :mediaKey")
    suspend fun delete(mediaKey: String)

    @Query("DELETE FROM video_framing WHERE mediaKey LIKE :pattern ESCAPE '\\'")
    suspend fun deleteLike(pattern: String)

    @Query("DELETE FROM video_framing")
    suspend fun clear()
}
