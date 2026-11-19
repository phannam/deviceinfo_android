package vn.npstudio.deviceinfo.feature.main

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import vn.npstudio.deviceinfo.data.repository.AppConfigRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.ScreenTestResultRepositoryImpl
import vn.npstudio.deviceinfo.domain.model.TabId
import vn.npstudio.deviceinfo.domain.model.TabPreferences
import vn.npstudio.deviceinfo.domain.model.TemperatureUnit
import vn.npstudio.deviceinfo.feature.battery.BatteryRowMapper
import vn.npstudio.deviceinfo.feature.cpu.CpuRowMapper
import vn.npstudio.deviceinfo.feature.device.DeviceRowMapper
import vn.npstudio.deviceinfo.feature.camera.CameraRowMapper
import vn.npstudio.deviceinfo.feature.temperature.TemperatureRowMapper
import vn.npstudio.deviceinfo.feature.display.DisplayRowMapper
import vn.npstudio.deviceinfo.feature.storage.RamRowMapper
import vn.npstudio.deviceinfo.feature.screentest.ScreenTestRowMapper
import vn.npstudio.deviceinfo.feature.system.SystemRowMapper
import vn.npstudio.deviceinfo.testing.FakeAppConfigLocalDataSource
import vn.npstudio.deviceinfo.testing.FakeBatteryRepository
import vn.npstudio.deviceinfo.testing.FakeCpuRepository
import vn.npstudio.deviceinfo.testing.FakeDeviceInfoRepository
import vn.npstudio.deviceinfo.testing.FakeCameraRepository
import vn.npstudio.deviceinfo.testing.FakeThermalRepository
import vn.npstudio.deviceinfo.testing.FakeDisplayRepository
import vn.npstudio.deviceinfo.testing.FakeMemoryRepository
import vn.npstudio.deviceinfo.testing.FakeNetworkRepository
import vn.npstudio.deviceinfo.testing.FakeStorageRepository
import vn.npstudio.deviceinfo.testing.sampleStorageVolumes
import vn.npstudio.deviceinfo.feature.storage.StorageMapper
import vn.npstudio.deviceinfo.testing.sampleNetworkInfo
import vn.npstudio.deviceinfo.feature.network.NetworkRowMapper
import vn.npstudio.deviceinfo.testing.FakeSystemInfoRepository
import vn.npstudio.deviceinfo.testing.MainDispatcherRule
import vn.npstudio.deviceinfo.testing.sampleBatteryInfo
import vn.npstudio.deviceinfo.testing.sampleCpuInfo
import vn.npstudio.deviceinfo.testing.sampleDeviceInfo
import vn.npstudio.deviceinfo.testing.sampleCameras
import vn.npstudio.deviceinfo.testing.sampleThermalInfo
import vn.npstudio.deviceinfo.testing.sampleDisplayInfo
import vn.npstudio.deviceinfo.testing.sampleFrequencies
import vn.npstudio.deviceinfo.testing.sampleMemoryInfo
import vn.npstudio.deviceinfo.testing.sampleSystemInfo
import vn.npstudio.deviceinfo.testing.sampleWindowSnapshot
import vn.npstudio.deviceinfo.ui.list.reportRows
import java.time.ZoneId
import java.util.Locale

class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createViewModel(
        handle: SavedStateHandle = SavedStateHandle(),
        config: AppConfigRepositoryImpl = AppConfigRepositoryImpl(FakeAppConfigLocalDataSource()),
    ) =
        MainViewModel(
            handle,
            FakeDeviceInfoRepository(),
            FakeSystemInfoRepository(),
            FakeCpuRepository(),
            FakeBatteryRepository(),
            FakeDisplayRepository(),
            FakeCameraRepository(),
            FakeThermalRepository(),
            FakeMemoryRepository(),
            FakeNetworkRepository(),
            FakeStorageRepository(),
            ScreenTestResultRepositoryImpl(),
            config,
        )

    @Test
    fun selectedTab_restoresFromSavedState() {
        val handle = SavedStateHandle()
        createViewModel(handle).onTabSelected(MainTab.DISPLAY)

        assertEquals(MainTab.DISPLAY, createViewModel(handle).selectedTab.value)
    }

    @Test
    fun visibleTabs_followsTabPreferences() = runTest(mainDispatcherRule.dispatcher) {
        val config = AppConfigRepositoryImpl(FakeAppConfigLocalDataSource())
        config.saveTabs(TabPreferences(order = TabId.entries.reversed(), hidden = setOf(TabId.CPU)))
        val viewModel = createViewModel(config = config)

        viewModel.visibleTabs.test {
            assertEquals(
                listOf(
                    MainTab.SCREEN_TEST,
                    MainTab.DISPLAY,
                    MainTab.BATTERY,
                    MainTab.STORAGE,
                    MainTab.NETWORK,
                    MainTab.SYSTEM,
                    MainTab.DEVICE,
                ),
                awaitItem(),
            )
            config.saveTabs(TabPreferences())
            assertEquals(MainTab.entries, awaitItem())
        }
    }

    @Test
    fun resolveSelectedTab_keepsVisibleSelection() {
        val viewModel = createViewModel()
        viewModel.onTabSelected(MainTab.DISPLAY)

        assertEquals(MainTab.DISPLAY, viewModel.resolveSelectedTab(listOf(MainTab.CPU, MainTab.DISPLAY)))
        assertEquals(MainTab.DISPLAY, viewModel.selectedTab.value)
    }

    @Test
    fun resolveSelectedTab_fallsBackToFirstVisibleTab() {
        val viewModel = createViewModel()
        viewModel.onTabSelected(MainTab.DISPLAY)

        assertEquals(MainTab.BATTERY, viewModel.resolveSelectedTab(listOf(MainTab.BATTERY, MainTab.CPU)))
        assertEquals(MainTab.BATTERY, viewModel.selectedTab.value)
    }

    @Test
    fun onShareClicked_ignoresTabPreferences() = runTest(mainDispatcherRule.dispatcher) {
        val config = AppConfigRepositoryImpl(FakeAppConfigLocalDataSource())
        config.saveTabs(TabPreferences(order = TabId.entries.reversed(), hidden = setOf(TabId.CPU)))
        val viewModel = createViewModel(config = config)

        viewModel.effects.test {
            viewModel.onShareClicked(sampleWindowSnapshot)

            val sections = (awaitItem() as MainUiEffect.Share).sections
            assertEquals(MainTab.entries.map { it.titleRes }, sections.map { it.title })
        }
    }

    @Test
    fun onShareClicked_emitsAllSections() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = createViewModel()

        viewModel.effects.test {
            viewModel.onShareClicked(sampleWindowSnapshot)

            val expected = MainUiEffect.Share(
                listOf(
                    ReportSection(MainTab.DEVICE.titleRes, DeviceRowMapper.map(sampleDeviceInfo)),
                    ReportSection(
                        MainTab.SYSTEM.titleRes,
                        SystemRowMapper.sections(
                            sampleSystemInfo,
                            90_061_000L,
                            Locale.getDefault(),
                            ZoneId.systemDefault(),
                        ).reportRows(),
                    ),
                    ReportSection(MainTab.CPU.titleRes, CpuRowMapper.map(sampleCpuInfo, sampleFrequencies)),
                    ReportSection(MainTab.NETWORK.titleRes, NetworkRowMapper.map(sampleNetworkInfo)),
                    ReportSection(
                        MainTab.STORAGE.titleRes,
                        RamRowMapper.map(sampleMemoryInfo) + StorageMapper.map(sampleStorageVolumes),
                    ),
                    ReportSection(MainTab.BATTERY.titleRes, BatteryRowMapper.map(sampleBatteryInfo, TemperatureUnit.CELSIUS)),
                    ReportSection(MainTab.DISPLAY.titleRes, DisplayRowMapper.map(sampleDisplayInfo, sampleWindowSnapshot)),
                    ReportSection(MainTab.CAMERA.titleRes, CameraRowMapper.map(sampleCameras)),
                    ReportSection(MainTab.TEMPERATURE.titleRes, TemperatureRowMapper.map(sampleThermalInfo, TemperatureUnit.CELSIUS)),
                    ReportSection(MainTab.SCREEN_TEST.titleRes, ScreenTestRowMapper.map(null)),
                ),
            )
            assertEquals(expected, awaitItem())
        }
    }

    @Test
    fun onShareClicked_usesTemperatureUnit() = runTest(mainDispatcherRule.dispatcher) {
        val config = AppConfigRepositoryImpl(FakeAppConfigLocalDataSource())
        config.setTemperatureUnit(TemperatureUnit.FAHRENHEIT)
        val viewModel = createViewModel(config = config)

        viewModel.effects.test {
            viewModel.onShareClicked(sampleWindowSnapshot)

            val sections = (awaitItem() as MainUiEffect.Share).sections
            val battery = sections.single { it.title == MainTab.BATTERY.titleRes }
            assertEquals(BatteryRowMapper.map(sampleBatteryInfo, TemperatureUnit.FAHRENHEIT), battery.rows)
        }
    }
}
