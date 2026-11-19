package vn.npstudio.deviceinfo.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import vn.npstudio.deviceinfo.BuildConfig
import vn.npstudio.deviceinfo.data.repository.AllFilesScanRepositoryImpl
import vn.npstudio.deviceinfo.data.repository.StorageScanRepositoryImpl
import vn.npstudio.deviceinfo.domain.repository.StorageScanRepository
import javax.inject.Provider
import javax.inject.Singleton

/** Picks the storage scanner by `BuildConfig.ALL_FILES_ACCESS`; the other one is never created. */
@Module
@InstallIn(SingletonComponent::class)
object StorageScanModule {

    @Provides
    @Singleton
    fun provideStorageScanRepository(
        mediaStoreAndFolders: Provider<StorageScanRepositoryImpl>,
        allFiles: Provider<AllFilesScanRepositoryImpl>,
    ): StorageScanRepository = if (BuildConfig.ALL_FILES_ACCESS) allFiles.get() else mediaStoreAndFolders.get()
}
