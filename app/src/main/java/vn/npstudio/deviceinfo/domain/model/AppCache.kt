package vn.npstudio.deviceinfo.domain.model

/** Cache size of one launcher app, from `StorageStatsManager.queryStatsForPackage`. */
data class AppCache(val packageName: String, val label: String, val cacheBytes: Long)
