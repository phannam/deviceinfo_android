package vn.npstudio.deviceinfo.feature.temperature

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import vn.npstudio.deviceinfo.common.stateflow.LoadingMode
import vn.npstudio.deviceinfo.data.repository.AppConfigRepositoryImpl
import vn.npstudio.deviceinfo.domain.model.TemperatureUnit
import vn.npstudio.deviceinfo.testing.FakeAppConfigLocalDataSource
import vn.npstudio.deviceinfo.testing.FakeThermalRepository
import vn.npstudio.deviceinfo.testing.MainDispatcherRule
import vn.npstudio.deviceinfo.testing.sampleThermalInfo

class TemperatureViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun uiState_showsZonesAndFollowsTemperatureUnit() = runTest(mainDispatcherRule.dispatcher) {
        val config = AppConfigRepositoryImpl(FakeAppConfigLocalDataSource())
        val viewModel = TemperatureViewModel(FakeThermalRepository(), config)

        viewModel.uiState.test {
            assertEquals(LoadingMode.INITIAL, awaitItem().loadingMode)
            val loaded = awaitItem()
            assertEquals(LoadingMode.IDLE, loaded.loadingMode)
            assertEquals(TemperatureRowMapper.sections(sampleThermalInfo, TemperatureUnit.CELSIUS), loaded.sections)
            assertEquals(TemperatureRowMapper.hero(sampleThermalInfo, TemperatureUnit.CELSIUS), loaded.hero)

            config.setTemperatureUnit(TemperatureUnit.FAHRENHEIT)
            assertEquals(TemperatureRowMapper.hero(sampleThermalInfo, TemperatureUnit.FAHRENHEIT), awaitItem().hero)
        }
    }
}
