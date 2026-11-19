package vn.npstudio.deviceinfo.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.npstudio.deviceinfo.domain.model.NetworkInfo

interface NetworkRepository {
    /** Emits now, then every polling interval while collected. */
    fun observe(): Flow<NetworkInfo>
}
