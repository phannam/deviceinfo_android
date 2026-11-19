package vn.npstudio.deviceinfo.feature.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WifiChannelsTest {

    @Test
    fun channelAndBand() {
        assertEquals(1, WifiChannels.channel(2_412))
        assertEquals(14, WifiChannels.channel(2_484))
        assertEquals(36, WifiChannels.channel(5_180))
        assertEquals(1, WifiChannels.channel(5_955))
        assertEquals("2.4", WifiChannels.band(2_437))
        assertEquals("6", WifiChannels.band(5_955))
        assertNull(WifiChannels.channel(1_000))
    }
}
