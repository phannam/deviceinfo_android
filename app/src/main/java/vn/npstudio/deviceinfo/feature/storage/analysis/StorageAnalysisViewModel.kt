package vn.npstudio.deviceinfo.feature.storage.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vn.npstudio.deviceinfo.domain.model.DuplicateGroup
import vn.npstudio.deviceinfo.domain.model.FileCategory
import vn.npstudio.deviceinfo.domain.model.MediaAccess
import vn.npstudio.deviceinfo.domain.model.StorageScan
import vn.npstudio.deviceinfo.domain.repository.StorageRepository
import vn.npstudio.deviceinfo.domain.repository.StorageScanRepository
import vn.npstudio.deviceinfo.feature.storage.StorageAnalyzer
import javax.inject.Inject

data class FindingSummary(val count: Int, val bytes: Long)

data class StorageAnalysisUiState(
    val scanning: Boolean = true,
    /** All-files mode: one permission, no SAF folders. */
    val allFilesAccess: Boolean = false,
    val mediaAccess: MediaAccess = MediaAccess.NONE,
    val trees: List<String> = emptyList(),
    val volumeBytes: Long = 0,
    val categories: Map<FileCategory, Long> = emptyMap(),
    val redundant: FindingSummary? = null,
    val large: FindingSummary? = null,
    val recent: FindingSummary? = null,
    /** Null while hashing. */
    val duplicates: FindingSummary? = null,
)

@HiltViewModel
class StorageAnalysisViewModel @Inject constructor(
    private val repository: StorageScanRepository,
    private val volumes: StorageRepository,
) : ViewModel() {

    private val scanning = MutableStateFlow(false)
    private val access = MutableStateFlow(repository.mediaAccess())
    private val trees = MutableStateFlow(repository.grantedTrees())
    private val volumeBytes = MutableStateFlow(0L)

    val uiState: StateFlow<StorageAnalysisUiState> = combine(
        combine(scanning, access, trees, volumeBytes) { s, a, t, v -> Header(s, a, t, v) },
        repository.lastScan,
        repository.duplicates,
    ) { header, scan, duplicates -> state(header, scan, duplicates) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StorageAnalysisUiState())

    init {
        viewModelScope.launch { volumeBytes.value = volumes.getVolumes().firstOrNull { it.primary }?.totalBytes ?: 0L }
        // Always rescan on open: files may have been changed by other apps since the last scan.
        rescan()
    }

    /** Called on resume: rescans when the user changed media permissions in system settings. */
    fun onResumed() {
        val now = repository.mediaAccess()
        if (now != access.value) {
            access.value = now
            rescan()
        }
    }

    fun onTreeGranted(treeUri: String) = viewModelScope.launch {
        repository.addTree(treeUri)
        trees.value = repository.grantedTrees()
        rescan()
    }

    fun onTreeRemoved(treeUri: String) = viewModelScope.launch {
        repository.removeTree(treeUri)
        trees.value = repository.grantedTrees()
        rescan()
    }

    fun rescan() {
        if (scanning.value) return
        scanning.value = true
        viewModelScope.launch {
            try {
                repository.scan()
            } finally {
                scanning.value = false
            }
            findDuplicates()
        }
    }

    private fun findDuplicates() {
        viewModelScope.launch { repository.findDuplicates() }
    }

    private data class Header(val scanning: Boolean, val access: MediaAccess, val trees: List<String>, val volumeBytes: Long)

    private fun state(header: Header, scan: StorageScan?, duplicates: List<DuplicateGroup>?) = StorageAnalysisUiState(
        scanning = header.scanning || scan == null,
        allFilesAccess = repository.usesAllFilesAccess,
        mediaAccess = header.access,
        trees = header.trees,
        volumeBytes = header.volumeBytes,
        categories = scan?.let(StorageAnalyzer::categories).orEmpty(),
        redundant = scan?.let { StorageAnalyzer.redundant(it).run { FindingSummary(count, totalBytes) } },
        large = scan?.let { StorageAnalyzer.large(it).summary() },
        recent = scan?.let { StorageAnalyzer.recent(it, it.scannedAtMillis).summary() },
        duplicates = duplicates?.let { groups -> FindingSummary(groups.size, groups.sumOf { it.reclaimableBytes }) },
    )

    private fun List<vn.npstudio.deviceinfo.domain.model.ScannedFile>.summary() = FindingSummary(size, sumOf { it.sizeBytes })
}
