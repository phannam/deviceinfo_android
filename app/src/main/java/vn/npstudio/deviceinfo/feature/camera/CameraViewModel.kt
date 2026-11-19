package vn.npstudio.deviceinfo.feature.camera

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import vn.npstudio.deviceinfo.common.stateflow.LoadingMode
import vn.npstudio.deviceinfo.domain.repository.CameraRepository
import vn.npstudio.deviceinfo.ui.list.InfoListUiState
import javax.inject.Inject

@HiltViewModel
class CameraViewModel @Inject constructor(
    repository: CameraRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val selected = savedStateHandle.getStateFlow(KEY_SELECTED, 0)

    // Characteristics are static; they reload only when the tab is subscribed again.
    val uiState: StateFlow<InfoListUiState> = combine(flow { emit(repository.getCameras()) }, selected) { cameras, index ->
        val position = index.coerceIn(0, (cameras.size - 1).coerceAtLeast(0))
        InfoListUiState(
            loadingMode = LoadingMode.IDLE,
            sections = CameraRowMapper.sections(cameras.getOrNull(position), cameras),
            selector = CameraRowMapper.selector(cameras, position),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InfoListUiState())

    fun selectCamera(index: Int) {
        savedStateHandle[KEY_SELECTED] = index.coerceAtLeast(0)
    }

    private companion object {
        const val KEY_SELECTED = "selected_camera"
    }
}
