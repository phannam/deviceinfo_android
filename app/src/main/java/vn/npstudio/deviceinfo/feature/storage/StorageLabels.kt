package vn.npstudio.deviceinfo.feature.storage

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.domain.model.FileCategory

@get:StringRes
val FileCategory.labelRes: Int
    get() = when (this) {
        FileCategory.IMAGE -> R.string.storage_cat_image
        FileCategory.VIDEO -> R.string.storage_cat_video
        FileCategory.AUDIO -> R.string.storage_cat_audio
        FileCategory.DOCUMENT -> R.string.storage_cat_document
        FileCategory.APK -> R.string.storage_cat_apk
        FileCategory.OTHER -> R.string.storage_cat_other
    }

@get:ColorRes
val FileCategory.colorRes: Int
    get() = when (this) {
        FileCategory.IMAGE -> R.color.storage_cat_image
        FileCategory.VIDEO -> R.color.storage_cat_video
        FileCategory.AUDIO -> R.color.storage_cat_audio
        FileCategory.DOCUMENT -> R.color.storage_cat_document
        FileCategory.APK -> R.color.storage_cat_apk
        FileCategory.OTHER -> R.color.storage_cat_other
    }

@get:DrawableRes
val FileCategory.iconRes: Int
    get() = when (this) {
        FileCategory.IMAGE -> R.drawable.ic_image
        FileCategory.VIDEO -> R.drawable.ic_movie
        FileCategory.AUDIO -> R.drawable.ic_audio
        FileCategory.DOCUMENT -> R.drawable.ic_document
        FileCategory.APK -> R.drawable.ic_android
        FileCategory.OTHER -> R.drawable.ic_file
    }
