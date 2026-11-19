package vn.npstudio.deviceinfo.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import vn.npstudio.deviceinfo.data.repository.AppCacheRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.AppConfigRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.BatteryRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.CpuRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.DeviceInfoRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.CameraRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.ThermalRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.DisplayRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.MemoryRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.StorageRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.NetworkRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.ScreenTestResultRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.SystemInfoRepositoryImpl
import vn.npstudio.deviceinfo.domain.repository.AppCacheRepository
import vn.npstudio.deviceinfo.domain.repository.AppConfigRepository
import vn.npstudio.deviceinfo.domain.repository.BatteryRepository
import vn.npstudio.deviceinfo.domain.repository.CpuRepository
import vn.npstudio.deviceinfo.domain.repository.DeviceInfoRepository
import vn.npstudio.deviceinfo.domain.repository.CameraRepository
import vn.npstudio.deviceinfo.domain.repository.ThermalRepository
import vn.npstudio.deviceinfo.domain.repository.DisplayRepository
import vn.npstudio.deviceinfo.domain.repository.MemoryRepository
import vn.npstudio.deviceinfo.domain.repository.StorageRepository
import vn.npstudio.deviceinfo.domain.repository.NetworkRepository
import vn.npstudio.deviceinfo.domain.repository.ScreenTestResultRepository
import vn.npstudio.deviceinfo.domain.repository.SystemInfoRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindDeviceInfoRepository(impl: DeviceInfoRepositoryImpl): DeviceInfoRepository

    @Binds
    abstract fun bindSystemInfoRepository(impl: SystemInfoRepositoryImpl): SystemInfoRepository

    @Binds
    abstract fun bindDisplayRepository(impl: DisplayRepositoryImpl): DisplayRepository

    @Binds
    abstract fun bindCameraRepository(impl: CameraRepositoryImpl): CameraRepository

    @Binds
    abstract fun bindThermalRepository(impl: ThermalRepositoryImpl): ThermalRepository

    @Binds
    abstract fun bindCpuRepository(impl: CpuRepositoryImpl): CpuRepository

    @Binds
    abstract fun bindBatteryRepository(impl: BatteryRepositoryImpl): BatteryRepository

    @Binds
    abstract fun bindNetworkRepository(impl: NetworkRepositoryImpl): NetworkRepository

    @Binds
    abstract fun bindMemoryRepository(impl: MemoryRepositoryImpl): MemoryRepository

    @Binds
    abstract fun bindStorageRepository(impl: StorageRepositoryImpl): StorageRepository


    @Binds
    abstract fun bindScreenTestResultRepository(impl: ScreenTestResultRepositoryImpl): ScreenTestResultRepository

    @Binds
    abstract fun bindAppConfigRepository(impl: AppConfigRepositoryImpl): AppConfigRepository

    @Binds
    abstract fun bindAppCacheRepository(impl: AppCacheRepositoryImpl): AppCacheRepository
}
