package vn.npstudio.deviceinfo.data.repository

import app.cash.turbine.test
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import vn.npstudio.deviceinfo.data.PollingIntervals
import vn.npstudio.deviceinfo.data.source.ThermalDataSource
import vn.npstudio.deviceinfo.domain.model.ThermalInfo
import vn.npstudio.deviceinfo.domain.model.ThermalStatus
import vn.npstudio.deviceinfo.domain.model.ThermalZone
import vn.npstudio.deviceinfo.testing.FakeCpuInfoDataSource

class ThermalRepositoryImplTest {

    private class FakeThermalDataSource(var zones: List<ThermalZone>) : ThermalDataSource {
        var reads = 0
            private set

        override fun readZones(): List<ThermalZone> {
            reads++
            return zones
        }

        override fun batteryTemperatureTenths(): Int = 333
    }

    @Test
    fun observe_pollsAndSkipsUnchangedReadings() = runTest {
        val zone = ThermalZone(0, "cpu-0-0", 40.0)
        val dataSource = FakeThermalDataSource(listOf(zone))
        val repository = ThermalRepositoryImpl(
            dataSource,
            FakeCpuInfoDataSource(),
            StandardTestDispatcher(testScheduler),
            PollingIntervals(thermalMillis = 2_000L),
        )

        repository.observe().test {
            assertEquals(ThermalInfo(listOf(zone), ThermalStatus.NONE, null, 33.3), awaitItem())

            testScheduler.advanceTimeBy(2_001L)
            expectNoEvents()
            assertEquals(2, dataSource.reads)

            dataSource.zones = listOf(zone.copy(celsius = 41.0))
            assertEquals(41.0, awaitItem().zones.single().celsius, 0.0)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
