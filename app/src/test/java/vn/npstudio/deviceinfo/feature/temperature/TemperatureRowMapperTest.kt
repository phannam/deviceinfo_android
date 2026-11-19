package vn.npstudio.deviceinfo.feature.temperature

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.domain.model.TemperatureUnit
import vn.npstudio.deviceinfo.domain.model.ThermalStatus
import vn.npstudio.deviceinfo.domain.model.ThermalZone
import vn.npstudio.deviceinfo.feature.cpu.CpuRowMapper
import vn.npstudio.deviceinfo.testing.sampleThermalInfo
import vn.npstudio.deviceinfo.ui.list.InfoRowUiModel

class TemperatureRowMapperTest {

    private val celsius = TemperatureUnit.CELSIUS

    @Test
    fun category_groupsCommonKernelNames() {
        mapOf(
            "cpu-1-3" to ThermalCategory.CPU,
            "mtktscpu" to ThermalCategory.CPU,
            "BIG" to ThermalCategory.CPU,
            "G3D" to ThermalCategory.GPU,
            "gpuss-1" to ThermalCategory.GPU,
            "battery" to ThermalCategory.BATTERY,
            "usb_pwr_therm" to ThermalCategory.BATTERY,
            "pm8998_tz" to ThermalCategory.PMIC,
            "mtktspmic" to ThermalCategory.PMIC,
            "xo_therm" to ThermalCategory.BOARD,
            "skin-therm" to ThermalCategory.BOARD,
            "tsens_tz_sensor7" to ThermalCategory.OTHER,
            "ac" to ThermalCategory.OTHER,
        ).forEach { (type, expected) -> assertEquals(type, expected, TemperatureRowMapper.category(type)) }
    }

    @Test
    fun hero_showsHottestCoolestAndAverage() {
        val hero = TemperatureRowMapper.hero(sampleThermalInfo, celsius)

        assertEquals("42°", hero.badge)
        assertEquals(UiText.res(R.string.hero_temperature_max), hero.badgeLabel)
        assertEquals(UiText.Dynamic("cpu-0-0"), hero.title)
        val average = TemperatureRowMapper.average(sampleThermalInfo.zones)
        assertEquals(
            UiText.Joined(
                listOf(
                    UiText.res(R.string.hero_temperature_min, UiText.res(R.string.value_temperature_celsius, 30.0), "quiet_therm"),
                    UiText.res(R.string.hero_temperature_avg, UiText.res(R.string.value_temperature_celsius, average)),
                ),
                " · ",
            ),
            hero.subtitle,
        )
        assertEquals("107°", TemperatureRowMapper.hero(sampleThermalInfo, TemperatureUnit.FAHRENHEIT).badge)
    }

    @Test
    fun hero_fallsBackToBatteryWhenZonesAreHidden() {
        val hidden = sampleThermalInfo.copy(zones = emptyList())

        val hero = TemperatureRowMapper.hero(hidden, celsius)
        assertEquals("33°", hero.badge)
        assertEquals(UiText.res(R.string.temperature_zones_hidden_title), hero.title)

        val bare = TemperatureRowMapper.hero(hidden.copy(batteryCelsius = null, status = null), celsius)
        assertNull(bare.badge)
        assertEquals(R.drawable.ic_thermometer, bare.badgeIcon)
        assertNull(bare.detail)
    }

    @Test
    fun sections_groupZonesInCategoryOrderAfterOverview() {
        val sections = TemperatureRowMapper.sections(sampleThermalInfo, celsius)

        assertEquals(
            listOf(
                R.string.section_thermal_overview,
                R.string.section_thermal_cpu,
                R.string.section_thermal_gpu,
                R.string.section_thermal_battery,
                R.string.section_thermal_pmic,
                R.string.section_thermal_board,
                R.string.section_thermal_other,
            ).map { UiText.res(it) },
            sections.map { it.title },
        )
        assertEquals(
            listOf(InfoRowUiModel(UiText.Dynamic("battery"), UiText.res(R.string.value_temperature_celsius, 33.3))),
            sections[3].rows,
        )
        val overview = sections.first().rows.associate { it.label to it.value }
        assertEquals(CpuRowMapper.thermalStatus(ThermalStatus.NONE), overview[UiText.res(R.string.label_cpu_thermal_status)])
        assertEquals(UiText.res(R.string.value_percent_decimal, 0.42f * 100f), overview[UiText.res(R.string.label_cpu_thermal_headroom)])
        assertEquals(UiText.Dynamic("6"), overview[UiText.res(R.string.label_temperature_zones)])
    }

    @Test
    fun sections_numberRepeatedNamesAndReportHiddenZones() {
        val twins = sampleThermalInfo.copy(zones = listOf(ThermalZone(3, "battery", 30.0), ThermalZone(8, "battery", 31.0)))
        val battery = TemperatureRowMapper.sections(twins, celsius).last()
        assertEquals(
            listOf(UiText.res(R.string.temperature_zone_numbered, "battery", 3), UiText.res(R.string.temperature_zone_numbered, "battery", 8)),
            battery.rows.map { it.label },
        )

        val hidden = TemperatureRowMapper.sections(sampleThermalInfo.copy(zones = emptyList()), celsius)
        assertEquals(1, hidden.size)
        assertEquals(
            UiText.res(R.string.temperature_zones_hidden_value),
            hidden.single().rows.single { it.label == UiText.res(R.string.label_temperature_zones) }.value,
        )
        assertEquals(hidden.single().rows, TemperatureRowMapper.map(sampleThermalInfo.copy(zones = emptyList()), celsius))
    }

    @Test
    fun temperature_convertsToFahrenheit() {
        assertEquals(
            UiText.res(R.string.value_temperature_fahrenheit, 37.0 * 9 / 5 + 32),
            TemperatureRowMapper.temperature(37.0, TemperatureUnit.FAHRENHEIT),
        )
    }
}
