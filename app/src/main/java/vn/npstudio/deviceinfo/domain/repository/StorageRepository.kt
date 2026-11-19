package vn.npstudio.deviceinfo.domain.repository

import vn.npstudio.deviceinfo.domain.model.StorageVolume

interface StorageRepository {
    /** The primary volume first, then mounted removable volumes. */
    suspend fun getVolumes(): List<StorageVolume>
}
