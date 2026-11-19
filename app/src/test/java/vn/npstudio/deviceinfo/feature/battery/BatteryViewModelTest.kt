package vn.npstudio.deviceinfo.feature.battery

import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import vn.npstudio.deviceinfo.common.stateflow.LoadingMode
import vn.npstudio.deviceinfo.data.PollingIntervals
import vn.npstudio.deviceinfo.data.repository.AppConfigRepositoryImpl
import vn.npstudio.deviceinfo.domain.model.BatteryInfo
import vn.npstudio.deviceinfo.domain.model.TemperatureUnit
import vn.npstudio.deviceinfo.testing.FakeAppConfigLocalDataSource
import vn.npstudio.deviceinfo.testing.FakeBatteryRepository
import vn.npstudio.deviceinfo.testing.MainDispatcherRule
import vn.npstudio.deviceinfo.testing.sampleBatteryInfo

class BatteryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createViewModel(updates: MutableSharedFlow<BatteryInfo>) =
        BatteryViewModel(
            FakeBatteryRepository(updates),
            AppConfigRepositoryImpl(FakeAppConfigLocalDataSource()),
            PollingIntervals(),
        )

    @Test
    fun uiState_followsLiveBatteryUpdates() = runTest(mainDispatcherRule.dispatcher) {
        val updates = MutableSharedFlow<BatteryInfo>(replay = 1)
        val viewModel = createViewModel(updates)

        viewModel.uiState.test {
            assertEquals(LoadingMode.INITIAL, awaitItem().loadingMode)

            updates.emit(sampleBatteryInfo)
            val loaded = awaitItem()
            assertEquals(LoadingMode.IDLE, loaded.loadingMode)
            assertEquals(BatteryRowMapper.sections(sampleBatteryInfo, TemperatureUnit.CELSIUS), loaded.sections)
            assertEquals(BatteryRowMapper.hero(sampleBatteryInfo, TemperatureUnit.CELSIUS), loaded.hero)

            val unplugged = sampleBatteryInfo.copy(levelPercent = 79)
            updates.emit(unplugged)
            assertEquals(BatteryRowMapper.sections(unplugged, TemperatureUnit.CELSIUS), awaitItem().sections)
        }
    }

    @Test
    fun uiState_remapsWhenTemperatureUnitChanges() = runTest(mainDispatcherRule.dispatcher) {
        val config = AppConfigRepositoryImpl(FakeAppConfigLocalDataSource())
        val viewModel = BatteryViewModel(FakeBatteryRepository(), config, PollingIntervals())

        viewModel.uiState.test {
            assertEquals(LoadingMode.INITIAL, awaitItem().loadingMode)
            assertEquals(BatteryRowMapper.sections(sampleBatteryInfo, TemperatureUnit.CELSIUS), awaitItem().sections)

            config.setTemperatureUnit(TemperatureUnit.FAHRENHEIT)
            assertEquals(BatteryRowMapper.sections(sampleBatteryInfo, TemperatureUnit.FAHRENHEIT), awaitItem().sections)
        }
    }

    @Test
    fun chart_recordsOneSamplePerTickAndSwitchesMode() = runTest(mainDispatcherRule.dispatcher) {
        val updates = MutableSharedFlow<BatteryInfo>(replay = 1)
        val viewModel = createViewModel(updates)

        viewModel.uiState.test {
            awaitItem()
            updates.emit(sampleBatteryInfo)
            assertEquals(1, awaitItem().chart?.points?.size)

            // A new reading between ticks updates the rows but adds no sample.
            updates.emit(sampleBatteryInfo.copy(currentNowMicroamps = 900_000))
            assertEquals(listOf(watts(450_000)), awaitItem().chart?.points)

            val ticked = awaitItem().chart!!
            assertEquals(2_000L, testScheduler.currentTime)
            assertEquals(listOf(watts(450_000), watts(900_000)), ticked.points)

            viewModel.setChartMode(BatteryChartMode.CURRENT.ordinal)
            val current = awaitItem().chart!!
            assertEquals(BatteryChartMode.CURRENT.ordinal, current.selectedMode)
            assertEquals(listOf(450f, 900f), current.points)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun watts(microamps: Int) =
        BatterySample.of(sampleBatteryInfo.copy(currentNowMicroamps = microamps)).powerWatts

    @Test
    fun uiState_stopsUpstreamFiveSecondsAfterLastSubscriber() = runTest(mainDispatcherRule.dispatcher) {
        val updates = MutableSharedFlow<BatteryInfo>(replay = 1)
        updates.emit(sampleBatteryInfo)
        val viewModel = createViewModel(updates)

        viewModel.uiState.test {
            assertEquals(LoadingMode.INITIAL, awaitItem().loadingMode)
            assertEquals(LoadingMode.IDLE, awaitItem().loadingMode)
            assertEquals(1, updates.subscriptionCount.value)
            cancelAndIgnoreRemainingEvents()
        }
        testScheduler.advanceTimeBy(5_001L)
        testScheduler.runCurrent()

        assertEquals(0, updates.subscriptionCount.value)
    }
}
