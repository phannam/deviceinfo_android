package vn.npstudio.deviceinfo.data.source

import kotlin.math.abs

object ThermalZoneParser {

    private val ZONE_DIR = Regex("""thermal_zone(\d+)""")

    /** Plausible readings for a phone; anything else is an unplugged or broken sensor. */
    private val VALID_RANGE = -40.0..150.0

    fun zoneIndex(directoryName: String): Int? = ZONE_DIR.matchEntire(directoryName)?.groupValues?.get(1)?.toIntOrNull()

    /**
     * Most kernels report millidegrees (`36100`), some tenths (`361`) or whole degrees (`36`).
     * Zero means the sensor is not connected.
     */
    fun celsius(raw: String?): Double? {
        val value = raw?.trim()?.toDoubleOrNull() ?: return null
        if (value == 0.0) return null
        val celsius = when {
            abs(value) >= 1_000 -> value / 1_000
            abs(value) >= 200 -> value / 10
            else -> value
        }
        return celsius.takeIf { it in VALID_RANGE }
    }
}
