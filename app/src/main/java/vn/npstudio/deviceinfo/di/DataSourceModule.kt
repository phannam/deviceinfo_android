package vn.npstudio.deviceinfo.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import vn.npstudio.deviceinfo.data.source.AppConfigLocalDataSource
import vn.npstudio.deviceinfo.data.source.AppConfigLocalDataSourceImpl
import vn.npstudio.deviceinfo.data.source.BatteryDataSource
import vn.npstudio.deviceinfo.data.source.BatteryDataSourceImpl
import vn.npstudio.deviceinfo.data.source.BuildInfoDataSource
import vn.npstudio.deviceinfo.data.source.BuildInfoDataSourceImpl
import vn.npstudio.deviceinfo.data.source.CpuInfoDataSource
import vn.npstudio.deviceinfo.data.source.CpuInfoDataSourceImpl
import vn.npstudio.deviceinfo.data.source.DeviceIdentifierDataSource
import vn.npstudio.deviceinfo.data.source.DeviceIdentifierDataSourceImpl
import vn.npstudio.deviceinfo.data.source.CameraDataSource
import vn.npstudio.deviceinfo.data.source.CameraDataSourceImpl
import vn.npstudio.deviceinfo.data.source.ThermalDataSource
import vn.npstudio.deviceinfo.data.source.ThermalDataSourceImpl
import vn.npstudio.deviceinfo.data.source.DisplayDataSource
import vn.npstudio.deviceinfo.data.source.DisplayDataSourceImpl
import vn.npstudio.deviceinfo.data.source.FeatureDataSource
import vn.npstudio.deviceinfo.data.source.FeatureDataSourceImpl
import vn.npstudio.deviceinfo.data.source.GpuDataSource
import vn.npstudio.deviceinfo.data.source.GpuDataSourceImpl
import vn.npstudio.deviceinfo.data.source.MediaDataSource
import vn.npstudio.deviceinfo.data.source.MediaDataSourceImpl
import vn.npstudio.deviceinfo.data.source.MemoryDataSource
import vn.npstudio.deviceinfo.data.source.MemoryDataSourceImpl
import vn.npstudio.deviceinfo.data.source.StorageVolumeDataSource
import vn.npstudio.deviceinfo.data.source.DocumentTreeDataSource
import vn.npstudio.deviceinfo.data.source.DocumentTreeDataSourceImpl
import vn.npstudio.deviceinfo.data.source.FileContentDataSource
import vn.npstudio.deviceinfo.data.source.FileContentDataSourceImpl
import vn.npstudio.deviceinfo.data.source.AppCacheDataSource
import vn.npstudio.deviceinfo.data.source.AppCacheDataSourceImpl
import vn.npstudio.deviceinfo.data.source.AllFilesDataSource
import vn.npstudio.deviceinfo.data.source.AllFilesDataSourceImpl
import vn.npstudio.deviceinfo.data.source.FileDeleteDataSource
import vn.npstudio.deviceinfo.data.source.FileDeleteDataSourceImpl
import vn.npstudio.deviceinfo.data.source.MediaStoreFileDataSource
import vn.npstudio.deviceinfo.data.source.MediaStoreFileDataSourceImpl
import vn.npstudio.deviceinfo.data.source.StorageVolumeDataSourceImpl
import vn.npstudio.deviceinfo.data.source.NetworkDataSource
import vn.npstudio.deviceinfo.data.source.NetworkDataSourceImpl
import vn.npstudio.deviceinfo.data.source.PlatformDataSource
import vn.npstudio.deviceinfo.data.source.PlatformDataSourceImpl
import vn.npstudio.deviceinfo.data.source.RuntimeDataSource
import vn.npstudio.deviceinfo.data.source.RuntimeDataSourceImpl
import vn.npstudio.deviceinfo.data.source.SysFsReader
import vn.npstudio.deviceinfo.data.source.SysFsReaderImpl
import vn.npstudio.deviceinfo.data.source.TelephonyDataSource
import vn.npstudio.deviceinfo.data.source.TelephonyDataSourceImpl

@Module
@InstallIn(SingletonComponent::class)
abstract class DataSourceModule {

    @Binds
    abstract fun bindBuildInfoDataSource(impl: BuildInfoDataSourceImpl): BuildInfoDataSource

    @Binds
    abstract fun bindDisplayDataSource(impl: DisplayDataSourceImpl): DisplayDataSource

    @Binds
    abstract fun bindCameraDataSource(impl: CameraDataSourceImpl): CameraDataSource

    @Binds
    abstract fun bindThermalDataSource(impl: ThermalDataSourceImpl): ThermalDataSource

    @Binds
    abstract fun bindCpuInfoDataSource(impl: CpuInfoDataSourceImpl): CpuInfoDataSource

    @Binds
    abstract fun bindSysFsReader(impl: SysFsReaderImpl): SysFsReader

    @Binds
    abstract fun bindBatteryDataSource(impl: BatteryDataSourceImpl): BatteryDataSource

    @Binds
    abstract fun bindMemoryDataSource(impl: MemoryDataSourceImpl): MemoryDataSource

    @Binds
    abstract fun bindStorageVolumeDataSource(impl: StorageVolumeDataSourceImpl): StorageVolumeDataSource

    @Binds
    abstract fun bindMediaStoreFileDataSource(impl: MediaStoreFileDataSourceImpl): MediaStoreFileDataSource

    @Binds
    abstract fun bindDocumentTreeDataSource(impl: DocumentTreeDataSourceImpl): DocumentTreeDataSource

    @Binds
    abstract fun bindFileContentDataSource(impl: FileContentDataSourceImpl): FileContentDataSource

    @Binds
    abstract fun bindFileDeleteDataSource(impl: FileDeleteDataSourceImpl): FileDeleteDataSource

    @Binds
    abstract fun bindAllFilesDataSource(impl: AllFilesDataSourceImpl): AllFilesDataSource

    @Binds
    abstract fun bindAppCacheDataSource(impl: AppCacheDataSourceImpl): AppCacheDataSource

    @Binds
    abstract fun bindDeviceIdentifierDataSource(impl: DeviceIdentifierDataSourceImpl): DeviceIdentifierDataSource

    @Binds
    abstract fun bindTelephonyDataSource(impl: TelephonyDataSourceImpl): TelephonyDataSource

    @Binds
    abstract fun bindFeatureDataSource(impl: FeatureDataSourceImpl): FeatureDataSource

    @Binds
    abstract fun bindMediaDataSource(impl: MediaDataSourceImpl): MediaDataSource

    @Binds
    abstract fun bindGpuDataSource(impl: GpuDataSourceImpl): GpuDataSource

    @Binds
    abstract fun bindNetworkDataSource(impl: NetworkDataSourceImpl): NetworkDataSource

    @Binds
    abstract fun bindPlatformDataSource(impl: PlatformDataSourceImpl): PlatformDataSource

    @Binds
    abstract fun bindRuntimeDataSource(impl: RuntimeDataSourceImpl): RuntimeDataSource

    @Binds
    abstract fun bindAppConfigLocalDataSource(impl: AppConfigLocalDataSourceImpl): AppConfigLocalDataSource
}
