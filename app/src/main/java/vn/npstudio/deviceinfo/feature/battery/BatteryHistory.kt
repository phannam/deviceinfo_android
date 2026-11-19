package vn.npstudio.deviceinfo.feature.battery

import vn.npstudio.deviceinfo.domain.model.BatteryInfo

enum class BatteryChartMode { POWER, CURRENT }

/** One chart reading; null when the device does not report the value. */
data class BatterySample(val powerWatts: Float?, val currentMilliamps: Float?) {
    companion object {
        fun of(info: BatteryInfo) = BatterySample(
            powerWatts = BatteryRowMapper.powerWatts(info)?.toFloat(),
            currentMilliamps = info.currentNowMicroamps?.let { it / 1_000f },
        )
    }
}

/** Keeps the latest [capacity] samples, oldest first. */
class BatteryHistory(private val capacity: Int) {

    var samples: List<BatterySample> = emptyList()
        private set

    fun add(info: BatteryInfo): List<BatterySample> {
        samples = (samples + BatterySample.of(info)).takeLast(capacity)
        return samples
    }
}
