package vn.npstudio.deviceinfo.domain.model

/** CPU tab data. Null fields mean the platform did not report a usable value. */
data class CpuInfo(
    val socManufacturer: String?,
    val socModel: String?,
    /** Marketing name and specs from the built-in catalog; null when the chip is not listed. */
    val soc: SocSpec?,
    /** `Processor` or `model name` line of `/proc/cpuinfo`, for example `AArch64 Processor rev 1 (aarch64)`. */
    val processorName: String?,
    /** Kernel architecture such as `aarch64`. */
    val kernelArchitecture: String?,
    val is64Bit: Boolean,
    /** `Hardware` line of `/proc/cpuinfo`. */
    val cpuHardware: String?,
    val supportedAbis: List<String>,
    val cores: List<CpuCore>,
    /** Cores grouped by max frequency, sorted by frequency ascending. */
    val clusters: List<CpuCluster>,
    val governors: List<String>,
    val thermalStatus: ThermalStatus?,
    /** 0.0 means no throttling expected, 1.0 means severe throttling. */
    val thermalHeadroom: Float?,
    /** Raw `/proc/cpuinfo`. */
    val procCpuInfo: String?,
    val gpu: GpuInfo,
)

/** [processNm] is the manufacturing node, for example 10 for a 10 nm chip. */
data class SocSpec(
    val name: String,
    val cpuName: String? = null,
    val processNm: Int? = null,
)

/** [coreName] is decoded from the `CPU implementer` / `CPU part` of `/proc/cpuinfo`, for example `Cortex-A55`. */
data class CpuCore(
    val id: Int,
    val minFreqKhz: Long?,
    val maxFreqKhz: Long?,
    val coreName: String? = null,
)

data class CpuCluster(
    val coreCount: Int,
    val maxFreqKhz: Long,
    val minFreqKhz: Long? = null,
    val coreName: String? = null,
)

/** [currentKhz] is null when the core is offline or its frequency is unreadable. */
data class CpuCoreFrequency(
    val coreId: Int,
    val currentKhz: Long?,
)

/** GPU values from OpenGL ES, the Vulkan feature flag, and vendor sysfs files. */
data class GpuInfo(
    val renderer: String? = null,
    val vendor: String? = null,
    /** Driver string from `GL_VERSION`. */
    val glVersion: String? = null,
    /** Highest OpenGL ES version the device declares, for example `3.2`. */
    val glEsVersion: String? = null,
    val glExtensions: List<String> = emptyList(),
    val vulkanVersion: String? = null,
    /** Vendor chip name such as `Adreno540v2`. */
    val chip: String? = null,
    val maxFreqKhz: Long? = null,
)
