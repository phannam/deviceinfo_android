package vn.npstudio.deviceinfo.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SocCatalogTest {

    @Test
    fun find_matchesWordInsideHardwareString() {
        assertEquals("Qualcomm Snapdragon 835", SocCatalog.find(listOf("Qualcomm Technologies, Inc MSM8998"))?.name)
    }

    @Test
    fun find_resolvesPlatformAliasesAndPrefixes() {
        assertEquals("Qualcomm Snapdragon 865", SocCatalog.find(listOf(null, "kona"))?.name)
        assertEquals("Samsung Exynos 9810", SocCatalog.find(listOf("universal9810"))?.name)
        assertEquals("Samsung Exynos 9810", SocCatalog.find(listOf("9810"))?.name)
        assertEquals("MediaTek Helio P35", SocCatalog.find(listOf("MT6765V/CB"))?.name)
    }

    @Test
    fun find_usesFirstMatchingCandidate() {
        assertEquals("Google Tensor", SocCatalog.find(listOf("unknown", "gs101", "msm8998"))?.name)
    }

    @Test
    fun find_returnsNullForUnknownChips() {
        assertNull(SocCatalog.find(listOf("qcom", null, "")))
    }
}
