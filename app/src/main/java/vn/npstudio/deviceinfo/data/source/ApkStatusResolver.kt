package vn.npstudio.deviceinfo.data.source

import vn.npstudio.deviceinfo.domain.model.ApkStatus

object ApkStatusResolver {

    /** [installedVersionCode] is null when the package is not installed. */
    fun resolve(apkVersionCode: Long?, installedVersionCode: Long?): ApkStatus = when {
        apkVersionCode == null -> ApkStatus.INVALID
        installedVersionCode == null -> ApkStatus.NOT_INSTALLED
        apkVersionCode < installedVersionCode -> ApkStatus.OLD_VERSION
        apkVersionCode == installedVersionCode -> ApkStatus.INSTALLED
        else -> ApkStatus.NEWER_VERSION
    }
}
