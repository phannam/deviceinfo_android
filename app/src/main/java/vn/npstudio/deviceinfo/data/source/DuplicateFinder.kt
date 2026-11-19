package vn.npstudio.deviceinfo.data.source

import vn.npstudio.deviceinfo.domain.model.DuplicateGroup
import vn.npstudio.deviceinfo.domain.model.ScannedFile

/**
 * Groups files by size first, then by [hash] of the content; only same-size candidates are hashed.
 * [hash] returns null when a file cannot be read, which drops it from the result.
 */
object DuplicateFinder {

    fun find(files: List<ScannedFile>, hash: (ScannedFile) -> String?): List<DuplicateGroup> = files
        .asSequence()
        .filter { it.sizeBytes > 0 }
        .distinctBy { it.uri }
        .groupBy { it.sizeBytes }
        .values
        .filter { it.size > 1 }
        .flatMap { sameSize ->
            sameSize.mapNotNull { file -> hash(file)?.let { it to file } }
                .groupBy({ it.first }, { it.second })
                .values
                .filter { it.size > 1 }
                .map { DuplicateGroup(it.first().sizeBytes, it) }
        }
        .sortedByDescending { it.reclaimableBytes }
}
