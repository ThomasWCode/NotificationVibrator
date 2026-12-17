package io.github.thomaswcode.notificationvibrator.widget

import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import io.github.thomaswcode.notificationvibrator.R
import io.github.thomaswcode.notificationvibrator.appContainer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VibrationsOffWidgetTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    private fun render(off: Boolean) = VibrationsOffWidget.buildViews(context, off).apply(context, FrameLayout(context))

    @Test
    fun showsOnWhileVibrationsAreOff() {
        val view = render(off = true)
        assertEquals("On", view.findViewById<TextView>(R.id.widget_state).text.toString())
        assertEquals("All vibrations off: On", view.findViewById<View>(R.id.widget_root).contentDescription)
    }

    @Test
    fun showsOffWhilePatternsPlay() =
        assertEquals("Off", render(off = false).findViewById<TextView>(R.id.widget_state).text.toString())

    @Test
    fun highlightsWhileOnLikeTheOtherTiles() {
        assertEquals(HIGHLIGHT, tileColor(off = true))
        assertEquals(TRANSLUCENT_GREY, tileColor(off = false))
    }

    private fun tileColor(off: Boolean): Int? =
        (render(off).findViewById<View>(R.id.widget_root).background as GradientDrawable).color?.defaultColor

    @Test
    fun tapTogglesTheSetting() {
        val store = context.appContainer.settingsStore
        runBlocking { store.setVibrationsOff(false) }
        val toggle = Intent(context, VibrationsOffWidget::class.java).setAction(VibrationsOffWidget.ACTION_TOGGLE)

        VibrationsOffWidget().onReceive(context, toggle)
        assertTrue(waitFor { runBlocking { store.settings.first().vibrationsOff } })
        assertTrue(waitFor { context.appContainer.patternPlayer.blocked })

        VibrationsOffWidget().onReceive(context, toggle)
        assertTrue(waitFor { !runBlocking { store.settings.first().vibrationsOff } })
        assertTrue(waitFor { !context.appContainer.patternPlayer.blocked })
    }

    /** The receiver finishes on a background thread; poll instead of sleeping a fixed time. */
    private fun waitFor(condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + WAIT_MS
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return true
            Thread.sleep(20)
        }
        return condition()
    }

    private companion object {
        const val WAIT_MS = 15_000L
        const val HIGHLIGHT = 0xFFD84315.toInt()
        const val TRANSLUCENT_GREY = 0x8C4A4A4A.toInt()
    }
}
