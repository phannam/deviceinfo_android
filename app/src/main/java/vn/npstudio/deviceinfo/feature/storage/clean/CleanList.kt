package vn.npstudio.deviceinfo.feature.storage.clean

import vn.npstudio.deviceinfo.domain.model.ApkDetails
import vn.npstudio.deviceinfo.domain.model.ApkStatus
import vn.npstudio.deviceinfo.domain.model.AppCache
import vn.npstudio.deviceinfo.domain.model.DeleteTarget
import vn.npstudio.deviceinfo.domain.model.FileSource
import vn.npstudio.deviceinfo.domain.model.StorageScan
import vn.npstudio.deviceinfo.feature.storage.StorageAnalyzer
import vn.npstudio.deviceinfo.feature.storage.target

enum class CleanGroup { CACHE, EMPTY, APK }

sealed interface CleanItem {
    val key: String

    /** [checked] is null when only some entries are selected; [checkable] is false for app cache. */
    data class Header(
        val group: CleanGroup,
        val bytes: Long,
        val count: Int,
        val checked: Boolean?,
        val expanded: Boolean,
        val checkable: Boolean,
    ) : CleanItem {
        override val key get() = "header:$group"
    }

    data class App(val cache: AppCache) : CleanItem {
        override val key get() = "app:${cache.packageName}"
    }

    data object UsageAccess : CleanItem {
        override val key get() = "usage-access"
    }

    data class Entry(
        val target: DeleteTarget,
        val name: String,
        val path: String?,
        val bytes: Long,
        val checked: Boolean,
        val directory: Boolean = false,
        val apk: ApkDetails? = null,
    ) : CleanItem {
        override val key get() = target.uri
    }
}

data class CleanList(val items: List<CleanItem>, val totalBytes: Long, val selected: List<CleanItem.Entry>) {
    val selectedBytes: Long get() = selected.sumOf { it.bytes }
}

/** Pure: turns scan results into the Clean screen's expandable groups. */
object CleanListBuilder {

    /** Empty items always; APKs that duplicate or predate an installed app. */
    fun defaultSelection(scan: StorageScan, apks: List<ApkDetails>): Set<String> =
        entries(scan, apks, emptySet()).flatMap { it.value }
            .filter { it.apk == null || it.apk.status == ApkStatus.OLD_VERSION || it.apk.status == ApkStatus.INSTALLED }
            .mapTo(HashSet()) { it.target.uri }

    fun build(
        scan: StorageScan,
        apks: List<ApkDetails>,
        caches: List<AppCache>,
        usageAccess: Boolean,
        selected: Set<String>,
        expanded: Set<CleanGroup>,
    ): CleanList {
        val entries = entries(scan, apks, selected)
        val items = mutableListOf<CleanItem>()
        val cacheBytes = caches.sumOf { it.cacheBytes }
        items += CleanItem.Header(CleanGroup.CACHE, cacheBytes, caches.size, false, CleanGroup.CACHE in expanded, checkable = false)
        if (CleanGroup.CACHE in expanded) {
            items += if (usageAccess) caches.map(CleanItem::App) else listOf(CleanItem.UsageAccess)
        }
        listOf(CleanGroup.EMPTY, CleanGroup.APK).forEach { group ->
            val list = entries.getValue(group)
            val chosen = list.count { it.checked }
            val checked = when (chosen) {
                0 -> false
                list.size -> true
                else -> null
            }
            items += CleanItem.Header(group, list.sumOf { it.bytes }, list.size, checked, group in expanded, checkable = list.isNotEmpty())
            if (group in expanded) items += list
        }
        val all = entries.values.flatten()
        return CleanList(items, cacheBytes + all.sumOf { it.bytes }, all.filter { it.checked })
    }

    /** URIs a header checkbox toggles. */
    fun groupUris(scan: StorageScan, apks: List<ApkDetails>, group: CleanGroup): Set<String> =
        entries(scan, apks, emptySet())[group].orEmpty().mapTo(HashSet()) { it.target.uri }

    private fun entries(scan: StorageScan, apks: List<ApkDetails>, selected: Set<String>): Map<CleanGroup, List<CleanItem.Entry>> {
        val redundant = StorageAnalyzer.redundant(scan)
        val present = scan.files.mapTo(HashSet()) { it.uri }
        val empty = redundant.emptyFiles.map {
            CleanItem.Entry(it.target(), it.name, it.path, 0, it.uri in selected)
        } + redundant.emptyDirectories.map {
            CleanItem.Entry(DeleteTarget(it.uri, FileSource.DOCUMENT_TREE, it.path), it.name, it.path, 0, it.uri in selected, directory = true)
        }
        val apk = apks.filter { it.file.uri in present }.sortedByDescending { it.file.sizeBytes }.map {
            CleanItem.Entry(it.file.target(), it.label ?: it.file.name, it.file.path, it.file.sizeBytes, it.file.uri in selected, apk = it)
        }
        return mapOf(CleanGroup.EMPTY to empty, CleanGroup.APK to apk)
    }
}
