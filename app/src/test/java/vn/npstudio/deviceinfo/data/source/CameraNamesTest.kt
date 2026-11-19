package vn.npstudio.deviceinfo.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import vn.npstudio.deviceinfo.domain.model.CameraHardwareLevel
import vn.npstudio.deviceinfo.domain.model.LensFacing

class CameraNamesTest {

    @Test
    fun names_dedupesAndKeepsUnknownCodes() {
        assertEquals(
            listOf("Off", "Auto", "Unknown (42)"),
            CameraNames.names(CameraNames.AF_MODES, intArrayOf(0, 1, 1, 42)),
        )
        assertEquals(emptyList<String>(), CameraNames.names(CameraNames.AF_MODES, null))
    }

    @Test
    fun facingAndHardwareLevel_mapCamera2Codes() {
        assertEquals(LensFacing.FRONT, CameraNames.facing(0))
        assertEquals(LensFacing.BACK, CameraNames.facing(1))
        assertEquals(LensFacing.EXTERNAL, CameraNames.facing(2))
        assertNull(CameraNames.facing(null))
        assertEquals(CameraHardwareLevel.LIMITED, CameraNames.hardwareLevel(0))
        assertEquals(CameraHardwareLevel.LEGACY, CameraNames.hardwareLevel(2))
        assertEquals(CameraHardwareLevel.EXTERNAL, CameraNames.hardwareLevel(4))
        assertNull(CameraNames.hardwareLevel(9))
    }
}
