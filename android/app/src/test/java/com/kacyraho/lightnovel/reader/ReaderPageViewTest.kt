package com.kacyraho.lightnovel.reader

import android.content.Context
import android.os.SystemClock
import android.view.MotionEvent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderPageViewTest {
    private fun view(): ReaderPageView =
        ReaderPageView(ApplicationProvider.getApplicationContext<Context>())

    private fun touch(action: Int, x: Float, y: Float): MotionEvent {
        val time = SystemClock.uptimeMillis()
        return MotionEvent.obtain(time, time, action, x, y, 0)
    }

    @Test
    fun centerTapFiresWithoutEntityMode() {
        val view = view()
        var taps = 0
        view.onCenterTap = { taps++ }

        assertTrue(view.onTouchEvent(touch(MotionEvent.ACTION_DOWN, 40f, 40f)))
        assertTrue(view.onTouchEvent(touch(MotionEvent.ACTION_UP, 40f, 40f)))

        assertEquals(1, taps)
    }

    @Test
    fun swipeDoesNotTriggerCenterTap() {
        val view = view()
        var taps = 0
        view.onCenterTap = { taps++ }

        assertTrue(view.onTouchEvent(touch(MotionEvent.ACTION_DOWN, 40f, 40f)))
        assertFalse(view.onTouchEvent(touch(MotionEvent.ACTION_MOVE, 320f, 40f)))
        assertTrue(view.onTouchEvent(touch(MotionEvent.ACTION_UP, 320f, 40f)))

        assertEquals(0, taps)
    }

    @Test
    fun queryEntityModeKeepsPriorityOverImmersion() {
        val view = view()
        var taps = 0
        val entities = mutableListOf<String>()
        view.onCenterTap = { taps++ }
        view.onEntityClick = { entities += it }

        view.onTouchEvent(touch(MotionEvent.ACTION_DOWN, 40f, 40f))
        view.onTouchEvent(touch(MotionEvent.ACTION_UP, 40f, 40f))

        assertEquals(0, taps)
        assertTrue(entities.isEmpty())
    }
}
