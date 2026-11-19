package vn.npstudio.deviceinfo.data.source

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.npstudio.deviceinfo.domain.model.FileSource
import vn.npstudio.deviceinfo.domain.model.MediaAccess
import vn.npstudio.deviceinfo.domain.model.ScannedFile
import javax.inject.Inject

interface MediaStoreFileDataSource {
    fun access(): MediaAccess

    /** Blocking. Android 11+ returns only media files and this app's own files. */
    fun queryFiles(): List<ScannedFile>
}

class MediaStoreFileDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : MediaStoreFileDataSource {

    override fun access(): MediaAccess = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            val full = MEDIA_PERMISSIONS_33.all(::granted)
            when {
                full -> MediaAccess.FULL
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                    granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) -> MediaAccess.PARTIAL
                MEDIA_PERMISSIONS_33.any(::granted) -> MediaAccess.PARTIAL
                else -> MediaAccess.NONE
            }
        }
        // Android 10 and lower delete files only with WRITE_EXTERNAL_STORAGE; reading alone is partial.
        !granted(Manifest.permission.READ_EXTERNAL_STORAGE) -> MediaAccess.NONE
        Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q && !granted(Manifest.permission.WRITE_EXTERNAL_STORAGE) ->
            MediaAccess.PARTIAL
        else -> MediaAccess.FULL
    }

    // createDeleteRequest is reliable only with URIs from the matching media collection.
    private fun typedCollection(mediaType: Int) = when (mediaType) {
        MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        else -> MediaStore.Files.getContentUri("external")
    }

    @Suppress("DEPRECATION") // DATA is still filled on every version and is the only full display path.
    override fun queryFiles(): List<ScannedFile> {
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.DATE_ADDED,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
            MediaStore.Files.FileColumns.MIME_TYPE,
        )
        // Folder rows have no MIME type on Android 10 and lower.
        val selection = "${MediaStore.Files.FileColumns.MIME_TYPE} IS NOT NULL"
        val cursor = runCatching { context.contentResolver.query(collection, projection, selection, null, null) }
            .getOrNull() ?: return emptyList()
        return cursor.use {
            val idCol = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val nameCol = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val dataCol = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
            val sizeCol = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
            val dateCol = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
            val addedCol = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
            val typeCol = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
            val mimeCol = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
            buildList {
                while (it.moveToNext()) {
                    val path = it.getString(dataCol)
                    val name = it.getString(nameCol) ?: path?.substringAfterLast('/') ?: continue
                    val mime = it.getString(mimeCol)
                    add(
                        ScannedFile(
                            uri = ContentUris.withAppendedId(typedCollection(it.getInt(typeCol)), it.getLong(idCol)).toString(),
                            name = name,
                            path = path,
                            sizeBytes = it.getLong(sizeCol).coerceAtLeast(0),
                            modifiedMillis = maxOf(it.getLong(dateCol), it.getLong(addedCol)) * 1_000,
                            mimeType = mime,
                            category = FileClassifier.category(name, mime),
                            source = FileSource.MEDIA_STORE,
                        ),
                    )
                }
            }
        }
    }

    private fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    companion object {
        val MEDIA_PERMISSIONS_33 = listOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO,
        )

        /** Runtime permissions to request for media access on this device. */
        val requestPermissions: Array<String>
            get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                MEDIA_PERMISSIONS_33.toTypedArray()
            } else {
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
    }
}
