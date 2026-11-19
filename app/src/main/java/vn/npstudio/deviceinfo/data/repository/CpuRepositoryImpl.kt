package vn.npstudio.deviceinfo.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import vn.npstudio.deviceinfo.data.PollingIntervals
import vn.npstudio.deviceinfo.data.source.CpuInfoDataSource
import vn.npstudio.deviceinfo.data.source.CpuPartNames
import vn.npstudio.deviceinfo.data.source.CpuSysFsParser
import vn.npstudio.deviceinfo.data.source.GpuDataSource
import vn.npstudio.deviceinfo.data.source.PlatformDataSource
import vn.npstudio.deviceinfo.data.source.SocCatalog
import vn.npstudio.deviceinfo.data.source.SysFsReader
import vn.npstudio.deviceinfo.domain.model.CpuCluster
import vn.npstudio.deviceinfo.domain.model.CpuCore
import vn.npstudio.deviceinfo.domain.model.CpuCoreFrequency
import vn.npstudio.deviceinfo.domain.model.CpuInfo
import vn.npstudio.deviceinfo.domain.model.GpuInfo
import vn.npstudio.deviceinfo.domain.repository.CpuRepository
import javax.inject.Inject

class CpuRepositoryImpl @Inject constructor(
    private val cpuInfoDataSource: CpuInfoDataSource,
    private val gpuDataSource: GpuDataSource,
    private val platformDataSource: PlatformDataSource,
    private val sysFsReader: SysFsReader,
    private val ioDispatcher: CoroutineDispatcher,
    private val pollingIntervals: PollingIntervals,
) : CpuRepository {

    override suspend fun getCpuInfo(): CpuInfo = withContext(ioDispatcher) {
        val cpuinfo = sysFsReader.read(CpuSysFsParser.CPUINFO_PATH)
        val parts = CpuSysFsParser.parseCoreParts(cpuinfo)
        val cores = coreIds().map { id ->
            CpuCore(
                id = id,
                minFreqKhz = CpuSysFsParser.parseKhz(sysFsReader.read(CpuSysFsParser.minFreqPath(id))),
                maxFreqKhz = CpuSysFsParser.parseKhz(sysFsReader.read(CpuSysFsParser.maxFreqPath(id))),
                coreName = parts[id]?.let { (implementer, part) -> CpuPartNames.name(implementer, part) },
            )
        }
        val cpuHardware = CpuSysFsParser.parseHardware(cpuinfo)
        val socModel = cpuInfoDataSource.socModel()
        CpuInfo(
            socManufacturer = cpuInfoDataSource.socManufacturer(),
            socModel = socModel ?: cpuHardware ?: cpuInfoDataSource.hardware(),
            soc = SocCatalog.find(
                listOf(
                    socModel,
                    cpuHardware,
                    platformDataSource.systemProperties()[KEY_BOARD_PLATFORM],
                    cpuInfoDataSource.board(),
                    cpuInfoDataSource.hardware(),
                ),
            ),
            processorName = CpuSysFsParser.parseProcessorName(cpuinfo),
            kernelArchitecture = cpuInfoDataSource.kernelArchitecture(),
            is64Bit = cpuInfoDataSource.is64Bit(),
            cpuHardware = cpuHardware,
            supportedAbis = cpuInfoDataSource.supportedAbis(),
            cores = cores,
            clusters = clusters(cores),
            governors = cores.mapNotNull { sysFsReader.read(CpuSysFsParser.governorPath(it.id)) }.distinct(),
            thermalStatus = cpuInfoDataSource.thermalStatus(),
            thermalHeadroom = cpuInfoDataSource.thermalHeadroom(),
            procCpuInfo = cpuinfo,
            gpu = gpuInfo(),
        )
    }

    override fun observeFrequencies(): Flow<List<CpuCoreFrequency>> = flow {
        val ids = coreIds()
        var firstPoll = true
        while (true) {
            val frequencies = ids.map { CpuCoreFrequency(it, readCurrentKhz(it)) }
            if (firstPoll && frequencies.all { it.currentKhz == null }) {
                emit(emptyList())
                return@flow
            }
            firstPoll = false
            emit(frequencies)
            delay(pollingIntervals.cpuFrequencyMillis)
        }
    }.flowOn(ioDispatcher)

    private fun gpuInfo(): GpuInfo {
        val gl = gpuDataSource.glStrings()
        val maxKhz = sysFsReader.read(CpuSysFsParser.KGSL_MAX_CLOCK_HZ_PATH)?.toLongOrNull()?.div(1_000)
            ?: sysFsReader.read(CpuSysFsParser.GPUSYSFS_MAX_CLOCK_MHZ_PATH)?.toLongOrNull()?.times(1_000)
        return GpuInfo(
            renderer = gl?.renderer,
            vendor = gl?.vendor,
            glVersion = gl?.version,
            glEsVersion = gpuDataSource.glEsVersion(),
            glExtensions = gl?.extensions.orEmpty(),
            vulkanVersion = gpuDataSource.vulkanVersion()?.let(CpuSysFsParser::vulkanVersion),
            chip = sysFsReader.read(CpuSysFsParser.KGSL_MODEL_PATH)
                ?: sysFsReader.read(CpuSysFsParser.GPUSYSFS_MODEL_PATH),
            maxFreqKhz = maxKhz?.takeIf { it > 0 },
        )
    }

    /** `possible` also lists offline cores; fall back to the runtime count. */
    private fun coreIds(): List<Int> =
        CpuSysFsParser.parseCpuList(sysFsReader.read(CpuSysFsParser.POSSIBLE_PATH))
            .ifEmpty { (0 until cpuInfoDataSource.availableProcessors()).toList() }

    private fun readCurrentKhz(core: Int): Long? {
        if (sysFsReader.read(CpuSysFsParser.onlinePath(core)) == "0") return null
        return CpuSysFsParser.parseKhz(sysFsReader.read(CpuSysFsParser.curFreqPath(core)))
    }

    private fun clusters(cores: List<CpuCore>): List<CpuCluster> = cores
        .filter { it.maxFreqKhz != null }
        .groupBy { it.maxFreqKhz!! }
        .map { (maxKhz, group) ->
            CpuCluster(
                coreCount = group.size,
                maxFreqKhz = maxKhz,
                minFreqKhz = group.mapNotNull { it.minFreqKhz }.minOrNull(),
                coreName = group.mapNotNull { it.coreName }.distinct().joinToString(" / ").ifEmpty { null },
            )
        }
        .sortedBy { it.maxFreqKhz }

    private companion object {
        const val KEY_BOARD_PLATFORM = "ro.board.platform"
    }
}
