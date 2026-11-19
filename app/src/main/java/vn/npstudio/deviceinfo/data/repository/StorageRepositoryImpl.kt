package vn.npstudio.deviceinfo.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import vn.npstudio.deviceinfo.data.source.StorageVolumeDataSource
import vn.npstudio.deviceinfo.domain.model.StorageVolume
import vn.npstudio.deviceinfo.domain.repository.StorageRepository
import javax.inject.Inject

class StorageRepositoryImpl @Inject constructor(
    private val dataSource: StorageVolumeDataSource,
    private val ioDispatcher: CoroutineDispatcher,
) : StorageRepository {

    override suspend fun getVolumes(): List<StorageVolume> = withContext(ioDispatcher) { dataSource.readVolumes() }
}
