package vn.npstudio.deviceinfo.feature.battery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import vn.npstudio.deviceinfo.common.stateflow.LoadingMode
import vn.npstudio.deviceinfo.data.PollingIntervals
import vn.npstudio.deviceinfo.domain.model.BatteryInfo
import vn.npstudio.deviceinfo.domain.repository.AppConfigRepository
import vn.npstudio.deviceinfo.domain.repository.BatteryRepository
import vn.npstudio.deviceinfo.ui.list.InfoListUiState
import javax.inject.Inject

@HiltViewModel
class BatteryViewModel @Inject constructor(
    repository: BatteryRepository,
    appConfigRepository: AppConfigRepository,
    pollingIntervals: PollingIntervals,
) : ViewModel() {

    private val chartMode = MutableStateFlow(BatteryChartMode.POWER)

    // Kept in the ViewModel so the chart survives tab switches; ticks keep it scrolling when readings hold steady.
    private val history = BatteryHistory(BatteryChartMapper.HISTORY_SIZE)
    private var tickCount = 0L
    private var sampledTick = 0L

    private val ticks: Flow<Long> = flow {
        while (true) {
            emit(++tickCount)
            delay(pollingIntervals.batteryPropertiesMillis)
        }
    }

    /** Latest reading with the history; a sample is recorded once per tick. */
    private val readings: Flow<Pair<BatteryInfo, List<BatterySample>>> =
        combine(repository.observe(), ticks) { info, tick ->
            if (tick != sampledTick) {
                sampledTick = tick
                history.add(info)
            }
            info to history.samples
        }

    // The receiver and polling run only while subscribed; they stop 5 s after the tab leaves RESUMED.
    val uiState: StateFlow<InfoListUiState> = combine(
        readings,
        appConfigRepository.config.map { it.temperatureUnit }.distinctUntilChanged(),
        chartMode,
    ) { (info, samples), unit, mode ->
        InfoListUiState(
            loadingMode = LoadingMode.IDLE,
            sections = BatteryRowMapper.sections(info, unit),
            hero = BatteryRowMapper.hero(info, unit),
            chart = BatteryChartMapper.chart(samples, mode),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InfoListUiState())

    fun setChartMode(index: Int) {
        BatteryChartMode.entries.getOrNull(index)?.let { chartMode.value = it }
    }
}
