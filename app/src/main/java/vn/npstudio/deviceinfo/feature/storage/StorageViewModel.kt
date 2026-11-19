package vn.npstudio.deviceinfo.feature.storage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import vn.npstudio.deviceinfo.domain.repository.StorageRepository
import javax.inject.Inject

@HiltViewModel
class StorageViewModel @Inject constructor(
    repository: StorageRepository,
) : ViewModel() {

    // Re-read on every resume so space freed elsewhere shows up.
    private val resumes = MutableSharedFlow<Unit>(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val uiState: StateFlow<StorageUiState> = resumes
        .map { StorageUiState(loading = false, volumes = StorageMapper.volumes(repository.getVolumes())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StorageUiState())

    fun onResumed() {
        resumes.tryEmit(Unit)
    }
}
