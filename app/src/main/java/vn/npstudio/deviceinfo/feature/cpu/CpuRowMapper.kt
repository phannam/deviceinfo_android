package vn.npstudio.deviceinfo.feature.cpu

import androidx.annotation.StringRes
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.data.source.CpuSysFsParser
import vn.npstudio.deviceinfo.domain.model.CpuCore
import vn.npstudio.deviceinfo.domain.model.CpuCoreFrequency
import vn.npstudio.deviceinfo.domain.model.CpuInfo
import vn.npstudio.deviceinfo.domain.model.GpuInfo
import vn.npstudio.deviceinfo.domain.model.ThermalStatus
import vn.npstudio.deviceinfo.ui.format.ValueFormatter
import vn.npstudio.deviceinfo.ui.list.HeroUiModel
import vn.npstudio.deviceinfo.ui.list.InfoRowUiModel
import vn.npstudio.deviceinfo.ui.list.InfoSection
import vn.npstudio.deviceinfo.ui.list.ListEntryUiModel
import vn.npstudio.deviceinfo.ui.list.RowAction
import vn.npstudio.deviceinfo.ui.list.reportRows

object CpuRowMapper {

    /** An empty [frequencies] list means live frequency is not readable on this device. */
    fun sections(info: CpuInfo, frequencies: List<CpuCoreFrequency>): List<InfoSection> = listOf(
        InfoSection(R.string.section_processor, R.drawable.ic_memory, staticRows(info)),
        InfoSection(R.string.section_gpu, R.drawable.ic_gpu, gpuRows(info.gpu)),
        InfoSection(R.string.section_cores, R.drawable.ic_show_chart, liveRows(info.cores, frequencies)),
    )

    fun map(info: CpuInfo, frequencies: List<CpuCoreFrequency>): List<InfoRowUiModel> =
        sections(info, frequencies).reportRows()

    /** Chip name, core count, and the overall frequency range. */
    fun hero(info: CpuInfo): HeroUiModel {
        val min = info.cores.mapNotNull { it.minFreqKhz }.minOrNull()
        val max = info.cores.mapNotNull { it.maxFreqKhz }.maxOrNull()
        return HeroUiModel(
            badgeIcon = R.drawable.ic_memory,
            title = socName(info),
            subtitle = info.cores.size.takeIf { it > 0 }?.let { UiText.res(R.string.hero_cpu_cores, it) },
            detail = max?.let { frequencyRange(min, it) },
        )
    }

    private fun socName(info: CpuInfo): UiText = info.soc?.name?.let(UiText::Dynamic)
        ?: listOfNotNull(info.socManufacturer, info.socModel).joinToString(" ").ifEmpty { null }?.let(UiText::Dynamic)
        ?: ValueFormatter.unavailable

    private fun staticRows(info: CpuInfo) = listOfNotNull(
        info.soc?.let { InfoRowUiModel(R.string.label_cpu_soc, UiText.Dynamic(it.name)) },
        info.socManufacturer?.let { InfoRowUiModel(R.string.label_cpu_soc_manufacturer, UiText.Dynamic(it)) },
        InfoRowUiModel(R.string.label_cpu_soc_model, ValueFormatter.text(info.socModel)),
        InfoRowUiModel(R.string.label_cpu_processor, processor(info)),
        InfoRowUiModel(R.string.label_cpu_core_architecture, coreArchitecture(info)),
        info.soc?.processNm?.let { InfoRowUiModel(R.string.label_cpu_process, UiText.res(R.string.value_process_nm, it)) },
        InfoRowUiModel(R.string.label_cpu_frequency, clusters(info)),
        InfoRowUiModel(R.string.label_cpu_cores, ValueFormatter.number(info.cores.size)),
        InfoRowUiModel(R.string.label_cpu_abis, ValueFormatter.list(info.supportedAbis)),
        info.cpuHardware?.takeIf { it != info.socModel }?.let {
            InfoRowUiModel(R.string.label_cpu_hardware, UiText.Dynamic(it))
        },
        InfoRowUiModel(R.string.label_cpu_governor, ValueFormatter.list(info.governors)),
        InfoRowUiModel(R.string.label_cpu_thermal_status, thermalStatus(info.thermalStatus)),
        InfoRowUiModel(
            R.string.label_cpu_thermal_headroom,
            info.thermalHeadroom?.let { UiText.res(R.string.value_percent_decimal, it * 100f) }
                ?: ValueFormatter.unavailable,
        ),
        listRow(R.string.label_cpu_core_details, info.cores.map(::coreEntry)),
        listRow(
            R.string.label_cpu_proc_cpuinfo,
            CpuSysFsParser.parseEntries(info.procCpuInfo).map { (key, value) ->
                ListEntryUiModel(key, value.ifEmpty { null }?.let(UiText::Dynamic))
            },
        ),
    )

    private fun gpuRows(gpu: GpuInfo) = listOfNotNull(
        InfoRowUiModel(R.string.label_gpu_renderer, ValueFormatter.text(gpu.renderer)),
        InfoRowUiModel(R.string.label_gpu_vendor, ValueFormatter.text(gpu.vendor)),
        gpu.chip?.let { InfoRowUiModel(R.string.label_gpu_chip, UiText.Dynamic(it)) },
        gpu.maxFreqKhz?.let { InfoRowUiModel(R.string.label_gpu_max_frequency, ValueFormatter.frequencyKhz(it)) },
        InfoRowUiModel(R.string.label_gpu_opengl_es, ValueFormatter.text(gpu.glEsVersion)),
        InfoRowUiModel(R.string.label_gpu_driver, ValueFormatter.text(gpu.glVersion)),
        InfoRowUiModel(
            R.string.label_gpu_vulkan,
            gpu.vulkanVersion?.let(UiText::Dynamic) ?: UiText.res(R.string.common_not_supported),
        ),
        listRow(R.string.label_gpu_extensions, gpu.glExtensions.map { ListEntryUiModel(it) }),
    )

    /** `AArch64 Processor rev 1 (aarch64) · 64-bit`; the kernel architecture when the name is missing. */
    private fun processor(info: CpuInfo): UiText {
        val name = info.processorName ?: info.kernelArchitecture ?: return ValueFormatter.unavailable
        val bits = UiText.res(if (info.is64Bit) R.string.value_64_bit else R.string.value_32_bit)
        return UiText.Joined(listOf(UiText.Dynamic(name), bits), " · ")
    }

    private fun coreArchitecture(info: CpuInfo): UiText = info.soc?.cpuName?.let(UiText::Dynamic)
        ?: info.clusters.mapNotNull { it.coreName }.distinct().joinToString(" + ").ifEmpty { null }
            ?.let(UiText::Dynamic)
        ?: ValueFormatter.unavailable

    private fun coreEntry(core: CpuCore): ListEntryUiModel {
        val parts = listOfNotNull(
            core.coreName?.let(UiText::Dynamic),
            core.maxFreqKhz?.let { frequencyRange(core.minFreqKhz, it) },
        )
        return ListEntryUiModel("cpu${core.id}", if (parts.isEmpty()) null else UiText.Joined(parts, " · "))
    }

    private fun frequencyRange(minKhz: Long?, maxKhz: Long): UiText = if (minKhz == null || minKhz >= maxKhz) {
        ValueFormatter.frequencyKhz(maxKhz)
    } else {
        UiText.res(R.string.value_frequency_range, ValueFormatter.frequencyKhz(minKhz), ValueFormatter.frequencyKhz(maxKhz))
    }

    private fun listRow(@StringRes label: Int, entries: List<ListEntryUiModel>): InfoRowUiModel? =
        if (entries.isEmpty()) {
            null
        } else {
            InfoRowUiModel(
                label,
                ValueFormatter.number(entries.size),
                action = RowAction.ShowList(UiText.res(label), entries),
            )
        }

    private fun liveRows(cores: List<CpuCore>, frequencies: List<CpuCoreFrequency>): List<InfoRowUiModel> {
        if (frequencies.isEmpty()) {
            return listOf(
                InfoRowUiModel(R.string.label_cpu_live_frequency, UiText.res(R.string.value_cpu_live_unavailable)),
            )
        }
        val coresById = cores.associateBy { it.id }
        return frequencies.map { frequency -> coreRow(frequency, coresById[frequency.coreId]) }
    }

    private fun coreRow(frequency: CpuCoreFrequency, core: CpuCore?): InfoRowUiModel {
        val label = UiText.res(R.string.label_cpu_core, frequency.coreId)
        val current = frequency.currentKhz
            ?: return InfoRowUiModel(label, UiText.res(R.string.value_cpu_offline))
        val min = core?.minFreqKhz
        val max = core?.maxFreqKhz
        if (min == null || max == null || max <= min) {
            return InfoRowUiModel(label, ValueFormatter.frequencyKhz(current))
        }
        val value = UiText.res(
            R.string.value_cpu_core_frequency,
            ValueFormatter.frequencyKhz(current),
            ValueFormatter.frequencyKhz(min),
            ValueFormatter.frequencyKhz(max),
        )
        val progress = ((current - min) * 100 / (max - min)).toInt().coerceIn(0, 100)
        return InfoRowUiModel(label, value, progress)
    }

    /** One line per cluster: `4 × 300 MHz – 1.90 GHz · Cortex-A55`. */
    private fun clusters(info: CpuInfo): UiText {
        if (info.clusters.isEmpty()) return ValueFormatter.unavailable
        return UiText.Joined(
            info.clusters.map { cluster ->
                val line = UiText.res(
                    R.string.value_cpu_cluster,
                    cluster.coreCount,
                    frequencyRange(cluster.minFreqKhz, cluster.maxFreqKhz),
                )
                cluster.coreName?.let { UiText.Joined(listOf(line, UiText.Dynamic(it)), " · ") } ?: line
            },
            separator = "\n",
        )
    }

    private fun thermalStatus(status: ThermalStatus?): UiText = when (status) {
        null -> ValueFormatter.unavailable
        ThermalStatus.NONE -> UiText.res(R.string.value_thermal_none)
        ThermalStatus.LIGHT -> UiText.res(R.string.value_thermal_light)
        ThermalStatus.MODERATE -> UiText.res(R.string.value_thermal_moderate)
        ThermalStatus.SEVERE -> UiText.res(R.string.value_thermal_severe)
        ThermalStatus.CRITICAL -> UiText.res(R.string.value_thermal_critical)
        ThermalStatus.EMERGENCY -> UiText.res(R.string.value_thermal_emergency)
        ThermalStatus.SHUTDOWN -> UiText.res(R.string.value_thermal_shutdown)
    }
}
