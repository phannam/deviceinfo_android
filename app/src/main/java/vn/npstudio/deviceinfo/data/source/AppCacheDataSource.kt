package vn.npstudio.deviceinfo.data.source

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.os.storage.StorageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.npstudio.deviceinfo.domain.model.AppCache
import javax.inject.Inject

interface AppCacheDataSource {
    fun hasUsageAccess(): Boolean

    /** Blocking. */
    fun read(): List<AppCache>
}

class AppCacheDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : AppCacheDataSource {

    override fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        @Suppress("DEPRECATION")
        val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    override fun read(): List<AppCache> {
        if (!hasUsageAccess()) return emptyList()
        val stats = context.getSystemService(StorageStatsManager::class.java) ?: return emptyList()
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val user = Process.myUserHandle()
        return pm.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .mapNotNull { app ->
                val bytes = runCatching {
                    stats.queryStatsForPackage(StorageManager.UUID_DEFAULT, app.packageName, user).cacheBytes
                }.getOrNull() ?: return@mapNotNull null
                AppCache(app.packageName, pm.getApplicationLabel(app).toString(), bytes).takeIf { bytes > 0 }
            }
            .sortedByDescending { it.cacheBytes }
    }
}
