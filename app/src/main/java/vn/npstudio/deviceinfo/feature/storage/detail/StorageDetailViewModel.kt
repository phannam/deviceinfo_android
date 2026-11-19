package vn.npstudio.deviceinfo.feature.storage.detail

import android.content.IntentSender
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.domain.model.DeleteTarget
import vn.npstudio.deviceinfo.domain.model.DuplicateGroup
import vn.npstudio.deviceinfo.domain.model.ScannedFile
import vn.npstudio.deviceinfo.domain.model.StorageScan
import vn.npstudio.deviceinfo.domain.repository.StorageScanRepository
import vn.npstudio.deviceinfo.feature.storage.RedundantFiles
import vn.npstudio.deviceinfo.feature.storage.StorageAnalyzer
import vn.npstudio.deviceinfo.feature.storage.target
import javax.inject.Inject

enum class StorageDetailKind(@param:StringRes val titleRes: Int) {
    REDUNDANT(R.string.storage_redundant_title),
    LARGE(R.string.storage_large_title),
    RECENT(R.string.storage_recent_title),
    DUPLICATE(R.string.storage_duplicate_title),
}

enum class DuplicateSort { SIZE, COUNT }

sealed interface StorageDetailItem {
    val key: String

    data class File(val file: ScannedFile, val checked: Boolean, val nested: Boolean = false) : StorageDetailItem {
        override val key get() = file.uri
    }

    /** [checked] is null when only some extra copies are selected. */
    data class Group(val id: String, val group: DuplicateGroup, val checked: Boolean?, val expanded: Boolean) : StorageDetailItem {
        override val key get() = "group:$id"
    }
}

data class RedundantCounts(val emptyFiles: Int, val emptyDirectories: Int, val logs: Int, val temps: Int)

data class StorageDetailUiState(
    val kind: StorageDetailKind,
    val loading: Boolean = true,
    val totalBytes: Long = 0,
    val count: Int = 0,
    val redundant: RedundantCounts? = null,
    val items: List<StorageDetailItem> = emptyList(),
    val selectedBytes: Long = 0,
    val selectedCount: Int = 0,
    val sort: DuplicateSort = DuplicateSort.SIZE,
    val deleting: Boolean = false,
)

sealed interface StorageDetailEffect {
    data class RequestConsent(val sender: IntentSender, val uris: Set<String>) : StorageDetailEffect
    data class Deleted(val count: Int, val failed: Int) : StorageDetailEffect
}

@HiltViewModel
class StorageDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: StorageScanRepository,
) : ViewModel() {

    val kind: StorageDetailKind = StorageDetailKind.valueOf(checkNotNull(savedStateHandle[EXTRA_KIND]))

    private data class Selection(
        val selected: Set<String> = emptySet(),
        val expanded: Set<String> = emptySet(),
        val sort: DuplicateSort = DuplicateSort.SIZE,
        val deleting: Boolean = false,
        /** Defaults are applied once, the first time a list arrives. */
        val initialized: Boolean = false,
    )

    private val selection = MutableStateFlow(Selection())
    private val effects = Channel<StorageDetailEffect>(Channel.BUFFERED)
    val effect: Flow<StorageDetailEffect> = effects.receiveAsFlow()

    val uiState: StateFlow<StorageDetailUiState> =
        combine(repository.lastScan, repository.duplicates, selection) { scan, duplicates, selection ->
            state(scan, duplicates, selection)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StorageDetailUiState(kind))

    init {
        if (kind == StorageDetailKind.DUPLICATE) viewModelScope.launch { repository.findDuplicates() }
    }

    fun onFileToggled(uri: String) = selection.update { s ->
        s.copy(selected = if (uri in s.selected) s.selected - uri else s.selected + uri)
    }

    fun onGroupToggled(group: DuplicateGroup) = selection.update { s ->
        val extras = StorageAnalyzer.extraCopies(group).map { it.uri }.toSet()
        s.copy(selected = if (s.selected.containsAll(extras)) s.selected - extras else s.selected + extras)
    }

    fun onGroupExpanded(id: String) = selection.update { s ->
        s.copy(expanded = if (id in s.expanded) s.expanded - id else s.expanded + id)
    }

    fun onSortChanged(sort: DuplicateSort) = selection.update { it.copy(sort = sort) }

    fun onCleanClicked() {
        val state = uiState.value
        if (state.deleting) return
        val targets = when (kind) {
            StorageDetailKind.REDUNDANT -> repository.lastScan.value?.let { StorageAnalyzer.redundant(it).targets }.orEmpty()
            else -> candidates().filter { it.uri in selection.value.selected }.map { it.target() }
        }.distinctBy(DeleteTarget::uri)
        if (targets.isEmpty()) return
        selection.update { it.copy(deleting = true) }
        viewModelScope.launch {
            val result = try {
                repository.delete(targets)
            } finally {
                selection.update { it.copy(deleting = false) }
            }
            selection.update { it.copy(selected = it.selected - result.deleted) }
            val consent = result.consent
            if (consent != null) {
                effects.send(StorageDetailEffect.RequestConsent(consent, result.consentUris).also {
                    priorDeleted = result.deleted.size
                    priorFailed = result.failed.size
                })
            } else {
                effects.send(StorageDetailEffect.Deleted(result.deleted.size, result.failed.size))
            }
        }
    }

    /** The system dialog deleted [uris] (Android 11+). */
    // Results of files deleted directly while the consent dialog handles the media ones.
    private var priorDeleted = 0
    private var priorFailed = 0

    fun onConsentResult(uris: Set<String>, granted: Boolean) {
        if (!granted) return
        repository.forget(uris)
        selection.update { it.copy(selected = it.selected - uris) }
        viewModelScope.launch { effects.send(StorageDetailEffect.Deleted(priorDeleted + uris.size, priorFailed)) }
    }

    private fun candidates(): List<ScannedFile> {
        val scan = repository.lastScan.value ?: return emptyList()
        return when (kind) {
            StorageDetailKind.REDUNDANT -> emptyList()
            StorageDetailKind.LARGE -> StorageAnalyzer.large(scan)
            StorageDetailKind.RECENT -> StorageAnalyzer.recent(scan, scan.scannedAtMillis)
            StorageDetailKind.DUPLICATE -> repository.duplicates.value.orEmpty().flatMap { it.files }
        }
    }

    private fun state(scan: StorageScan?, duplicates: List<DuplicateGroup>?, selection: Selection): StorageDetailUiState {
        val base = StorageDetailUiState(kind, sort = selection.sort, deleting = selection.deleting)
        scan ?: return base
        return when (kind) {
            StorageDetailKind.REDUNDANT -> redundantState(base, StorageAnalyzer.redundant(scan))
            StorageDetailKind.LARGE -> fileState(base, StorageAnalyzer.large(scan), selection)
            StorageDetailKind.RECENT -> fileState(base, StorageAnalyzer.recent(scan, scan.scannedAtMillis), selection)
            StorageDetailKind.DUPLICATE -> duplicates?.let { duplicateState(base, it, selection) } ?: base
        }
    }

    private fun redundantState(base: StorageDetailUiState, files: RedundantFiles) = base.copy(
        loading = false,
        totalBytes = files.totalBytes,
        count = files.count,
        redundant = RedundantCounts(files.emptyFiles.size, files.emptyDirectories.size, files.logs.size, files.temps.size),
        selectedBytes = files.totalBytes,
        selectedCount = files.count,
    )

    private fun fileState(base: StorageDetailUiState, files: List<ScannedFile>, selection: Selection): StorageDetailUiState {
        val selected = files.filter { it.uri in selection.selected }
        return base.copy(
            loading = false,
            totalBytes = files.sumOf { it.sizeBytes },
            count = files.size,
            items = files.map { StorageDetailItem.File(it, it.uri in selection.selected) },
            selectedBytes = selected.sumOf { it.sizeBytes },
            selectedCount = selected.size,
        )
    }

    private fun duplicateState(base: StorageDetailUiState, groups: List<DuplicateGroup>, selection: Selection): StorageDetailUiState {
        if (!selection.initialized) {
            // Pre-select every extra copy, like the Clean screen does.
            val defaults = groups.flatMap(StorageAnalyzer::extraCopies).map { it.uri }.toSet()
            this.selection.update { it.copy(selected = it.selected + defaults, initialized = true) }
        }
        val sorted = when (selection.sort) {
            DuplicateSort.SIZE -> groups.sortedByDescending { it.reclaimableBytes }
            DuplicateSort.COUNT -> groups.sortedWith(compareByDescending<DuplicateGroup> { it.files.size }.thenByDescending { it.sizeBytes })
        }
        val items = sorted.flatMap { group ->
            val id = group.files.first().uri
            val extras = StorageAnalyzer.extraCopies(group).map { it.uri }
            val chosen = group.files.count { it.uri in selection.selected }
            val checked = when {
                chosen == 0 -> false
                selection.selected.containsAll(extras) -> true
                else -> null
            }
            val expanded = id in selection.expanded
            listOf(StorageDetailItem.Group(id, group, checked, expanded)) +
                if (expanded) group.files.map { StorageDetailItem.File(it, it.uri in selection.selected, nested = true) } else emptyList()
        }
        val selected = groups.flatMap { it.files }.filter { it.uri in selection.selected }
        return base.copy(
            loading = false,
            totalBytes = groups.sumOf { it.reclaimableBytes },
            count = groups.size,
            items = items,
            selectedBytes = selected.sumOf { it.sizeBytes },
            selectedCount = selected.size,
        )
    }

    companion object {
        const val EXTRA_KIND = "kind"
    }
}
