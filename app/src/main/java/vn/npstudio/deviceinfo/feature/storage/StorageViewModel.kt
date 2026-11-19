package vn.npstudio.deviceinfo.feature.storage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import vn.npstudio.deviceinfo.domain.repository.MemoryRepository
import vn.npstudio.deviceinfo.domain.repository.StorageRepository
import javax.inject.Inject

@HiltViewModel
class StorageViewModel @Inject constructor(
    repository: StorageRepository,
    memoryRepository: MemoryRepository,
) : ViewModel() {

    // Volumes re-read on every resume so space freed elsewhere shows up; RAM polls while subscribed.
    private val resumes = MutableSharedFlow<Unit>(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val uiState: StateFlow<StorageUiState> = combine(
        memoryRepository.observeRam(),
        resumes.map { StorageMapper.volumes(repository.getVolumes()) },
    ) { ram, volumes -> StorageUiState(loading = false, ram = StorageMapper.ram(ram), volumes = volumes) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StorageUiState())

    fun onResumed() {
        resumes.tryEmit(Unit)
    }
}
