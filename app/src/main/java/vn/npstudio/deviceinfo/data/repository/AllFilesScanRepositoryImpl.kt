package vn.npstudio.deviceinfo.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import vn.npstudio.deviceinfo.data.source.AllFilesDataSource
import vn.npstudio.deviceinfo.data.source.DuplicateFinder
import vn.npstudio.deviceinfo.data.source.FileContentDataSource
import vn.npstudio.deviceinfo.domain.model.ApkDetails
import vn.npstudio.deviceinfo.domain.model.DeleteResult
import vn.npstudio.deviceinfo.domain.model.DeleteTarget
import vn.npstudio.deviceinfo.domain.model.DuplicateGroup
import vn.npstudio.deviceinfo.domain.model.FileCategory
import vn.npstudio.deviceinfo.domain.model.MediaAccess
import vn.npstudio.deviceinfo.domain.model.StorageScan
import vn.npstudio.deviceinfo.domain.repository.StorageScanRepository
import javax.inject.Inject
import javax.inject.Singleton

/** [StorageScanRepository] over the whole shared storage with all-files access; see `BuildConfig.ALL_FILES_ACCESS`. */
@Singleton
class AllFilesScanRepositoryImpl @Inject constructor(
    private val files: AllFilesDataSource,
    private val content: FileContentDataSource,
    private val ioDispatcher: CoroutineDispatcher,
) : StorageScanRepository {

    private val _lastScan = MutableStateFlow<StorageScan?>(null)
    override val lastScan: StateFlow<StorageScan?> = _lastScan.asStateFlow()
    private val _duplicates = MutableStateFlow<List<DuplicateGroup>?>(null)
    override val duplicates: StateFlow<List<DuplicateGroup>?> = _duplicates.asStateFlow()
    private val scanMutex = Mutex()

    override val usesAllFilesAccess: Boolean get() = true

    override fun mediaAccess(): MediaAccess = if (files.hasAccess()) MediaAccess.FULL else MediaAccess.NONE

    override fun grantedTrees(): List<String> = emptyList()

    override suspend fun scan(): StorageScan = scanMutex.withLock {
        withContext(ioDispatcher) {
            val access = mediaAccess()
            val walk = if (access == MediaAccess.FULL) files.walk() else null
            StorageScan(
                files = walk?.files.orEmpty(),
                emptyDirectories = walk?.emptyDirectories.orEmpty(),
                treeUris = emptyList(),
                mediaAccess = access,
                scannedAtMillis = System.currentTimeMillis(),
            ).also {
                _duplicates.value = null
                _lastScan.value = it
            }
        }
    }

    override suspend fun addTree(treeUri: String) = Unit

    override suspend fun removeTree(treeUri: String) = Unit

    override suspend fun findDuplicates(): List<DuplicateGroup> {
        _duplicates.value?.let { return it }
        val scan = _lastScan.value ?: return emptyList()
        val groups = withContext(ioDispatcher) { DuplicateFinder.find(scan.files, content::hash) }
        if (_lastScan.value?.scannedAtMillis == scan.scannedAtMillis) _duplicates.value = groups
        return groups
    }

    override suspend fun delete(targets: List<DeleteTarget>): DeleteResult {
        val result = withContext(ioDispatcher) { files.delete(targets) }
        forget(result.deleted)
        return result
    }

    override suspend fun readApks(scan: StorageScan): List<ApkDetails> = withContext(ioDispatcher) {
        scan.files.filter { it.category == FileCategory.APK }.map(content::readApk)
    }

    override fun forget(uris: Set<String>) {
        if (uris.isEmpty()) return
        _duplicates.update { groups ->
            groups?.mapNotNull { group ->
                group.files.filterNot { it.uri in uris }.takeIf { it.size > 1 }?.let { group.copy(files = it) }
            }
        }
        _lastScan.update { scan ->
            scan?.copy(
                files = scan.files.filterNot { it.uri in uris },
                emptyDirectories = scan.emptyDirectories.filterNot { it.uri in uris },
            )
        }
    }
}
