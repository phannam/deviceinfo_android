package vn.npstudio.deviceinfo.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import vn.npstudio.deviceinfo.data.PollingIntervals
import vn.npstudio.deviceinfo.data.source.NetworkDataSource
import vn.npstudio.deviceinfo.data.source.TelephonyDataSource
import vn.npstudio.deviceinfo.domain.model.MobileDetails
import vn.npstudio.deviceinfo.domain.model.NetworkInfo
import vn.npstudio.deviceinfo.domain.repository.NetworkRepository
import javax.inject.Inject

class NetworkRepositoryImpl @Inject constructor(
    private val networkDataSource: NetworkDataSource,
    private val telephonyDataSource: TelephonyDataSource,
    private val ioDispatcher: CoroutineDispatcher,
    private val pollingIntervals: PollingIntervals,
) : NetworkRepository {

    // Polling also picks up a permission granted from a row, so the tab needs no reload hook.
    override fun observe(): Flow<NetworkInfo> = flow {
        val wifiFeatures = networkDataSource.wifiFeatures()
        while (true) {
            emit(read().let { it.copy(wifi = it.wifi.copy(features = wifiFeatures)) })
            delay(pollingIntervals.networkMillis)
        }
    }
        .distinctUntilChanged()
        .flowOn(ioDispatcher)

    private fun read(): NetworkInfo {
        val connectivity = networkDataSource.connectivity()
        return NetworkInfo(
            connection = connectivity.connection,
            link = connectivity.link,
            wifi = networkDataSource.wifi(connectivity.wifiConnected),
            mobile = MobileDetails(
                connected = connectivity.cellularConnected,
                dataEnabled = networkDataSource.mobileDataEnabled(),
                roaming = networkDataSource.networkRoaming(),
                signalDbm = networkDataSource.mobileSignalDbm(),
                telephony = telephonyDataSource.telephony(),
            ),
            sims = networkDataSource.simCards(),
            traffic = networkDataSource.traffic(),
        )
    }
}
