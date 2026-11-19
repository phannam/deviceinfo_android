package vn.npstudio.deviceinfo.feature.battery

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.ui.format.ValueFormatter

class BatteryChartMapperTest {

    @Test
    fun axisBound_roundsUpToNiceStepsWithMinimum() {
        assertEquals(0f, BatteryChartMapper.axisBound(0f, 1f))
        assertEquals(1f, BatteryChartMapper.axisBound(0.2f, 1f))
        assertEquals(2f, BatteryChartMapper.axisBound(1.9f, 1f))
        assertEquals(5f, BatteryChartMapper.axisBound(4.2f, 1f))
        assertEquals(10f, BatteryChartMapper.axisBound(7f, 1f))
        assertEquals(2_000f, BatteryChartMapper.axisBound(1_200f, 100f))
    }

    @Test
    fun chart_axisCoversBothSignsAndKeepsGaps() {
        val samples = listOf(
            BatterySample(powerWatts = 1.9f, currentMilliamps = 450f),
            BatterySample(powerWatts = null, currentMilliamps = null),
            BatterySample(powerWatts = -3.1f, currentMilliamps = -700f),
        )

        val power = BatteryChartMapper.chart(samples, BatteryChartMode.POWER)
        assertEquals(listOf(1.9f, null, -3.1f), power.points)
        assertEquals(2f, power.axisMax)
        assertEquals(-5f, power.axisMin)
        assertEquals(UiText.res(R.string.value_watts, -3.1f), power.value)
        assertEquals(UiText.res(R.string.value_watts_axis, -5f), power.axisMinLabel)

        val current = BatteryChartMapper.chart(samples, BatteryChartMode.CURRENT)
        assertEquals(500f, current.axisMax)
        assertEquals(-1_000f, current.axisMin)
        assertEquals(UiText.res(R.string.value_milliamps, -700), current.value)
    }

    @Test
    fun chart_withoutDataUsesSymmetricMinimumAxis() {
        val chart = BatteryChartMapper.chart(emptyList(), BatteryChartMode.POWER)

        assertEquals(1f, chart.axisMax)
        assertEquals(-1f, chart.axisMin)
        assertEquals(ValueFormatter.unavailable, chart.value)
    }
}
