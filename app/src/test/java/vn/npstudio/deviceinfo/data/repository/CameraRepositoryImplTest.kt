package vn.npstudio.deviceinfo.data.repository

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import vn.npstudio.deviceinfo.data.source.CameraDataSource
import vn.npstudio.deviceinfo.domain.model.CameraInfo
import vn.npstudio.deviceinfo.domain.model.LensFacing
import vn.npstudio.deviceinfo.testing.sampleCameraInfo

class CameraRepositoryImplTest {

    @Test
    fun getCameras_putsBackFirstAndKeepsSystemOrderForTies() = runTest {
        val front = sampleCameraInfo.copy(id = "1", facing = LensFacing.FRONT)
        val unknown = sampleCameraInfo.copy(id = "5", facing = null)
        val back = sampleCameraInfo.copy(id = "0")
        val wide = sampleCameraInfo.copy(id = "2")
        val external = sampleCameraInfo.copy(id = "9", facing = LensFacing.EXTERNAL)
        val dataSource = object : CameraDataSource {
            override fun getCameras(): List<CameraInfo> = listOf(front, unknown, back, external, wide)
        }

        val cameras = CameraRepositoryImpl(dataSource, StandardTestDispatcher(testScheduler)).getCameras()

        assertEquals(listOf("0", "2", "1", "9", "5"), cameras.map { it.id })
    }
}
