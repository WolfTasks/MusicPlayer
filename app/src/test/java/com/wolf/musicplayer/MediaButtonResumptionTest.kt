package com.wolf.musicplayer

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Playback resumption (Bluetooth/headset PLAY after the app process was killed) only works when
 * Media3's MediaButtonReceiver is declared: it restarts MusicService, which then calls
 * AutoLibraryCallback.onPlaybackResumption to rebuild the last queue.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class MediaButtonResumptionTest {
    @Test
    fun `media button intents are received by the exported Media3 MediaButtonReceiver`() {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(app.packageName)

        val receivers = app.packageManager.queryBroadcastReceivers(intent, PackageManager.MATCH_ALL)

        assertEquals(
            listOf("androidx.media3.session.MediaButtonReceiver"),
            receivers.map { it.activityInfo.name },
        )
        assertTrue("receiver must be exported", receivers.single().activityInfo.exported)
    }
}
