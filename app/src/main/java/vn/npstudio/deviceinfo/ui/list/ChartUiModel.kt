package vn.npstudio.deviceinfo.ui.list

import vn.npstudio.deviceinfo.common.text.UiText

/**
 * Live line chart card under the hero. [points] are oldest first (null is a gap) and fill the right end of an
 * x axis that always spans [capacity] samples, so the line scrolls left as samples arrive. [modes] are the
 * toggle labels; the fragment receives the tapped index.
 */
data class ChartUiModel(
    val value: UiText,
    val caption: UiText?,
    val modes: List<UiText>,
    val selectedMode: Int,
    val points: List<Float?>,
    val capacity: Int,
    val axisMin: Float,
    val axisMax: Float,
    val axisMinLabel: UiText,
    val axisMaxLabel: UiText,
    val timeLabels: List<UiText>,
)
