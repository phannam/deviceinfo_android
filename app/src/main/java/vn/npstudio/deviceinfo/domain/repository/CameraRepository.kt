package vn.npstudio.deviceinfo.domain.repository

import vn.npstudio.deviceinfo.domain.model.CameraInfo

interface CameraRepository {
    /** Every camera the system lists; empty when there is none or the camera service is unavailable. */
    suspend fun getCameras(): List<CameraInfo>
}
