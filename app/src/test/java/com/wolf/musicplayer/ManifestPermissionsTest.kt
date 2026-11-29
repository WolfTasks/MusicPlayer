package com.wolf.musicplayer

import android.app.Application
import android.content.pm.PackageManager
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class ManifestPermissionsTest {
    /**
     * Android 17 (targetSdk 37) requires ACCESS_LOCAL_NETWORK to reach LAN hosts such as a
     * self-hosted Subsonic/Jellyfin server. Without the manifest entry the runtime request
     * can never be granted.
     */
    @Test
    fun `declares ACCESS_LOCAL_NETWORK for LAN music servers`() {
        val app = RuntimeEnvironment.getApplication()
        val requested =
            app.packageManager
                .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()

        assertTrue(
            "ACCESS_LOCAL_NETWORK missing, requested: ${requested.toList()}",
            "android.permission.ACCESS_LOCAL_NETWORK" in requested,
        )
    }
}
