package vn.npstudio.deviceinfo.feature.cpu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.domain.model.CpuCluster
import vn.npstudio.deviceinfo.domain.model.CpuCoreFrequency
import vn.npstudio.deviceinfo.domain.model.GpuInfo
import vn.npstudio.deviceinfo.domain.model.ThermalStatus
import vn.npstudio.deviceinfo.testing.byLabel
import vn.npstudio.deviceinfo.testing.sampleCpuInfo
import vn.npstudio.deviceinfo.testing.sampleFrequencies
import vn.npstudio.deviceinfo.ui.format.ValueFormatter
import vn.npstudio.deviceinfo.ui.list.ListEntryUiModel
import vn.npstudio.deviceinfo.ui.list.RowAction

class CpuRowMapperTest {

    @Test
    fun map_formatsStaticRows() {
        val info = sampleCpuInfo.copy(thermalStatus = ThermalStatus.MODERATE, thermalHeadroom = 0.5f)
        val rows = CpuRowMapper.map(info, sampleFrequencies).byLabel()

        assertEquals(UiText.Dynamic("Qualcomm Snapdragon 835"), rows[UiText.res(R.string.label_cpu_soc)])
        assertNull(rows[UiText.res(R.string.label_cpu_soc_manufacturer)])
        assertEquals(
            UiText.Joined(
                listOf(UiText.Dynamic("AArch64 Processor rev 1 (aarch64)"), UiText.res(R.string.value_64_bit)),
                " · ",
            ),
            rows[UiText.res(R.string.label_cpu_processor)],
        )
        assertEquals(UiText.Dynamic("Kryo 280"), rows[UiText.res(R.string.label_cpu_core_architecture)])
        assertEquals(UiText.res(R.string.value_process_nm, 10), rows[UiText.res(R.string.label_cpu_process)])
        assertNull(rows[UiText.res(R.string.label_cpu_hardware)])
        assertEquals(UiText.Dynamic("arm64-v8a, armeabi-v7a, armeabi"), rows[UiText.res(R.string.label_cpu_abis)])
        assertEquals(UiText.Dynamic("8"), rows[UiText.res(R.string.label_cpu_cores)])
        assertEquals(
            UiText.Joined(
                listOf(
                    UiText.res(R.string.value_cpu_cluster, 4, range(UiText.res(R.string.value_frequency_ghz, 1.9008))),
                    UiText.res(R.string.value_cpu_cluster, 4, range(UiText.res(R.string.value_frequency_ghz, 2.3616))),
                ),
                "\n",
            ),
            rows[UiText.res(R.string.label_cpu_frequency)],
        )
        assertEquals(UiText.res(R.string.value_thermal_moderate), rows[UiText.res(R.string.label_cpu_thermal_status)])
        assertEquals(UiText.res(R.string.value_percent_decimal, 50f), rows[UiText.res(R.string.label_cpu_thermal_headroom)])
    }

    @Test
    fun map_clusterLineAppendsCoreName() {
        val info = sampleCpuInfo.copy(soc = null, clusters = listOf(CpuCluster(4, 1_900_800L, coreName = "Cortex-A55")))
        val rows = CpuRowMapper.map(info, sampleFrequencies).byLabel()

        assertEquals(
            UiText.Joined(
                listOf(
                    UiText.Joined(
                        listOf(
                            UiText.res(R.string.value_cpu_cluster, 4, UiText.res(R.string.value_frequency_ghz, 1.9008)),
                            UiText.Dynamic("Cortex-A55"),
                        ),
                        " · ",
                    ),
                ),
                "\n",
            ),
            rows[UiText.res(R.string.label_cpu_frequency)],
        )
        assertEquals(UiText.Dynamic("Cortex-A55"), rows[UiText.res(R.string.label_cpu_core_architecture)])
        assertNull(rows[UiText.res(R.string.label_cpu_soc)])
    }

    @Test
    fun map_formatsGpuRowsAndLists() {
        val rows = CpuRowMapper.map(sampleCpuInfo, sampleFrequencies)
        val byLabel = rows.byLabel()

        assertEquals(UiText.Dynamic("Adreno (TM) 540"), byLabel[UiText.res(R.string.label_gpu_renderer)])
        assertEquals(UiText.Dynamic("3.2"), byLabel[UiText.res(R.string.label_gpu_opengl_es)])
        assertEquals(UiText.Dynamic("1.1.0"), byLabel[UiText.res(R.string.label_gpu_vulkan)])
        assertNull(byLabel[UiText.res(R.string.label_gpu_chip)])
        val extensions = rows.single { it.label == UiText.res(R.string.label_gpu_extensions) }
        assertEquals(UiText.Dynamic("2"), extensions.value)
        assertEquals(
            listOf(ListEntryUiModel("GL_EXT_debug_marker"), ListEntryUiModel("GL_OES_EGL_image")),
            (extensions.action as RowAction.ShowList).entries,
        )
        val cpuinfo = rows.single { it.label == UiText.res(R.string.label_cpu_proc_cpuinfo) }
        assertEquals(
            ListEntryUiModel("Hardware", UiText.Dynamic("Qualcomm Technologies, Inc MSM8998")),
            (cpuinfo.action as RowAction.ShowList).entries.last(),
        )
    }

    @Test
    fun map_hidesEmptyListsAndShowsMissingVulkan() {
        val info = sampleCpuInfo.copy(gpu = GpuInfo(), procCpuInfo = null)
        val rows = CpuRowMapper.map(info, sampleFrequencies).byLabel()

        assertNull(rows[UiText.res(R.string.label_gpu_extensions)])
        assertNull(rows[UiText.res(R.string.label_cpu_proc_cpuinfo)])
        assertEquals(ValueFormatter.unavailable, rows[UiText.res(R.string.label_gpu_renderer)])
        assertEquals(UiText.res(R.string.common_not_supported), rows[UiText.res(R.string.label_gpu_vulkan)])
    }

    @Test
    fun hero_showsSocCoresAndFrequencyRange() {
        val hero = CpuRowMapper.hero(sampleCpuInfo)

        assertEquals(UiText.Dynamic("Qualcomm Snapdragon 835"), hero.title)
        assertEquals(UiText.res(R.string.hero_cpu_cores, 8), hero.subtitle)
        assertEquals(range(UiText.res(R.string.value_frequency_ghz, 2.3616)), hero.detail)
    }

    @Test
    fun hero_fallsBackToSocModelWithoutCatalogMatch() {
        val hero = CpuRowMapper.hero(sampleCpuInfo.copy(soc = null, socManufacturer = "QTI", socModel = "SM9999"))

        assertEquals(UiText.Dynamic("QTI SM9999"), hero.title)
    }

    private fun range(max: UiText) = UiText.res(R.string.value_frequency_range, UiText.res(R.string.value_frequency_mhz, 300L), max)

    @Test
    fun map_showsCoreFrequencyWithProgressAndOfflineCores() {
        val rows = CpuRowMapper.map(sampleCpuInfo, sampleFrequencies)
        val core0 = rows.single { it.label == UiText.res(R.string.label_cpu_core, 0) }
        val core7 = rows.single { it.label == UiText.res(R.string.label_cpu_core, 7) }

        assertEquals(
            UiText.res(
                R.string.value_cpu_core_frequency,
                UiText.res(R.string.value_frequency_ghz, 1.1004),
                UiText.res(R.string.value_frequency_mhz, 300L),
                UiText.res(R.string.value_frequency_ghz, 1.9008),
            ),
            core0.value,
        )
        assertEquals(50, core0.progress)
        assertEquals(UiText.res(R.string.value_cpu_offline), core7.value)
        assertEquals(null, core7.progress)
    }

    @Test
    fun map_showsNoticeWhenLiveFrequencyIsUnavailable() {
        val rows = CpuRowMapper.map(sampleCpuInfo, emptyList())

        assertEquals(UiText.res(R.string.label_cpu_live_frequency), rows.last().label)
        assertEquals(UiText.res(R.string.value_cpu_live_unavailable), rows.last().value)
        assertEquals(1, rows.count { it.label == UiText.res(R.string.label_cpu_live_frequency) })
    }

    @Test
    fun map_coreWithoutRangeShowsCurrentOnly() {
        val info = sampleCpuInfo.copy(cores = emptyList())
        val rows = CpuRowMapper.map(info, listOf(CpuCoreFrequency(0, 900_000L)))

        assertEquals(UiText.res(R.string.value_frequency_mhz, 900L), rows.last().value)
        assertEquals(null, rows.last().progress)
    }

    @Test
    fun map_labelsAreUnique() {
        val labels = CpuRowMapper.map(sampleCpuInfo, sampleFrequencies).map { it.label }

        assertEquals(labels.size, labels.toSet().size)
    }
}
