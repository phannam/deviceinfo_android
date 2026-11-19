package vn.npstudio.deviceinfo.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CpuPartNamesTest {

    @Test
    fun name_decodesImplementerAndPart() {
        assertEquals("Cortex-A55", CpuPartNames.name(0x41, 0xd05))
        assertEquals("Kryo 2xx Gold", CpuPartNames.name(0x51, 0x800))
    }

    @Test
    fun name_returnsNullForUnknownParts() {
        assertNull(CpuPartNames.name(0x41, 0xfff))
        assertNull(CpuPartNames.name(0x99, 0xd05))
    }
}
