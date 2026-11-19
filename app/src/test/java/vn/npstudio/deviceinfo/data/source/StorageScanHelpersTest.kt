package vn.npstudio.deviceinfo.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.npstudio.deviceinfo.domain.model.ApkStatus
import vn.npstudio.deviceinfo.domain.model.FileCategory
import vn.npstudio.deviceinfo.testing.scannedFile

class StorageScanHelpersTest {

    @Test
    fun category_prefersApkThenMimeThenExtension() {
        assertEquals(FileCategory.APK, FileClassifier.category("a.APK", "application/octet-stream"))
        assertEquals(FileCategory.IMAGE, FileClassifier.category("a.bin", "image/png"))
        assertEquals(FileCategory.DOCUMENT, FileClassifier.category("report.pdf", null))
        assertEquals(FileCategory.OTHER, FileClassifier.category("map_cache.db", null))
    }

    @Test
    fun junkKinds() {
        assertTrue(FileClassifier.isLog("crash.LOG"))
        assertTrue(FileClassifier.isTemp("~draft.docx"))
        assertTrue(FileClassifier.isTemp("video.mp4.part"))
        assertFalse(FileClassifier.isTemp("notes.txt"))
    }

    @Test
    fun duplicates_hashOnlySameSizeAndSkipEmpty() {
        val a = scannedFile("a", size = 10)
        val b = scannedFile("b", size = 10)
        val c = scannedFile("c", size = 10)
        val single = scannedFile("d", size = 99)
        val empty1 = scannedFile("e", size = 0)
        val empty2 = scannedFile("f", size = 0)
        val hashed = mutableListOf<String>()
        val hashes = mapOf("a" to "x", "b" to "x", "c" to "y")

        val groups = DuplicateFinder.find(listOf(a, b, c, single, empty1, empty2)) { hashed += it.uri; hashes[it.uri] }

        assertEquals(listOf(listOf(a, b)), groups.map { it.files })
        assertEquals(10L, groups.single().reclaimableBytes)
        assertEquals(listOf("a", "b", "c"), hashed)
    }

    @Test
    fun apkStatus() {
        assertEquals(ApkStatus.INVALID, ApkStatusResolver.resolve(null, 1))
        assertEquals(ApkStatus.NOT_INSTALLED, ApkStatusResolver.resolve(5, null))
        assertEquals(ApkStatus.OLD_VERSION, ApkStatusResolver.resolve(4, 5))
        assertEquals(ApkStatus.INSTALLED, ApkStatusResolver.resolve(5, 5))
        assertEquals(ApkStatus.NEWER_VERSION, ApkStatusResolver.resolve(6, 5))
    }

    @Test
    fun displayPath_fromExternalStorageDocumentId() {
        assertEquals("/storage/emulated/0/Download", DocumentTreeDataSourceImpl.displayPath("primary:Download"))
        assertEquals("/storage/emulated/0", DocumentTreeDataSourceImpl.displayPath("primary:"))
        assertEquals("/storage/1A2B-3C4D/DCIM", DocumentTreeDataSourceImpl.displayPath("1A2B-3C4D:DCIM"))
        assertNull(DocumentTreeDataSourceImpl.displayPath("msf:42"))
    }
}
