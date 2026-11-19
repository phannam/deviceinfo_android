package vn.npstudio.deviceinfo.domain.repository

import kotlinx.coroutines.flow.StateFlow
import vn.npstudio.deviceinfo.domain.model.ApkDetails
import vn.npstudio.deviceinfo.domain.model.DeleteResult
import vn.npstudio.deviceinfo.domain.model.DeleteTarget
import vn.npstudio.deviceinfo.domain.model.DuplicateGroup
import vn.npstudio.deviceinfo.domain.model.MediaAccess
import vn.npstudio.deviceinfo.domain.model.StorageScan

/** Shared by the Analyze and Clean screens; the last scan is kept for the app's lifetime. */
interface StorageScanRepository {
    val lastScan: StateFlow<StorageScan?>

    /** True when scanning the whole storage with all-files access; then there are no SAF folders. */
    val usesAllFilesAccess: Boolean get() = false

    fun mediaAccess(): MediaAccess

    fun grantedTrees(): List<String>

    /** Scans MediaStore and every granted folder, then updates [lastScan]. */
    suspend fun scan(): StorageScan

    suspend fun addTree(treeUri: String)

    suspend fun removeTree(treeUri: String)

    /** Duplicate groups of [lastScan]; null until [findDuplicates] finishes. */
    val duplicates: StateFlow<List<DuplicateGroup>?>

    /** Hashes same-size files of [lastScan] once; later calls return the cached groups. */
    suspend fun findDuplicates(): List<DuplicateGroup>

    /**
     * Deletes what the app may delete directly. MediaStore files on Android 11+ need the user's consent:
     * they come back in [DeleteResult.consentUris] with [DeleteResult.consent] to launch.
     */
    suspend fun delete(targets: List<DeleteTarget>): DeleteResult

    suspend fun readApks(scan: StorageScan): List<ApkDetails>

    /** Drops deleted items from [lastScan] and [duplicates] without a rescan. */
    fun forget(uris: Set<String>)
}
