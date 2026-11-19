package vn.npstudio.deviceinfo.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import vn.npstudio.deviceinfo.data.PollingIntervals
import vn.npstudio.deviceinfo.data.source.CpuInfoDataSource
import vn.npstudio.deviceinfo.data.source.ThermalDataSource
import vn.npstudio.deviceinfo.domain.model.ThermalInfo
import vn.npstudio.deviceinfo.domain.repository.ThermalRepository
import javax.inject.Inject

class ThermalRepositoryImpl @Inject constructor(
    private val thermalDataSource: ThermalDataSource,
    private val cpuInfoDataSource: CpuInfoDataSource,
    private val ioDispatcher: CoroutineDispatcher,
    private val pollingIntervals: PollingIntervals,
) : ThermalRepository {

    override fun observe(): Flow<ThermalInfo> = flow {
        while (true) {
            emit(
                ThermalInfo(
                    zones = thermalDataSource.readZones(),
                    status = cpuInfoDataSource.thermalStatus(),
                    headroom = cpuInfoDataSource.thermalHeadroom(),
                    batteryCelsius = thermalDataSource.batteryTemperatureTenths()?.let { it / 10.0 },
                ),
            )
            delay(pollingIntervals.thermalMillis)
        }
    }
        .distinctUntilChanged()
        .flowOn(ioDispatcher)
}
