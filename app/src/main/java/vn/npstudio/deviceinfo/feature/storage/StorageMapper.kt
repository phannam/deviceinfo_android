package vn.npstudio.deviceinfo.feature.storage

import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.domain.model.MemoryInfo
import vn.npstudio.deviceinfo.domain.model.StorageType
import vn.npstudio.deviceinfo.domain.model.StorageVolume
import vn.npstudio.deviceinfo.ui.format.ValueFormatter
import vn.npstudio.deviceinfo.ui.list.InfoRowUiModel
import kotlin.math.roundToInt

object StorageMapper {

    fun volumes(volumes: List<StorageVolume>): List<StorageVolumeUiModel> = volumes.map(::volume)

    fun volume(volume: StorageVolume): StorageVolumeUiModel {
        val used = volume.totalBytes - volume.freeBytes
        return StorageVolumeUiModel(
            title = title(volume),
            type = volume.type?.let(::typeName),
            usedPercent = percent(used, volume.totalBytes),
            summary = UiText.res(
                R.string.value_storage_summary,
                ValueFormatter.bytes(used),
                ValueFormatter.bytes(volume.totalBytes),
                ValueFormatter.bytes(volume.freeBytes),
            ),
            segments = segments(volume),
            showActions = volume.primary,
        )
    }

    /** RAM as a card like a volume: used vs available. Null when the total is unknown. */
    fun ram(ram: MemoryInfo): StorageVolumeUiModel? {
        val total = ram.totalBytes?.takeIf { it > 0 } ?: return null
        val available = (ram.availableBytes ?: return null).coerceIn(0, total)
        val used = total - available
        return StorageVolumeUiModel(
            title = UiText.res(R.string.section_ram),
            type = null,
            usedPercent = percent(used, total),
            summary = UiText.res(
                R.string.value_storage_summary,
                ValueFormatter.bytes(used),
                ValueFormatter.bytes(total),
                ValueFormatter.bytes(available),
            ),
            segments = listOf(
                segment(R.string.storage_segment_used, R.color.storage_segment_apps, used, total),
                segment(R.string.storage_segment_free, R.color.storage_segment_free, available, total),
            ),
            showActions = false,
            icon = R.drawable.ic_memory,
        )
    }

    /** Share-report rows: one name row per volume, then its segments. */
    fun map(volumes: List<StorageVolume>): List<InfoRowUiModel> = volumes.flatMap { volume ->
        val model = volume(volume)
        listOfNotNull(
            InfoRowUiModel(R.string.label_storage_volume, model.title),
            model.type?.let { InfoRowUiModel(R.string.label_storage_type, UiText.Dynamic(it)) },
            InfoRowUiModel(R.string.label_storage_used, UiText.Joined(listOf(model.summary, model.usedPercent), " · ")),
        ) + model.segments.map { InfoRowUiModel(it.label, it.value) }
    }

    fun typeName(type: StorageType): String = when (type) {
        StorageType.UFS -> "UFS"
        StorageType.EMMC -> "eMMC"
        StorageType.NVME -> "NVMe"
    }

    private fun title(volume: StorageVolume): UiText = when {
        volume.primary -> UiText.res(R.string.storage_internal)
        volume.name != null -> UiText.Dynamic(volume.name)
        else -> UiText.res(R.string.storage_removable)
    }

    private fun segments(volume: StorageVolume): List<StorageSegmentUiModel> {
        val total = volume.totalBytes
        val used = total - volume.freeBytes
        val system = volume.systemBytes?.coerceAtMost(used)
        val usedSegments = if (system == null) {
            listOf(segment(R.string.storage_segment_used, R.color.storage_segment_apps, used, total))
        } else {
            listOf(
                segment(R.string.storage_segment_apps, R.color.storage_segment_apps, used - system, total),
                segment(R.string.storage_segment_system, R.color.storage_segment_system, system, total),
            )
        }
        return usedSegments + segment(R.string.storage_segment_free, R.color.storage_segment_free, volume.freeBytes, total)
    }

    private fun segment(label: Int, color: Int, bytes: Long, total: Long) = StorageSegmentUiModel(
        label = label,
        color = color,
        value = UiText.Joined(listOf(ValueFormatter.bytes(bytes), percent(bytes, total)), " · "),
        fraction = if (total > 0) (bytes.toDouble() / total).toFloat().coerceIn(0f, 1f) else 0f,
    )

    private fun percent(part: Long, total: Long): UiText {
        val value = if (total > 0) (part * 1_000.0 / total).roundToInt() / 10.0 else 0.0
        return UiText.res(R.string.value_percent_decimal, value)
    }
}
