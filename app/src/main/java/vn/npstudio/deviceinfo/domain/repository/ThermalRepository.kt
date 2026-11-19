package vn.npstudio.deviceinfo.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.npstudio.deviceinfo.domain.model.ThermalInfo

interface ThermalRepository {
    /** Polls thermal zones while collected. */
    fun observe(): Flow<ThermalInfo>
}
