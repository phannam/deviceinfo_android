package vn.npstudio.deviceinfo.data.source

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.npstudio.deviceinfo.domain.model.ApkDetails
import vn.npstudio.deviceinfo.domain.model.ScannedFile
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject

/** Reads file content through the ContentResolver. All methods block. */
interface FileContentDataSource {
    /** SHA-256 hex of the content, or null when unreadable. */
    fun hash(file: ScannedFile): String?

    fun readApk(file: ScannedFile): ApkDetails
}

class FileContentDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : FileContentDataSource {

    override fun hash(file: ScannedFile): String? = runCatching {
        context.contentResolver.openInputStream(Uri.parse(file.uri))?.use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
    }.getOrNull()

    // PackageManager parses archives by path only, so content URIs are copied to the cache first.
    override fun readApk(file: ScannedFile): ApkDetails {
        val pm = context.packageManager
        val direct = file.path?.let(::File)?.takeIf { it.canRead() }
        val temp = if (direct == null) copyToCache(file) else null
        val archive = direct ?: temp
        try {
            val info = archive?.let { archiveInfo(pm, it.path) }
            info?.applicationInfo?.apply {
                sourceDir = archive.path
                publicSourceDir = archive.path
            }
            val versionCode = info?.let(::versionCode)
            val installed = info?.packageName?.let { installedVersion(pm, it) }
            return ApkDetails(
                file = file,
                label = info?.applicationInfo?.loadLabel(pm)?.toString(),
                packageName = info?.packageName,
                versionName = info?.versionName,
                versionCode = versionCode,
                status = ApkStatusResolver.resolve(versionCode, installed),
            )
        } finally {
            temp?.delete()
        }
    }

    private fun copyToCache(file: ScannedFile): File? = runCatching {
        val out = File.createTempFile("scan", ".apk", context.cacheDir)
        context.contentResolver.openInputStream(Uri.parse(file.uri))?.use { input ->
            out.outputStream().use(input::copyTo)
        } ?: run { out.delete(); return null }
        out
    }.getOrNull()

    private fun archiveInfo(pm: PackageManager, path: String): PackageInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(path, 0)
        }
    }.getOrNull()

    // Only launcher apps are visible (manifest <queries>); others read as not installed.
    private fun installedVersion(pm: PackageManager, packageName: String): Long? = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0)
        }
        versionCode(info)
    }.getOrNull()

    private fun versionCode(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}
