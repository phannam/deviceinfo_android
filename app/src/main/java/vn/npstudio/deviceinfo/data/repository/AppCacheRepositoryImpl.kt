package vn.npstudio.deviceinfo.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import vn.npstudio.deviceinfo.data.source.AppCacheDataSource
import vn.npstudio.deviceinfo.domain.model.AppCache
import vn.npstudio.deviceinfo.domain.repository.AppCacheRepository
import javax.inject.Inject

class AppCacheRepositoryImpl @Inject constructor(
    private val dataSource: AppCacheDataSource,
    private val ioDispatcher: CoroutineDispatcher,
) : AppCacheRepository {
    override fun hasUsageAccess(): Boolean = dataSource.hasUsageAccess()

    override suspend fun caches(): List<AppCache> = withContext(ioDispatcher) { dataSource.read() }
}
