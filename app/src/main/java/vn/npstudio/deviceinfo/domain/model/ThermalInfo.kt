package vn.npstudio.deviceinfo.domain.model

/** One readable `/sys/class/thermal/thermal_zoneN`; [type] is the kernel name, such as `cpu-0-0` or `battery`. */
data class ThermalZone(val index: Int, val type: String, val celsius: Double)

/** Zones are sorted by [ThermalZone.index]; empty when the kernel or SELinux hides them. */
data class ThermalInfo(
    val zones: List<ThermalZone>,
    val status: ThermalStatus?,
    val headroom: Float?,
    val batteryCelsius: Double?,
)
