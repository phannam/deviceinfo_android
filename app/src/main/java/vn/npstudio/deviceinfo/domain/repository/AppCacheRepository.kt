package vn.npstudio.deviceinfo.domain.repository

import vn.npstudio.deviceinfo.domain.model.AppCache

interface AppCacheRepository {
    /** Reading other apps' cache sizes needs the Usage Access special permission. */
    fun hasUsageAccess(): Boolean

    /** Launcher apps with a non-empty cache, largest first; empty without usage access. */
    suspend fun caches(): List<AppCache>
}
