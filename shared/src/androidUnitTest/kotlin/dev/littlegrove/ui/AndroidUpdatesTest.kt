package dev.littlegrove.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AndroidUpdatesTest {
    @Test fun onlyPlayInstallsLinkToGooglePlay() {
        val play = "com.android.vending"
        assertEquals(UpdateChannel.PLAY, androidChannel("release", play))
        assertEquals(UpdateChannel.PREVIEW, androidChannel("preview", null))
        assertEquals(UpdateChannel.PREVIEW, androidChannel("preview", play))
        assertNull(androidChannel("debug", play).url)
        assertNull(androidChannel("release", null).url)
        assertNull(androidChannel("release", "com.android.packageinstaller").url)
    }
}
