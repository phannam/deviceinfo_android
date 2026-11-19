package vn.npstudio.deviceinfo.data.repository

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import vn.npstudio.deviceinfo.data.source.TreeWalk
import vn.npstudio.deviceinfo.domain.model.DeleteTarget
import vn.npstudio.deviceinfo.domain.model.EmptyDirectory
import vn.npstudio.deviceinfo.domain.model.FileSource
import vn.npstudio.deviceinfo.domain.model.MediaAccess
import vn.npstudio.deviceinfo.testing.FakeDocumentTreeDataSource
import vn.npstudio.deviceinfo.testing.FakeFileContentDataSource
import vn.npstudio.deviceinfo.testing.FakeFileDeleteDataSource
import vn.npstudio.deviceinfo.testing.FakeMediaStoreFileDataSource
import vn.npstudio.deviceinfo.testing.scannedFile

class StorageScanRepositoryImplTest {

    private val mediaFile = scannedFile("content://media/1", path = "/storage/emulated/0/Download/a.png")
    private val sameInTree = scannedFile("content://tree/a", path = "/storage/emulated/0/Download/a.png", source = FileSource.DOCUMENT_TREE)
    private val onlyInTree = scannedFile("content://tree/b", path = "/storage/emulated/0/Download/b.log", source = FileSource.DOCUMENT_TREE)
    private val emptyDir = EmptyDirectory("content://tree/dir", "dir", "/storage/emulated/0/Download/dir")

    @Test
    fun scan_mergesTreesAndKeepsMediaStoreEntry() = runTest {
        val trees = FakeDocumentTreeDataSource(mapOf("tree" to TreeWalk(listOf(sameInTree, onlyInTree), listOf(emptyDir))))
        val repository = repository(FakeMediaStoreFileDataSource(MediaAccess.FULL, listOf(mediaFile)), trees)

        val scan = repository.scan()

        assertEquals(listOf(mediaFile, onlyInTree), scan.files)
        assertEquals(listOf(emptyDir), scan.emptyDirectories)
        assertEquals(scan, repository.lastScan.value)
    }

    @Test
    fun scan_withoutMediaAccess_skipsMediaStore() = runTest {
        val media = FakeMediaStoreFileDataSource(MediaAccess.NONE, listOf(mediaFile))
        val scan = repository(media, FakeDocumentTreeDataSource(emptyMap())).scan()

        assertEquals(emptyList<Any>(), scan.files)
        assertEquals(0, media.queries)
    }

    @Test
    fun forget_removesDeletedItems() = runTest {
        val trees = FakeDocumentTreeDataSource(mapOf("tree" to TreeWalk(listOf(onlyInTree), listOf(emptyDir))))
        val repository = repository(FakeMediaStoreFileDataSource(MediaAccess.FULL, listOf(mediaFile)), trees)
        repository.scan()

        repository.forget(setOf(onlyInTree.uri, emptyDir.uri))

        assertEquals(listOf(mediaFile), repository.lastScan.value?.files)
        assertEquals(emptyList<Any>(), repository.lastScan.value?.emptyDirectories)
    }

    @Test
    fun duplicates_areCachedAndShrinkOnDelete() = runTest {
        val a = scannedFile("content://tree/x1", path = "/x1", size = 50, source = FileSource.DOCUMENT_TREE)
        val b = scannedFile("content://tree/x2", path = "/x2", size = 50, source = FileSource.DOCUMENT_TREE)
        val trees = FakeDocumentTreeDataSource(mapOf("tree" to TreeWalk(listOf(a, b), emptyList())))
        val content = FakeFileContentDataSource(mapOf(a.uri to "h", b.uri to "h"))
        val repository = repository(FakeMediaStoreFileDataSource(MediaAccess.NONE, emptyList()), trees, content)
        repository.scan()

        assertEquals(1, repository.findDuplicates().size)
        content.hashes = emptyMap()
        assertEquals(1, repository.findDuplicates().size)

        val result = repository.delete(listOf(DeleteTarget(b.uri, FileSource.DOCUMENT_TREE)))

        assertEquals(setOf(b.uri), result.deleted)
        assertEquals(emptyList<Any>(), repository.duplicates.value)
        assertEquals(listOf(a), repository.lastScan.value?.files)
    }

    private fun kotlinx.coroutines.test.TestScope.repository(
        media: FakeMediaStoreFileDataSource,
        trees: FakeDocumentTreeDataSource,
        content: FakeFileContentDataSource = FakeFileContentDataSource(),
        deleter: FakeFileDeleteDataSource = FakeFileDeleteDataSource(),
    ) = StorageScanRepositoryImpl(media, trees, content, deleter, StandardTestDispatcher(testScheduler))
}
