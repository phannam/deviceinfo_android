package vn.npstudio.deviceinfo.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import vn.npstudio.deviceinfo.data.source.CameraDataSource
import vn.npstudio.deviceinfo.domain.model.CameraInfo
import vn.npstudio.deviceinfo.domain.model.LensFacing
import vn.npstudio.deviceinfo.domain.repository.CameraRepository
import javax.inject.Inject

class CameraRepositoryImpl @Inject constructor(
    private val cameraDataSource: CameraDataSource,
    private val ioDispatcher: CoroutineDispatcher,
) : CameraRepository {

    /** Back cameras first, then front and external; ties keep the system order. */
    override suspend fun getCameras(): List<CameraInfo> = withContext(ioDispatcher) {
        cameraDataSource.getCameras().sortedBy { it.facing?.ordinal ?: LensFacing.entries.size }
    }
}
