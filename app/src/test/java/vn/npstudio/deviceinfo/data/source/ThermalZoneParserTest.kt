package vn.npstudio.deviceinfo.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThermalZoneParserTest {

    @Test
    fun celsius_normalizesMilliTenthsAndWholeDegrees() {
        assertEquals(36.1, ThermalZoneParser.celsius("36100\n")!!, 1e-9)
        assertEquals(36.1, ThermalZoneParser.celsius("361")!!, 1e-9)
        assertEquals(36.0, ThermalZoneParser.celsius("36")!!, 1e-9)
        assertEquals(-5.0, ThermalZoneParser.celsius("-5000")!!, 1e-9)
    }

    @Test
    fun celsius_dropsDisconnectedAndImplausibleReadings() {
        assertNull(ThermalZoneParser.celsius(null))
        assertNull(ThermalZoneParser.celsius("0"))
        assertNull(ThermalZoneParser.celsius("-273000"))
        assertNull(ThermalZoneParser.celsius("999999"))
        assertNull(ThermalZoneParser.celsius("n/a"))
    }

    @Test
    fun zoneIndex_matchesOnlyThermalZoneDirectories() {
        assertEquals(12, ThermalZoneParser.zoneIndex("thermal_zone12"))
        assertNull(ThermalZoneParser.zoneIndex("cooling_device0"))
        assertNull(ThermalZoneParser.zoneIndex("thermal_zone"))
    }
}
