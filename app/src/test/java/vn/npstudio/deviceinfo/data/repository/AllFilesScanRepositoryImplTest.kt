package vn.npstudio.deviceinfo.data.repository

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.npstudio.deviceinfo.data.source.TreeWalk
import vn.npstudio.deviceinfo.domain.model.EmptyDirectory
import vn.npstudio.deviceinfo.domain.model.FileSource
import vn.npstudio.deviceinfo.domain.model.MediaAccess
import vn.npstudio.deviceinfo.feature.storage.target
import vn.npstudio.deviceinfo.testing.FakeAllFilesDataSource
import vn.npstudio.deviceinfo.testing.FakeFileContentDataSource
import vn.npstudio.deviceinfo.testing.scannedFile

class AllFilesScanRepositoryImplTest {

    private val a = scannedFile("file:///sdcard/a.mp4", path = "/sdcard/a.mp4", source = FileSource.FILE_SYSTEM)
    private val b = scannedFile("file:///sdcard/b.log", path = "/sdcard/b.log", source = FileSource.FILE_SYSTEM)
    private val dir = EmptyDirectory("file:///sdcard/empty", "empty", "/sdcard/empty")

    @Test
    fun scan_withAccess_returnsTheWholeWalk() = runTest {
        val files = FakeAllFilesDataSource(walk = TreeWalk(listOf(a, b), listOf(dir)))
        val scan = repository(files).scan()

        assertEquals(listOf(a, b), scan.files)
        assertEquals(listOf(dir), scan.emptyDirectories)
        assertEquals(MediaAccess.FULL, scan.mediaAccess)
    }

    @Test
    fun scan_withoutAccess_isEmpty() = runTest {
        val files = FakeAllFilesDataSource(access = false, walk = TreeWalk(listOf(a), listOf(dir)))
        val scan = repository(files).scan()

        assertTrue(scan.files.isEmpty())
        assertTrue(scan.emptyDirectories.isEmpty())
        assertEquals(MediaAccess.NONE, scan.mediaAccess)
    }

    @Test
    fun delete_forgetsOnlyDeletedFiles() = runTest {
        val files = FakeAllFilesDataSource(walk = TreeWalk(listOf(a, b), emptyList()), fail = setOf(b.uri))
        val repository = repository(files)
        repository.scan()

        val result = repository.delete(listOf(a.target(), b.target()))

        assertEquals(setOf(a.uri), result.deleted)
        assertEquals(listOf(b), repository.lastScan.value?.files)
    }

    private fun kotlinx.coroutines.test.TestScope.repository(files: FakeAllFilesDataSource) =
        AllFilesScanRepositoryImpl(files, FakeFileContentDataSource(), StandardTestDispatcher(testScheduler))
}
