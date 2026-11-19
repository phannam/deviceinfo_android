package vn.npstudio.deviceinfo.feature.storage.clean

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.npstudio.deviceinfo.domain.model.ApkDetails
import vn.npstudio.deviceinfo.domain.model.AppCache
import vn.npstudio.deviceinfo.domain.repository.AppCacheRepository
import vn.npstudio.deviceinfo.domain.repository.StorageScanRepository
import vn.npstudio.deviceinfo.feature.storage.detail.StorageDetailEffect
import javax.inject.Inject

data class StorageCleanUiState(
    val loading: Boolean = true,
    val items: List<CleanItem> = emptyList(),
    val totalBytes: Long = 0,
    val selectedBytes: Long = 0,
    val selectedCount: Int = 0,
    val deleting: Boolean = false,
)

@HiltViewModel
class StorageCleanViewModel @Inject constructor(
    private val repository: StorageScanRepository,
    private val appCaches: AppCacheRepository,
) : ViewModel() {

    private data class Local(
        val apks: List<ApkDetails>? = null,
        val caches: List<AppCache> = emptyList(),
        val usageAccess: Boolean = false,
        val selected: Set<String> = emptySet(),
        val expanded: Set<CleanGroup> = setOf(CleanGroup.EMPTY, CleanGroup.APK),
        val scanning: Boolean = false,
        val deleting: Boolean = false,
    )

    private val local = MutableStateFlow(Local())
    private val effects = Channel<StorageDetailEffect>(Channel.BUFFERED)
    val effect: Flow<StorageDetailEffect> = effects.receiveAsFlow()

    val uiState: StateFlow<StorageCleanUiState> = combine(repository.lastScan, local) { scan, local ->
        val apks = local.apks
        if (scan == null || apks == null || local.scanning) return@combine StorageCleanUiState(deleting = local.deleting)
        val list = CleanListBuilder.build(scan, apks, local.caches, local.usageAccess, local.selected, local.expanded)
        StorageCleanUiState(false, list.items, list.totalBytes, list.selectedBytes, list.selected.size, local.deleting)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StorageCleanUiState())

    init {
        if (repository.lastScan.value == null) {
            local.update { it.copy(scanning = true) }
            viewModelScope.launch {
                try {
                    repository.scan()
                } finally {
                    local.update { it.copy(scanning = false) }
                }
            }
        }
        // Each new scan re-reads APKs and resets the default selection.
        viewModelScope.launch {
            repository.lastScan.filterNotNull().distinctUntilChangedBy { it.scannedAtMillis }.collect { scan ->
                val apks = repository.readApks(scan)
                local.update { it.copy(apks = apks, selected = CleanListBuilder.defaultSelection(scan, apks)) }
            }
        }
    }

    /** Usage access may change in system settings, so caches reload on every resume. */
    fun onResumed() {
        viewModelScope.launch {
            val access = appCaches.hasUsageAccess()
            val caches = if (access) appCaches.caches() else emptyList()
            local.update { it.copy(usageAccess = access, caches = caches) }
        }
    }

    fun onHeaderClicked(group: CleanGroup) = local.update {
        it.copy(expanded = if (group in it.expanded) it.expanded - group else it.expanded + group)
    }

    fun onHeaderChecked(group: CleanGroup) {
        val scan = repository.lastScan.value ?: return
        val uris = CleanListBuilder.groupUris(scan, local.value.apks.orEmpty(), group)
        local.update { it.copy(selected = if (it.selected.containsAll(uris)) it.selected - uris else it.selected + uris) }
    }

    fun onEntryToggled(uri: String) = local.update {
        it.copy(selected = if (uri in it.selected) it.selected - uri else it.selected + uri)
    }

    fun onCleanClicked() {
        if (local.value.deleting) return
        val targets = selectedTargets()
        if (targets.isEmpty()) return
        local.update { it.copy(deleting = true) }
        viewModelScope.launch {
            val result = try {
                repository.delete(targets)
            } finally {
                local.update { it.copy(deleting = false) }
            }
            local.update { it.copy(selected = it.selected - result.deleted) }
            val consent = result.consent
            effects.send(
                if (consent != null) {
                    StorageDetailEffect.RequestConsent(consent, result.consentUris).also {
                    priorDeleted = result.deleted.size
                    priorFailed = result.failed.size
                }
                } else {
                    StorageDetailEffect.Deleted(result.deleted.size, result.failed.size)
                },
            )
        }
    }

    // Results of files deleted directly while the consent dialog handles the media ones.
    private var priorDeleted = 0
    private var priorFailed = 0

    fun onConsentResult(uris: Set<String>, granted: Boolean) {
        if (!granted) return
        repository.forget(uris)
        local.update { it.copy(selected = it.selected - uris) }
        viewModelScope.launch { effects.send(StorageDetailEffect.Deleted(priorDeleted + uris.size, priorFailed)) }
    }

    /** Selected entries, including those in collapsed groups. */
    private fun selectedTargets() = repository.lastScan.value?.let { scan ->
        val l = local.value
        CleanListBuilder.build(scan, l.apks.orEmpty(), emptyList(), false, l.selected, CleanGroup.entries.toSet())
            .selected.map { it.target }
    }.orEmpty()
}
