package vn.npstudio.deviceinfo.data.source

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.npstudio.deviceinfo.domain.model.ThermalZone
import java.io.File
import javax.inject.Inject

interface ThermalDataSource {
    /** Readable zones in index order; empty when the thermal sysfs is hidden from apps. */
    fun readZones(): List<ThermalZone>

    /** `EXTRA_TEMPERATURE` from the sticky battery broadcast, in tenths of a degree. */
    fun batteryTemperatureTenths(): Int?
}

class ThermalDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val sysFsReader: SysFsReader,
) : ThermalDataSource {

    override fun readZones(): List<ThermalZone> {
        val directories = runCatching { File(THERMAL_ROOT).listFiles() }.getOrNull().orEmpty()
        return directories
            .mapNotNull { directory -> ThermalZoneParser.zoneIndex(directory.name)?.let { it to directory.path } }
            .sortedBy { it.first }
            .mapNotNull { (index, path) ->
                val celsius = ThermalZoneParser.celsius(sysFsReader.read("$path/temp")) ?: return@mapNotNull null
                ThermalZone(index, sysFsReader.read("$path/type") ?: "thermal_zone$index", celsius)
            }
    }

    override fun batteryTemperatureTenths(): Int? {
        val sticky = ContextCompat.registerReceiver(
            context,
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        ) ?: return null
        return sticky.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }
    }

    private companion object {
        const val THERMAL_ROOT = "/sys/class/thermal"
    }
}
