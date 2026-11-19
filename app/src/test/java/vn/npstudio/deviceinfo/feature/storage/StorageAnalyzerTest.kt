package vn.npstudio.deviceinfo.feature.storage

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.npstudio.deviceinfo.domain.model.DuplicateGroup
import vn.npstudio.deviceinfo.domain.model.EmptyDirectory
import vn.npstudio.deviceinfo.domain.model.MediaAccess
import vn.npstudio.deviceinfo.domain.model.StorageScan
import vn.npstudio.deviceinfo.testing.scannedFile

class StorageAnalyzerTest {

    private val day = 24L * 60 * 60 * 1000
    private val now = 100 * day

    private fun scan(vararg files: vn.npstudio.deviceinfo.domain.model.ScannedFile) =
        StorageScan(files.toList(), listOf(EmptyDirectory("dir", "dir", null)), emptyList(), MediaAccess.FULL, now)

    @Test
    fun redundant_putsEachFileInOneBucket() {
        val empty = scannedFile("e", size = 0, path = "/a.log")
        val log = scannedFile("l", size = 10, path = "/b.log")
        val temp = scannedFile("t", size = 5, path = "/c.tmp")
        val normal = scannedFile("n", size = 7, path = "/d.jpg")

        val result = StorageAnalyzer.redundant(scan(empty, log, temp, normal))

        assertEquals(listOf(empty), result.emptyFiles)
        assertEquals(listOf(log), result.logs)
        assertEquals(listOf(temp), result.temps)
        assertEquals(4, result.count)
        assertEquals(15L, result.totalBytes)
    }

    @Test
    fun large_keepsFilesAboveLimitSortedBySize() {
        val small = scannedFile("s", size = StorageAnalyzer.LARGE_FILE_BYTES)
        val big = scannedFile("b", size = 20_000_000)
        val bigger = scannedFile("bb", size = 30_000_000)

        assertEquals(listOf(bigger, big), StorageAnalyzer.large(scan(small, big, bigger)))
    }

    @Test
    fun recent_keepsLastSevenDaysNewestFirst() {
        val old = scannedFile("o", modified = now - 8 * day)
        val mid = scannedFile("m", modified = now - 3 * day)
        val new = scannedFile("n", modified = now - day)

        assertEquals(listOf(new, mid), StorageAnalyzer.recent(scan(old, mid, new), now))
    }

    @Test
    fun recent_includesClockSkewedFutureFiles() {
        val future = scannedFile("f", modified = now + day)

        assertEquals(listOf(future), StorageAnalyzer.recent(scan(future), now))
    }

    @Test
    fun extraCopies_keepsOldestCopy() {
        val a = scannedFile("a", modified = 3)
        val b = scannedFile("b", modified = 1)
        val c = scannedFile("c", modified = 2)

        assertEquals(listOf(c, a), StorageAnalyzer.extraCopies(DuplicateGroup(1_000, listOf(a, b, c))))
    }
}
