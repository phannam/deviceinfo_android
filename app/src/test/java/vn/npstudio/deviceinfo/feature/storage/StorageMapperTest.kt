package vn.npstudio.deviceinfo.feature.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.testing.sampleMemoryInfo
import vn.npstudio.deviceinfo.testing.sampleStorageVolumes

class StorageMapperTest {

    @Test
    fun primary_splitsAppsSystemAndFree() {
        val model = StorageMapper.volume(sampleStorageVolumes[0])

        assertEquals(UiText.res(R.string.storage_internal), model.title)
        assertEquals("UFS", model.type)
        assertEquals(UiText.res(R.string.value_percent_decimal, 37.5), model.usedPercent)
        assertEquals(
            listOf(R.string.storage_segment_apps, R.string.storage_segment_system, R.string.storage_segment_free),
            model.segments.map { it.label },
        )
        assertEquals(listOf(0.3125f, 0.0625f, 0.625f), model.segments.map { it.fraction })
        assertTrue(model.showActions)
    }

    @Test
    fun removable_usesNameAndUsedFreeOnly() {
        val model = StorageMapper.volume(sampleStorageVolumes[1])

        assertEquals(UiText.Dynamic("SD card"), model.title)
        assertEquals(listOf(R.string.storage_segment_used, R.string.storage_segment_free), model.segments.map { it.label })
        assertFalse(model.showActions)
    }

    @Test
    fun systemLargerThanUsed_isClamped() {
        val volume = sampleStorageVolumes[0].copy(freeBytes = 62_000_000_000L)
        val fractions = StorageMapper.volume(volume).segments.map { it.fraction }

        assertEquals(listOf(0f, 2_000_000_000f / 64_000_000_000f, 62_000_000_000f / 64_000_000_000f), fractions)
    }

    @Test
    fun ram_splitsUsedAndAvailable() {
        val model = StorageMapper.ram(sampleMemoryInfo)!!

        assertEquals(UiText.res(R.string.section_ram), model.title)
        assertEquals(2, model.segments.size)
        assertFalse(model.showActions)
        assertEquals(R.drawable.ic_memory, model.icon)
    }

    @Test
    fun ram_unknownTotal_isNull() {
        assertEquals(null, StorageMapper.ram(sampleMemoryInfo.copy(totalBytes = null)))
    }
}
