package dev.wplayer.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class FramingMode { OFF, GLOBAL, PER_VIDEO }

/** Forced display aspect; a null [ratio] keeps the video's own. */
@Serializable
enum class AspectRatio(val mpvValue: String, val label: String, val ratio: Float?) {
    DEFAULT("no", "", null),
    RATIO_16_9("16:9", "16:9", 16f / 9),
    RATIO_4_3("4:3", "4:3", 4f / 3),
    RATIO_1_85("1.85", "1.85:1", 1.85f),
    RATIO_2_35("2.35", "2.35:1", 2.35f),
    RATIO_1_1("1:1", "1:1", 1f),
}

@Serializable
enum class ScaleMode { FIT, STRETCH, CROP }

@Serializable
data class VideoFraming(
    val aspect: AspectRatio = AspectRatio.DEFAULT,
    val scale: ScaleMode = ScaleMode.FIT,
    val zoom: Float = 1f,
)
