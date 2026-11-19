package vn.npstudio.deviceinfo.feature.battery

import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.ui.format.ValueFormatter
import vn.npstudio.deviceinfo.ui.list.ChartUiModel
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

object BatteryChartMapper {

    /** Two minutes of samples at the 2 s battery poll. */
    const val HISTORY_SIZE = 60

    private const val MIN_AXIS_WATTS = 1f
    private const val MIN_AXIS_MILLIAMPS = 100f

    fun chart(samples: List<BatterySample>, mode: BatteryChartMode): ChartUiModel {
        val points = samples.map { if (mode == BatteryChartMode.POWER) it.powerWatts else it.currentMilliamps }
        val values = points.filterNotNull()
        val minSpan = if (mode == BatteryChartMode.POWER) MIN_AXIS_WATTS else MIN_AXIS_MILLIAMPS
        var top = axisBound(values.maxOrNull() ?: 0f, minSpan)
        // Negated only when non-zero so an all-positive history does not label its floor "-0.0 W".
        var bottom = axisBound(-(values.minOrNull() ?: 0f), minSpan).let { if (it == 0f) 0f else -it }
        if (top == 0f && bottom == 0f) {
            top = minSpan
            bottom = -minSpan
        }
        return ChartUiModel(
            value = points.lastOrNull()?.let { format(it, mode, axis = false) } ?: ValueFormatter.unavailable,
            caption = UiText.res(R.string.battery_chart_caption),
            modes = listOf(UiText.res(R.string.label_battery_power), UiText.res(R.string.battery_chart_mode_current)),
            selectedMode = mode.ordinal,
            points = points,
            capacity = HISTORY_SIZE,
            axisMin = bottom,
            axisMax = top,
            axisMinLabel = format(bottom, mode, axis = true),
            axisMaxLabel = format(top, mode, axis = true),
            timeLabels = listOf(
                UiText.res(R.string.chart_minutes_ago, 2),
                UiText.res(R.string.chart_minutes_ago, 1),
                UiText.res(R.string.chart_now),
            ),
        )
    }

    /** Rounds a positive extreme up to 1, 2 or 5 × 10ⁿ, at least [minSpan]; 0 when there is nothing above zero. */
    fun axisBound(value: Float, minSpan: Float): Float {
        if (value <= 0f) return 0f
        val magnitude = 10.0.pow(floor(log10(value.toDouble()))).toFloat()
        val fraction = value / magnitude
        val nice = when {
            fraction <= 1f -> 1f
            fraction <= 2f -> 2f
            fraction <= 5f -> 5f
            else -> 10f
        } * magnitude
        return maxOf(nice, minSpan)
    }

    private fun format(value: Float, mode: BatteryChartMode, axis: Boolean): UiText = when (mode) {
        BatteryChartMode.POWER -> UiText.res(if (axis) R.string.value_watts_axis else R.string.value_watts, value)
        BatteryChartMode.CURRENT -> UiText.res(R.string.value_milliamps, value.roundToInt())
    }
}
