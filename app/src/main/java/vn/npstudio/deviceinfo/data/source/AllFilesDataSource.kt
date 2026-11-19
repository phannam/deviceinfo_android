package vn.npstudio.deviceinfo.data.source

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.npstudio.deviceinfo.domain.model.DeleteResult
import vn.npstudio.deviceinfo.domain.model.DeleteTarget
import vn.npstudio.deviceinfo.domain.model.EmptyDirectory
import vn.npstudio.deviceinfo.domain.model.FileSource
import vn.npstudio.deviceinfo.domain.model.ScannedFile
import java.io.File
import javax.inject.Inject

/**
 * Shared storage through `java.io.File`. Needs `MANAGE_EXTERNAL_STORAGE` on Android 11+ and
 * READ/WRITE_EXTERNAL_STORAGE on Android 10 and lower. All methods but [hasAccess] block.
 */
interface AllFilesDataSource {
    fun hasAccess(): Boolean

    /** Every file and empty directory under the primary shared storage. */
    fun walk(): TreeWalk

    fun delete(targets: List<DeleteTarget>): DeleteResult
}

class AllFilesDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : AllFilesDataSource {

    override fun hasAccess(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        LEGACY_PERMISSIONS.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    }

    override fun walk(): TreeWalk {
        @Suppress("DEPRECATION") // Still the primary shared storage root; the app has all-files access here.
        val root = Environment.getExternalStorageDirectory()
        val skipped = skippedDirectories(root)
        val files = mutableListOf<ScannedFile>()
        val empty = mutableListOf<EmptyDirectory>()
        val stack = ArrayDeque<File>().apply { add(root) }
        while (stack.isNotEmpty()) {
            val dir = stack.removeLast()
            // Null means unreadable: neither empty nor scannable.
            val children = runCatching { dir.listFiles() }.getOrNull() ?: continue
            if (children.isEmpty() && dir != root) {
                empty += EmptyDirectory(Uri.fromFile(dir).toString(), dir.name, dir.absolutePath)
                continue
            }
            children.forEach { child ->
                when {
                    child.isDirectory -> if (child.absolutePath !in skipped) stack.add(child)
                    child.isFile -> files += scanned(child)
                }
            }
        }
        return TreeWalk(files, empty)
    }

    override fun delete(targets: List<DeleteTarget>): DeleteResult {
        val deleted = mutableSetOf<String>()
        val failed = mutableSetOf<String>()
        val removedPaths = mutableListOf<String>()
        targets.forEach { target ->
            val file = (target.path ?: Uri.parse(target.uri).path)?.let(::File)
            if (file == null) {
                failed += target.uri
                return@forEach
            }
            val ok = runCatching {
                // Only files and empty directories; a directory that gained children is left alone.
                (file.isFile || (file.isDirectory && file.list().isNullOrEmpty())) && file.delete()
            }.getOrDefault(false)
            if (ok) {
                deleted += target.uri
                removedPaths += file.absolutePath
            } else if (!file.exists()) {
                // Already gone (deleted elsewhere since the scan): drop it from the list too.
                deleted += target.uri
            } else {
                failed += target.uri
            }
        }
        // Lets MediaStore drop rows for the removed files so other apps (and the gallery) stop showing them.
        if (removedPaths.isNotEmpty()) {
            MediaScannerConnection.scanFile(context, removedPaths.toTypedArray(), null, null)
        }
        return DeleteResult(deleted, failed)
    }

    private fun scanned(file: File): ScannedFile {
        val name = file.name
        val mime = name.substringAfterLast('.', "").takeIf { it.isNotEmpty() }
            ?.let { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it.lowercase()) }
        return ScannedFile(
            uri = Uri.fromFile(file).toString(),
            name = name,
            path = file.absolutePath,
            sizeBytes = file.length(),
            modifiedMillis = file.lastModified(),
            mimeType = mime,
            category = FileClassifier.category(name, mime),
            source = FileSource.FILE_SYSTEM,
        )
    }

    // Other apps' private folders are unreadable on Android 11+ even with all-files access; listing them
    // returns nothing, which would otherwise show them as empty directories.
    private fun skippedDirectories(root: File): Set<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            setOf(File(root, "Android/data").absolutePath, File(root, "Android/obb").absolutePath)
        } else {
            emptySet()
        }

    companion object {
        val LEGACY_PERMISSIONS = arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
        )

        /** The "All files access" settings page for this app (Android 11+). */
        fun settingsIntents(context: Context): List<Intent> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                listOf(
                    Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}")),
                    Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
                )
            } else {
                emptyList()
            }
    }
}
