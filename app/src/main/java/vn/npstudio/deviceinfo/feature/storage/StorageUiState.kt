package vn.npstudio.deviceinfo.feature.storage

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText

data class StorageUiState(
    val loading: Boolean = true,
    val ram: StorageVolumeUiModel? = null,
    val volumes: List<StorageVolumeUiModel> = emptyList(),
)

/** [showActions] adds the Clean and Analyze buttons; only the primary volume has them. */
data class StorageVolumeUiModel(
    val title: UiText,
    val type: String?,
    val usedPercent: UiText,
    val summary: UiText,
    val segments: List<StorageSegmentUiModel>,
    val showActions: Boolean,
    @param:DrawableRes val icon: Int = R.drawable.ic_sd_storage,
)

/** [fraction] is the segment's share of the volume, 0-1. */
data class StorageSegmentUiModel(
    @param:StringRes val label: Int,
    @param:ColorRes val color: Int,
    val value: UiText,
    val fraction: Float,
)
