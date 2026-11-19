package vn.npstudio.deviceinfo.feature.camera

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import vn.npstudio.deviceinfo.common.stateflow.LoadingMode
import vn.npstudio.deviceinfo.testing.FakeCameraRepository
import vn.npstudio.deviceinfo.testing.MainDispatcherRule
import vn.npstudio.deviceinfo.testing.sampleCameraInfo
import vn.npstudio.deviceinfo.testing.sampleCameras
import vn.npstudio.deviceinfo.testing.sampleFrontCameraInfo

class CameraViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun uiState_showsFirstCameraThenFollowsSelection() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeCameraRepository()
        val viewModel = CameraViewModel(repository, SavedStateHandle())

        viewModel.uiState.test {
            assertEquals(LoadingMode.INITIAL, awaitItem().loadingMode)

            val loaded = awaitItem()
            assertEquals(LoadingMode.IDLE, loaded.loadingMode)
            assertEquals(CameraRowMapper.sections(sampleCameraInfo, sampleCameras), loaded.sections)
            assertEquals(CameraRowMapper.selector(sampleCameras, 0), loaded.selector)

            viewModel.selectCamera(1)
            val front = awaitItem()
            assertEquals(CameraRowMapper.sections(sampleFrontCameraInfo, sampleCameras), front.sections)
            assertEquals(1, front.selector?.selected)
            assertEquals(1, repository.loadCount)
        }
    }

    @Test
    fun uiState_clampsRestoredSelectionToAvailableCameras() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = CameraViewModel(
            FakeCameraRepository(listOf(sampleCameraInfo)),
            SavedStateHandle(mapOf("selected_camera" to 3)),
        )

        viewModel.uiState.test {
            awaitItem()
            assertEquals(0, awaitItem().selector?.selected)
        }
    }
}
