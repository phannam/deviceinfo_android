package vn.npstudio.deviceinfo.domain.model

enum class StorageType { UFS, EMMC, NVME }

/**
 * One mounted storage volume. [systemBytes] is the space outside the user data partition
 * (OS images and reserved blocks); it is only known for the primary volume.
 */
data class StorageVolume(
    val name: String?,
    val primary: Boolean,
    val totalBytes: Long,
    val freeBytes: Long,
    val systemBytes: Long?,
    val type: StorageType?,
)
