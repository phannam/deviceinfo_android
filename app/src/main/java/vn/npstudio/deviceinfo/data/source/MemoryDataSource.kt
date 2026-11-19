package vn.npstudio.deviceinfo.data.source

import android.app.ActivityManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.npstudio.deviceinfo.domain.model.MemoryInfo
import javax.inject.Inject

interface MemoryDataSource {
    fun readRam(): MemoryInfo
}

class MemoryDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : MemoryDataSource {

    override fun readRam(): MemoryInfo {
        val activityManager = context.getSystemService(ActivityManager::class.java)
            ?: return MemoryInfo(null, null, null, null)
        val info = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
        return MemoryInfo(
            totalBytes = info.totalMem.takeIf { it > 0 },
            availableBytes = info.availMem.takeIf { it >= 0 },
            lowMemoryThresholdBytes = info.threshold.takeIf { it > 0 },
            lowMemory = info.lowMemory,
        )
    }

}
