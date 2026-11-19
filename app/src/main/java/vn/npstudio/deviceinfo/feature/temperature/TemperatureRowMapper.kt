package vn.npstudio.deviceinfo.feature.temperature

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.domain.model.TemperatureUnit
import vn.npstudio.deviceinfo.domain.model.ThermalInfo
import vn.npstudio.deviceinfo.domain.model.ThermalZone
import vn.npstudio.deviceinfo.feature.cpu.CpuRowMapper
import vn.npstudio.deviceinfo.ui.format.ValueFormatter
import vn.npstudio.deviceinfo.ui.list.HeroUiModel
import vn.npstudio.deviceinfo.ui.list.InfoRowUiModel
import vn.npstudio.deviceinfo.ui.list.InfoSection
import kotlin.math.roundToInt

/** Groups zones by their kernel name; the first matching rule wins. */
enum class ThermalCategory(@param:StringRes val title: Int, @param:DrawableRes val icon: Int) {
    CPU(R.string.section_thermal_cpu, R.drawable.ic_memory),
    GPU(R.string.section_thermal_gpu, R.drawable.ic_gpu),
    BATTERY(R.string.section_thermal_battery, R.drawable.ic_battery_std),
    PMIC(R.string.section_thermal_pmic, R.drawable.ic_flash_on),
    BOARD(R.string.section_thermal_board, R.drawable.ic_smartphone),
    OTHER(R.string.section_thermal_other, R.drawable.ic_thermometer),
}

object TemperatureRowMapper {

    private const val SEPARATOR = " · "

    private val BATTERY_KEYS = listOf("battery", "batt", "bms", "charger", "chg", "usb")
    private val GPU_KEYS = listOf("gpu", "g3d", "mali")
    private val CPU_KEYS = listOf("cpu", "cluster", "apc", "core", "little", "big", "mid")
    private val BOARD_KEYS = listOf("therm", "skin", "board", "case", "ntc", "ambient")

    fun category(type: String): ThermalCategory {
        val name = type.lowercase()
        return when {
            BATTERY_KEYS.any { it in name } -> ThermalCategory.BATTERY
            GPU_KEYS.any { it in name } -> ThermalCategory.GPU
            CPU_KEYS.any { it in name } -> ThermalCategory.CPU
            name.startsWith("pm") || "pmic" in name -> ThermalCategory.PMIC
            BOARD_KEYS.any { it in name } -> ThermalCategory.BOARD
            else -> ThermalCategory.OTHER
        }
    }

    fun hero(info: ThermalInfo, unit: TemperatureUnit): HeroUiModel {
        val status = info.status?.let { UiText.res(R.string.hero_thermal_status, CpuRowMapper.thermalStatus(it)) }
        val hottest = info.zones.maxByOrNull { it.celsius }
        val coolest = info.zones.minByOrNull { it.celsius }
        if (hottest == null || coolest == null) {
            return HeroUiModel(
                badge = info.batteryCelsius?.let { degrees(it, unit) },
                badgeLabel = info.batteryCelsius?.let { UiText.res(R.string.hero_temperature_battery) },
                badgeIcon = R.drawable.ic_thermometer.takeIf { info.batteryCelsius == null },
                title = UiText.res(R.string.temperature_zones_hidden_title),
                subtitle = UiText.res(R.string.temperature_zones_hidden_hint),
                detail = status,
            )
        }
        return HeroUiModel(
            badge = degrees(hottest.celsius, unit),
            badgeLabel = UiText.res(R.string.hero_temperature_max),
            title = UiText.Dynamic(hottest.type),
            subtitle = UiText.Joined(
                listOf(
                    UiText.res(R.string.hero_temperature_min, temperature(coolest.celsius, unit), coolest.type),
                    UiText.res(R.string.hero_temperature_avg, temperature(average(info.zones), unit)),
                ),
                SEPARATOR,
            ),
            detail = UiText.Joined(
                listOfNotNull(status, UiText.res(R.string.hero_temperature_zones, info.zones.size)),
                SEPARATOR,
            ),
        )
    }

    /** Overview first, then one card per non-empty [ThermalCategory]. */
    fun sections(info: ThermalInfo, unit: TemperatureUnit): List<InfoSection> {
        val labels = zoneLabels(info.zones)
        val groups = info.zones.groupBy { category(it.type) }
        return listOf(InfoSection(R.string.section_thermal_overview, R.drawable.ic_show_chart, overviewRows(info, unit))) +
            ThermalCategory.entries.mapNotNull { category ->
                groups[category]?.let { zones ->
                    InfoSection(
                        category.title,
                        category.icon,
                        zones.map { InfoRowUiModel(labels.getValue(it), temperature(it.celsius, unit)) },
                    )
                }
            }
    }

    /** Share report: overview rows followed by every zone. */
    fun map(info: ThermalInfo, unit: TemperatureUnit): List<InfoRowUiModel> = sections(info, unit).flatMap { it.rows }

    fun average(zones: List<ThermalZone>): Double = zones.map { it.celsius }.average()

    fun temperature(celsius: Double, unit: TemperatureUnit): UiText = when (unit) {
        TemperatureUnit.CELSIUS -> UiText.res(R.string.value_temperature_celsius, celsius)
        TemperatureUnit.FAHRENHEIT -> UiText.res(R.string.value_temperature_fahrenheit, fahrenheit(celsius))
    }

    private fun overviewRows(info: ThermalInfo, unit: TemperatureUnit): List<InfoRowUiModel> {
        val zones = info.zones
        val hottest = zones.maxByOrNull { it.celsius }
        val coolest = zones.minByOrNull { it.celsius }
        return listOfNotNull(
            InfoRowUiModel(R.string.label_cpu_thermal_status, CpuRowMapper.thermalStatus(info.status)),
            InfoRowUiModel(
                R.string.label_cpu_thermal_headroom,
                info.headroom?.let { UiText.res(R.string.value_percent_decimal, it * 100f) } ?: ValueFormatter.unavailable,
            ),
            InfoRowUiModel(
                R.string.label_temperature_battery,
                info.batteryCelsius?.let { temperature(it, unit) } ?: ValueFormatter.unavailable,
            ),
            InfoRowUiModel(
                R.string.label_temperature_zones,
                if (zones.isEmpty()) UiText.res(R.string.temperature_zones_hidden_value) else ValueFormatter.number(zones.size),
            ),
            hottest?.let { InfoRowUiModel(R.string.label_temperature_hottest, zoneValue(it, unit)) },
            coolest?.let { InfoRowUiModel(R.string.label_temperature_coolest, zoneValue(it, unit)) },
            zones.takeIf { it.isNotEmpty() }?.let {
                InfoRowUiModel(R.string.label_temperature_average, temperature(average(it), unit))
            },
        )
    }

    /** Kernel names can repeat; repeated ones get their zone number so each row stays distinct. */
    private fun zoneLabels(zones: List<ThermalZone>): Map<ThermalZone, UiText> {
        val counts = zones.groupingBy { it.type }.eachCount()
        return zones.associateWith {
            if (counts.getValue(it.type) > 1) UiText.res(R.string.temperature_zone_numbered, it.type, it.index) else UiText.Dynamic(it.type)
        }
    }

    private fun zoneValue(zone: ThermalZone, unit: TemperatureUnit): UiText =
        UiText.Joined(listOf(temperature(zone.celsius, unit), UiText.Dynamic(zone.type)), SEPARATOR)

    private fun degrees(celsius: Double, unit: TemperatureUnit): String {
        val value = if (unit == TemperatureUnit.FAHRENHEIT) fahrenheit(celsius) else celsius
        return "${value.roundToInt()}°"
    }

    private fun fahrenheit(celsius: Double): Double = celsius * 9 / 5 + 32
}
