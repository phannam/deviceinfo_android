package vn.npstudio.deviceinfo.domain.model

enum class FileCategory { IMAGE, VIDEO, AUDIO, DOCUMENT, APK, OTHER }

/**
 * Where a file was found; decides how it is deleted (MediaStore delete request, `DocumentsContract`,
 * or `java.io.File` with all-files access).
 */
enum class FileSource { MEDIA_STORE, DOCUMENT_TREE, FILE_SYSTEM }

/** [uri] is a content URI; [path] is a display path such as `/storage/emulated/0/Download/a.apk`, if known. */
data class ScannedFile(
    val uri: String,
    val name: String,
    val path: String?,
    val sizeBytes: Long,
    val modifiedMillis: Long,
    val mimeType: String?,
    val category: FileCategory,
    val source: FileSource,
)

/** A directory with no children, found in a user-granted folder. */
data class EmptyDirectory(val uri: String, val name: String, val path: String?)

/**
 * Result of one full scan. MediaStore only lists media (and, on Android 10 and lower, every file);
 * [treeUris] are the folders the user granted through the system picker, scanned in full.
 */
data class StorageScan(
    val files: List<ScannedFile>,
    val emptyDirectories: List<EmptyDirectory>,
    val treeUris: List<String>,
    val mediaAccess: MediaAccess,
    val scannedAtMillis: Long,
) {
    fun bytesBy(category: FileCategory): Long = files.filter { it.category == category }.sumOf { it.sizeBytes }
}

enum class MediaAccess { FULL, PARTIAL, NONE }

/** Files with identical content; [sizeBytes] is the size of one copy. */
data class DuplicateGroup(val sizeBytes: Long, val files: List<ScannedFile>) {
    /** Space freed by keeping one copy. */
    val reclaimableBytes: Long get() = sizeBytes * (files.size - 1)
}

enum class ApkStatus { OLD_VERSION, INSTALLED, NEWER_VERSION, NOT_INSTALLED, INVALID }

data class ApkDetails(
    val file: ScannedFile,
    val label: String?,
    val packageName: String?,
    val versionName: String?,
    val versionCode: Long?,
    val status: ApkStatus,
)

/** [path] is the absolute file path when known; Android 10 and lower delete through it. */
data class DeleteTarget(val uri: String, val source: FileSource, val path: String? = null)

/** [consent] is an `IntentSender` for the system delete dialog covering [consentUris]. */
data class DeleteResult(
    val deleted: Set<String>,
    val failed: Set<String>,
    val consentUris: Set<String> = emptySet(),
    val consent: android.content.IntentSender? = null,
)
