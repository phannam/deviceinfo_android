package vn.npstudio.deviceinfo.data.source

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.npstudio.deviceinfo.domain.model.EmptyDirectory
import vn.npstudio.deviceinfo.domain.model.FileSource
import vn.npstudio.deviceinfo.domain.model.ScannedFile
import javax.inject.Inject

data class TreeWalk(val files: List<ScannedFile>, val emptyDirectories: List<EmptyDirectory>)

/** Folders granted through `ACTION_OPEN_DOCUMENT_TREE`; the persisted grants are the only storage. */
interface DocumentTreeDataSource {
    fun grantedTrees(): List<String>

    fun persist(treeUri: String)

    fun release(treeUri: String)

    /** Blocking, recursive. */
    fun walk(treeUri: String): TreeWalk
}

class DocumentTreeDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : DocumentTreeDataSource {

    private val resolver get() = context.contentResolver

    override fun grantedTrees(): List<String> = resolver.persistedUriPermissions
        .filter { it.isReadPermission && DocumentsContract.isTreeUri(it.uri) }
        .map { it.uri.toString() }

    override fun persist(treeUri: String) {
        runCatching { resolver.takePersistableUriPermission(Uri.parse(treeUri), FLAGS) }
    }

    override fun release(treeUri: String) {
        runCatching { resolver.releasePersistableUriPermission(Uri.parse(treeUri), FLAGS) }
    }

    override fun walk(treeUri: String): TreeWalk {
        val tree = Uri.parse(treeUri)
        val files = mutableListOf<ScannedFile>()
        val empty = mutableListOf<EmptyDirectory>()
        val rootId = runCatching { DocumentsContract.getTreeDocumentId(tree) }.getOrNull()
            ?: return TreeWalk(emptyList(), emptyList())
        walkChildren(tree, rootId, displayPath(rootId), files, empty)
        return TreeWalk(files, empty)
    }

    // Returns whether the directory had any child.
    private fun walkChildren(
        tree: Uri,
        parentId: String,
        parentPath: String?,
        files: MutableList<ScannedFile>,
        empty: MutableList<EmptyDirectory>,
    ): Boolean {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val cursor = runCatching { resolver.query(childrenUri, PROJECTION, null, null, null) }.getOrNull()
            ?: return true
        var hasChildren = false
        cursor.use {
            while (it.moveToNext()) {
                hasChildren = true
                val id = it.getString(0) ?: continue
                val name = it.getString(1) ?: continue
                val mime = it.getString(2)
                val path = parentPath?.let { parent -> "$parent/$name" }
                val uri = DocumentsContract.buildDocumentUriUsingTree(tree, id).toString()
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    if (!walkChildren(tree, id, path, files, empty)) empty += EmptyDirectory(uri, name, path)
                } else {
                    files += ScannedFile(
                        uri = uri,
                        name = name,
                        path = path,
                        sizeBytes = if (it.isNull(3)) 0 else it.getLong(3),
                        modifiedMillis = if (it.isNull(4)) 0 else it.getLong(4),
                        mimeType = mime,
                        category = FileClassifier.category(name, mime),
                        source = FileSource.DOCUMENT_TREE,
                    )
                }
            }
        }
        return hasChildren
    }

    companion object {
        private const val FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        private val PROJECTION = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )

        /** External storage document ids look like `primary:Download/Foo`; other providers have no path. */
        fun displayPath(documentId: String): String? {
            val volume = documentId.substringBefore(':', missingDelimiterValue = "")
            if (volume.isEmpty()) return null
            val relative = documentId.substringAfter(':').trimEnd('/')
            val root = if (volume == "primary") "/storage/emulated/0" else "/storage/$volume"
            return if (relative.isEmpty()) root else "$root/$relative"
        }
    }
}
