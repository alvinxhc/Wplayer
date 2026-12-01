package dev.wplayer.app.ui.player

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.IntSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.wplayer.app.data.model.GestureSettings
import dev.wplayer.app.data.model.VerticalSwipeAction
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class PlayerDragTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun singleMoveBeforeLiftStillSeeksOrAdjustsTheChosenSide() {
        val events = mutableListOf<String>()
        var visibleCaption = true
        val callbacks = object : PlayerGestureCallbacks {
            override fun onSeekDrag(totalFraction: Float) { events += "seek" }
            override fun onVerticalDrag(action: VerticalSwipeAction, deltaFraction: Float) { events += action.name }
            override fun onSeekDragEnd() { events += "seek end" }
            override fun onVerticalDragEnd() { events += "level end" }
            override fun isOnSubtitle(position: Offset, size: IntSize) = visibleCaption &&
                subtitleTouchBounds(size, size.height * .55f, size.width.toFloat(), size.height * .1f, 4f).contains(position)
            override fun onTap() = Unit
            override fun onDoubleTap(zone: TapZone) = Unit
            override fun onLongPressStart() = Unit
            override fun onLongPressEnd() = Unit
            override fun onPinch(zoomFactor: Float) = Unit
            override fun onPinchEnd() = Unit
            override fun onTwoFingerSwipeDown() = Unit
            override fun onTwoFingerHorizontalDrag(totalFraction: Float) = Unit
            override fun onTwoFingerHorizontalDragEnd() = Unit
            override fun onSubtitleDrag(deltaFraction: Float) { events += "subtitle move" }
            override fun onSubtitlePinch(zoomFactor: Float) = Unit
            override fun onSubtitleStep(lines: Int) { events += "subtitle step $lines" }
            override fun onSubtitleAdjustEnd() = Unit
        }
        compose.setContent { Box(Modifier.fillMaxSize().playerGestures(GestureSettings(), false, callbacks)) }
        compose.onRoot().performTouchInput {
            down(Offset(width * .15f, centerY)); moveBy(Offset(width / 4f, 0f)); up()
            down(Offset(width * .15f, centerY)); moveBy(Offset(0f, -height / 4f)); up()
            down(Offset(width * .85f, centerY)); moveBy(Offset(0f, -height / 4f)); up()
            down(center); moveBy(Offset(0f, -height / 4f)); up()
            down(center); moveBy(Offset(width / 4f, 0f)); up()
        }
        compose.runOnIdle { visibleCaption = false }
        compose.onRoot().performTouchInput { down(center); moveBy(Offset(width / 4f, 0f)); up() }
        assertEquals(listOf("seek", "seek end", "BRIGHTNESS", "level end", "VOLUME", "level end", "subtitle move", "subtitle step 1", "seek", "seek end"), events)
    }
}
