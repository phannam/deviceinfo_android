package vn.npstudio.deviceinfo.data.source

import vn.npstudio.deviceinfo.domain.model.FileCategory

/** Pure rules for sorting files into categories and junk kinds. */
object FileClassifier {

    private val DOCUMENT_EXTENSIONS = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp", "txt", "rtf", "csv", "md", "epub",
    )
    private val LOG_EXTENSIONS = setOf("log")
    private val TEMP_EXTENSIONS = setOf("tmp", "temp", "bak", "part", "crdownload")

    fun category(name: String, mimeType: String?): FileCategory {
        val mime = mimeType?.lowercase()
        val ext = extension(name)
        return when {
            ext == "apk" || mime == "application/vnd.android.package-archive" -> FileCategory.APK
            mime?.startsWith("image/") == true -> FileCategory.IMAGE
            mime?.startsWith("video/") == true -> FileCategory.VIDEO
            mime?.startsWith("audio/") == true -> FileCategory.AUDIO
            ext in DOCUMENT_EXTENSIONS || mime?.startsWith("text/") == true || mime == "application/pdf" ->
                FileCategory.DOCUMENT
            else -> FileCategory.OTHER
        }
    }

    fun isLog(name: String): Boolean = extension(name) in LOG_EXTENSIONS

    fun isTemp(name: String): Boolean = extension(name) in TEMP_EXTENSIONS || name.startsWith("~")

    fun extension(name: String): String = name.substringAfterLast('.', "").lowercase()
}
