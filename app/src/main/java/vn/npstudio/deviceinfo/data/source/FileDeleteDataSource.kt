package vn.npstudio.deviceinfo.data.source

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.npstudio.deviceinfo.domain.model.DeleteResult
import vn.npstudio.deviceinfo.domain.model.DeleteTarget
import vn.npstudio.deviceinfo.domain.model.FileSource
import java.io.File
import javax.inject.Inject

interface FileDeleteDataSource {
    /** Blocking. */
    fun delete(targets: List<DeleteTarget>): DeleteResult
}

class FileDeleteDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : FileDeleteDataSource {

    override fun delete(targets: List<DeleteTarget>): DeleteResult {
        val deleted = mutableSetOf<String>()
        val failed = mutableSetOf<String>()
        // Android 11+: anything MediaStore knows as image/video/audio goes through one consent dialog,
        // including files found in a SAF folder (the folder grant alone often can't delete them).
        val consent = mutableMapOf<String, Uri>()
        val direct = mutableListOf<DeleteTarget>()
        targets.forEach { target ->
            val media = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) mediaUri(target) else null
            if (media != null) consent[target.uri] = media else direct += target
        }
        direct.forEach { target ->
            (if (deleteDirectly(target)) deleted else failed) += target.uri
        }
        if (consent.isEmpty() || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return DeleteResult(deleted, failed)
        val request = runCatching { MediaStore.createDeleteRequest(resolver, consent.values.toList()) }.getOrNull()
            ?: return DeleteResult(deleted, failed + consent.keys)
        return DeleteResult(deleted, failed, consent.keys.toHashSet(), request.intentSender)
    }

    private val resolver get() = context.contentResolver

    private fun deleteDirectly(target: DeleteTarget): Boolean {
        val uri = Uri.parse(target.uri)
        // Android 10 and lower: with WRITE_EXTERNAL_STORAGE the file itself can be removed, which is what
        // MediaStore/SAF deletes don't reliably do there. The MediaStore row is cleaned up afterwards.
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q && deleteFile(target.path)) {
            if (target.source == FileSource.MEDIA_STORE) runCatching { resolver.delete(uri, null, null) }
            return true
        }
        return runCatching {
            when (target.source) {
                FileSource.MEDIA_STORE -> resolver.delete(uri, null, null) > 0 && !exists(target.path)
                else -> DocumentsContract.deleteDocument(resolver, uri)
            }
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun deleteFile(path: String?): Boolean {
        val file = path?.let(::File)?.takeIf { it.isAbsolute } ?: return false
        return runCatching { (file.isFile || (file.isDirectory && file.list().isNullOrEmpty())) && file.delete() }
            .getOrDefault(false)
    }

    private fun exists(path: String?): Boolean = path != null && runCatching { File(path).exists() }.getOrDefault(false)

    /** A `content://media/.../images|video|audio/media/ID` URI for [target], or null when it isn't media. */
    @RequiresApi(Build.VERSION_CODES.R)
    private fun mediaUri(target: DeleteTarget): Uri? {
        val uri = Uri.parse(target.uri)
        val store = when (target.source) {
            FileSource.MEDIA_STORE -> uri
            else -> runCatching { MediaStore.getMediaUri(context, uri) }.getOrNull() ?: return null
        }
        if (isMediaCollection(store)) return store
        val id = runCatching { ContentUris.parseId(store) }.getOrNull()?.takeIf { it >= 0 } ?: return null
        val projection = arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE, MediaStore.Files.FileColumns.MIME_TYPE)
        val row = runCatching {
            resolver.query(MediaStore.Files.getContentUri("external"), projection, "${MediaStore.Files.FileColumns._ID}=?", arrayOf(id.toString()), null)
        }.getOrNull()?.use { c -> if (c.moveToFirst()) c.getInt(0) to c.getString(1).orEmpty() else null } ?: return null
        val collection = when {
            row.first == MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE || row.second.startsWith("image/") -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            row.first == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO || row.second.startsWith("video/") -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            row.first == MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO || row.second.startsWith("audio/") -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            else -> return null
        }
        return ContentUris.withAppendedId(collection, id)
    }

    private fun isMediaCollection(uri: Uri): Boolean =
        uri.pathSegments.getOrNull(1) in setOf("images", "video", "audio")
}
