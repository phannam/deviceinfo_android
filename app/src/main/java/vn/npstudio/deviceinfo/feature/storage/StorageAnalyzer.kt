package vn.npstudio.deviceinfo.feature.storage

import vn.npstudio.deviceinfo.data.source.FileClassifier
import vn.npstudio.deviceinfo.domain.model.DeleteTarget
import vn.npstudio.deviceinfo.domain.model.DuplicateGroup
import vn.npstudio.deviceinfo.domain.model.EmptyDirectory
import vn.npstudio.deviceinfo.domain.model.FileCategory
import vn.npstudio.deviceinfo.domain.model.FileSource
import vn.npstudio.deviceinfo.domain.model.ScannedFile
import vn.npstudio.deviceinfo.domain.model.StorageScan

/** Files nobody needs: empty files, empty folders, logs, and temporary files. Each file is in one bucket. */
data class RedundantFiles(
    val emptyFiles: List<ScannedFile>,
    val emptyDirectories: List<EmptyDirectory>,
    val logs: List<ScannedFile>,
    val temps: List<ScannedFile>,
) {
    val files: List<ScannedFile> get() = emptyFiles + logs + temps
    val count: Int get() = files.size + emptyDirectories.size
    val totalBytes: Long get() = files.sumOf { it.sizeBytes }
    val targets: List<DeleteTarget>
        get() = files.map { it.target() } + emptyDirectories.map { DeleteTarget(it.uri, FileSource.DOCUMENT_TREE, it.path) }
}

object StorageAnalyzer {

    const val LARGE_FILE_BYTES = 10_000_000L
    const val RECENT_WINDOW_MILLIS = 7L * 24 * 60 * 60 * 1000

    fun redundant(scan: StorageScan): RedundantFiles {
        val (empty, rest) = scan.files.partition { it.sizeBytes == 0L }
        val logs = rest.filter { FileClassifier.isLog(it.name) }
        val temps = rest.filter { !FileClassifier.isLog(it.name) && FileClassifier.isTemp(it.name) }
        return RedundantFiles(empty, scan.emptyDirectories, logs, temps)
    }

    fun large(scan: StorageScan, minBytes: Long = LARGE_FILE_BYTES): List<ScannedFile> =
        scan.files.filter { it.sizeBytes > minBytes }.sortedByDescending { it.sizeBytes }

    fun recent(scan: StorageScan, nowMillis: Long, windowMillis: Long = RECENT_WINDOW_MILLIS): List<ScannedFile> =
        scan.files.filter { it.modifiedMillis >= nowMillis - windowMillis }
            .sortedByDescending { it.modifiedMillis }

    /** Bytes per category, in [FileCategory] order. */
    fun categories(scan: StorageScan): Map<FileCategory, Long> = FileCategory.entries.associateWith(scan::bytesBy)

    /** Every copy except the oldest one, so one copy always survives. */
    fun extraCopies(group: DuplicateGroup): List<ScannedFile> =
        group.files.sortedBy { it.modifiedMillis }.drop(1)
}

fun ScannedFile.target() = DeleteTarget(uri, source, path)
