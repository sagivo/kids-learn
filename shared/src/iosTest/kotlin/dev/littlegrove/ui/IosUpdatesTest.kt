package dev.littlegrove.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IosUpdatesTest {
    @Test fun onlyProductionInstallsLinkToTheAppStore() {
        val id = "dev.littlegrove"
        assertEquals(UpdateChannel.APP_STORE, iosChannel(false, id, "receipt"))
        assertEquals(UpdateChannel.TESTFLIGHT, iosChannel(false, id, "sandboxReceipt"))
        assertEquals(UpdateChannel.LOCAL, iosChannel(true, id, "sandboxReceipt"))
        assertNull(iosChannel(false, id, null).url)
        assertNull(iosChannel(false, "org.example.fork", "receipt").url)
    }
}
