package vn.npstudio.deviceinfo.data.source

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.npstudio.deviceinfo.domain.model.StorageType
import vn.npstudio.deviceinfo.domain.model.StorageVolume
import javax.inject.Inject

interface StorageVolumeDataSource {
    /** Blocking; call on the IO dispatcher. Needs no permission. */
    fun readVolumes(): List<StorageVolume>
}

class StorageVolumeDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val sysFs: SysFsReader,
) : StorageVolumeDataSource {

    override fun readVolumes(): List<StorageVolume> = listOfNotNull(readPrimary()) + readRemovable()

    // StorageStatsManager reports the advertised size (e.g. 64 GB) like Settings; the data partition is smaller,
    // and the difference is the OS and reserved space.
    private fun readPrimary(): StorageVolume? {
        val stats = context.getSystemService(StorageStatsManager::class.java) ?: return null
        val total = runCatching { stats.getTotalBytes(StorageManager.UUID_DEFAULT) }.getOrNull()?.takeIf { it > 0 }
            ?: return null
        val free = runCatching { stats.getFreeBytes(StorageManager.UUID_DEFAULT) }.getOrNull() ?: return null
        val partition = runCatching { StatFs(Environment.getDataDirectory().path).totalBytes }.getOrNull()
        return StorageVolume(
            name = null,
            primary = true,
            totalBytes = total,
            freeBytes = free.coerceIn(0, total),
            systemBytes = partition?.let { total - it }?.takeIf { it > 0 },
            type = readType(),
        )
    }

    // Index 0 of getExternalFilesDirs is the primary volume; later entries are SD cards and USB drives.
    private fun readRemovable(): List<StorageVolume> {
        val storageManager = context.getSystemService(StorageManager::class.java)
        return context.getExternalFilesDirs(null).drop(1).filterNotNull().mapNotNull { dir ->
            if (Environment.getExternalStorageState(dir) != Environment.MEDIA_MOUNTED) return@mapNotNull null
            val statFs = runCatching { StatFs(dir.path) }.getOrNull() ?: return@mapNotNull null
            if (statFs.totalBytes <= 0) return@mapNotNull null
            StorageVolume(
                name = storageManager?.getStorageVolume(dir)?.getDescription(context),
                primary = false,
                totalBytes = statFs.totalBytes,
                freeBytes = statFs.availableBytes.coerceIn(0, statFs.totalBytes),
                systemBytes = null,
                type = null,
            )
        }
    }

    // Best effort: UFS shows up as a SCSI disk, eMMC as mmcblk. SELinux may hide both.
    private fun readType(): StorageType? = when {
        sysFs.read("/sys/block/sda/size") != null -> StorageType.UFS
        sysFs.read("/sys/block/mmcblk0/size") != null -> StorageType.EMMC
        sysFs.read("/sys/block/nvme0n1/size") != null -> StorageType.NVME
        else -> null
    }
}
