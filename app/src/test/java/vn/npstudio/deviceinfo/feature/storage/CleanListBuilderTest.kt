package vn.npstudio.deviceinfo.feature.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import vn.npstudio.deviceinfo.domain.model.ApkDetails
import vn.npstudio.deviceinfo.domain.model.ApkStatus
import vn.npstudio.deviceinfo.domain.model.AppCache
import vn.npstudio.deviceinfo.domain.model.EmptyDirectory
import vn.npstudio.deviceinfo.domain.model.FileCategory
import vn.npstudio.deviceinfo.domain.model.MediaAccess
import vn.npstudio.deviceinfo.domain.model.StorageScan
import vn.npstudio.deviceinfo.feature.storage.clean.CleanGroup
import vn.npstudio.deviceinfo.feature.storage.clean.CleanItem
import vn.npstudio.deviceinfo.feature.storage.clean.CleanListBuilder
import vn.npstudio.deviceinfo.testing.scannedFile

class CleanListBuilderTest {

    private val emptyFile = scannedFile("e", size = 0, path = "/e.txt")
    private val oldApk = scannedFile("old", size = 100, path = "/old.apk", category = FileCategory.APK)
    private val newApk = scannedFile("new", size = 300, path = "/new.apk", category = FileCategory.APK)
    private val scan = StorageScan(
        listOf(emptyFile, oldApk, newApk),
        listOf(EmptyDirectory("dir", "dir", null)),
        emptyList(),
        MediaAccess.FULL,
        0,
    )
    private val apks = listOf(
        ApkDetails(oldApk, "Old", "a.old", "1", 1, ApkStatus.OLD_VERSION),
        ApkDetails(newApk, "New", "a.new", "2", 2, ApkStatus.NOT_INSTALLED),
    )
    private val caches = listOf(AppCache("a.app", "App", 50))

    @Test
    fun defaultSelection_picksEmptyItemsAndOutdatedApks() {
        assertEquals(setOf("e", "dir", "old"), CleanListBuilder.defaultSelection(scan, apks))
    }

    @Test
    fun build_groupsWithPartialCheckAndTotals() {
        val list = CleanListBuilder.build(scan, apks, caches, true, setOf("e", "dir", "old"), CleanGroup.entries.toSet())
        val headers = list.items.filterIsInstance<CleanItem.Header>().associateBy { it.group }

        assertEquals(true, headers.getValue(CleanGroup.EMPTY).checked)
        assertNull(headers.getValue(CleanGroup.APK).checked)
        assertEquals(400L, headers.getValue(CleanGroup.APK).bytes)
        assertEquals(450L, list.totalBytes)
        assertEquals(100L, list.selectedBytes)
        assertEquals(listOf("new", "old"), list.items.filterIsInstance<CleanItem.Entry>().filter { it.apk != null }.map { it.key })
    }

    @Test
    fun build_withoutUsageAccess_showsPromptAndSkipsCollapsed() {
        val list = CleanListBuilder.build(scan, apks, emptyList(), false, emptySet(), setOf(CleanGroup.CACHE))

        assertEquals(CleanItem.UsageAccess, list.items[1])
        assertEquals(0, list.items.count { it is CleanItem.Entry })
    }
}
