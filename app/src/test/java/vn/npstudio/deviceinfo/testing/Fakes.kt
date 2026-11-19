package vn.npstudio.deviceinfo.testing

import vn.npstudio.deviceinfo.data.source.AllFilesDataSource
import vn.npstudio.deviceinfo.data.source.FileDeleteDataSource
import vn.npstudio.deviceinfo.domain.model.DeleteResult
import vn.npstudio.deviceinfo.domain.model.DeleteTarget

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import vn.npstudio.deviceinfo.data.source.AppConfigLocalDataSource
import vn.npstudio.deviceinfo.data.source.BatteryBroadcast
import vn.npstudio.deviceinfo.data.source.BatteryDataSource
import vn.npstudio.deviceinfo.data.source.BatteryExtras
import vn.npstudio.deviceinfo.data.source.BatteryProperties
import vn.npstudio.deviceinfo.data.source.CpuInfoDataSource
import vn.npstudio.deviceinfo.data.source.GlStrings
import vn.npstudio.deviceinfo.data.source.GpuDataSource
import vn.npstudio.deviceinfo.data.source.MemoryDataSource
import vn.npstudio.deviceinfo.data.source.PlatformDataSource
import vn.npstudio.deviceinfo.data.source.SysFsReader
import vn.npstudio.deviceinfo.domain.model.BatteryHealth
import vn.npstudio.deviceinfo.domain.model.BatteryInfo
import vn.npstudio.deviceinfo.domain.model.BatteryStatus
import vn.npstudio.deviceinfo.domain.model.CameraCapability
import vn.npstudio.deviceinfo.domain.model.CameraControls
import vn.npstudio.deviceinfo.domain.model.CameraHardwareLevel
import vn.npstudio.deviceinfo.domain.model.CameraInfo
import vn.npstudio.deviceinfo.domain.model.CameraOptics
import vn.npstudio.deviceinfo.domain.model.CameraOutput
import vn.npstudio.deviceinfo.domain.model.CameraRational
import vn.npstudio.deviceinfo.domain.model.CameraSize
import vn.npstudio.deviceinfo.domain.model.FloatSpan
import vn.npstudio.deviceinfo.domain.model.IntSpan
import vn.npstudio.deviceinfo.domain.model.LensFacing
import vn.npstudio.deviceinfo.domain.model.LongSpan
import vn.npstudio.deviceinfo.domain.model.CpuCluster
import vn.npstudio.deviceinfo.domain.model.CpuCore
import vn.npstudio.deviceinfo.domain.model.CpuCoreFrequency
import vn.npstudio.deviceinfo.domain.model.CpuInfo
import vn.npstudio.deviceinfo.domain.model.GpuInfo
import vn.npstudio.deviceinfo.domain.model.AndroidBuild
import vn.npstudio.deviceinfo.domain.model.CodecInfo
import vn.npstudio.deviceinfo.domain.model.CodecKind
import vn.npstudio.deviceinfo.domain.model.DeviceHardware
import vn.npstudio.deviceinfo.domain.model.DeviceIdentifiers
import vn.npstudio.deviceinfo.domain.model.DeviceInfo
import vn.npstudio.deviceinfo.domain.model.DisplayInfo
import vn.npstudio.deviceinfo.domain.model.GuardedValue
import vn.npstudio.deviceinfo.domain.model.HardwareFeature
import vn.npstudio.deviceinfo.domain.model.HdrType
import vn.npstudio.deviceinfo.domain.model.MemoryInfo
import vn.npstudio.deviceinfo.domain.model.PhoneType
import vn.npstudio.deviceinfo.domain.model.PowerSource
import vn.npstudio.deviceinfo.domain.model.RegionInfo
import vn.npstudio.deviceinfo.domain.model.RuntimeInfo
import vn.npstudio.deviceinfo.domain.model.SelinuxMode
import vn.npstudio.deviceinfo.domain.model.SocSpec
import vn.npstudio.deviceinfo.domain.model.SystemInfo
import vn.npstudio.deviceinfo.domain.model.SystemSecurity
import vn.npstudio.deviceinfo.domain.model.TelephonyInfo
import vn.npstudio.deviceinfo.domain.model.ThermalInfo
import vn.npstudio.deviceinfo.domain.model.ThermalStatus
import vn.npstudio.deviceinfo.domain.model.ThermalZone
import vn.npstudio.deviceinfo.domain.model.VendorDetails
import vn.npstudio.deviceinfo.domain.model.WindowSnapshot
import vn.npstudio.deviceinfo.domain.repository.BatteryRepository
import vn.npstudio.deviceinfo.domain.repository.CameraRepository
import vn.npstudio.deviceinfo.domain.repository.ThermalRepository
import vn.npstudio.deviceinfo.domain.repository.CpuRepository
import vn.npstudio.deviceinfo.domain.repository.DeviceInfoRepository
import vn.npstudio.deviceinfo.domain.repository.DisplayRepository
import vn.npstudio.deviceinfo.domain.repository.MemoryRepository
import vn.npstudio.deviceinfo.domain.repository.NetworkRepository
import vn.npstudio.deviceinfo.domain.repository.StorageRepository
import vn.npstudio.deviceinfo.domain.model.StorageType
import vn.npstudio.deviceinfo.domain.model.StorageVolume
import vn.npstudio.deviceinfo.data.source.DocumentTreeDataSource
import vn.npstudio.deviceinfo.data.source.FileContentDataSource
import vn.npstudio.deviceinfo.data.source.MediaStoreFileDataSource
import vn.npstudio.deviceinfo.data.source.TreeWalk
import vn.npstudio.deviceinfo.data.source.ApkStatusResolver
import vn.npstudio.deviceinfo.domain.model.ApkDetails
import vn.npstudio.deviceinfo.domain.model.FileCategory
import vn.npstudio.deviceinfo.domain.model.FileSource
import vn.npstudio.deviceinfo.domain.model.MediaAccess
import vn.npstudio.deviceinfo.domain.model.ScannedFile
import vn.npstudio.deviceinfo.domain.model.ConnectionInfo
import vn.npstudio.deviceinfo.domain.model.LinkDetails
import vn.npstudio.deviceinfo.domain.model.MobileDetails
import vn.npstudio.deviceinfo.domain.model.NetworkInfo
import vn.npstudio.deviceinfo.domain.model.NetworkTransport
import vn.npstudio.deviceinfo.domain.model.SimCard
import vn.npstudio.deviceinfo.domain.model.TrafficSnapshot
import vn.npstudio.deviceinfo.domain.model.WifiDetails
import vn.npstudio.deviceinfo.domain.model.WifiFeature
import vn.npstudio.deviceinfo.domain.model.WifiStandard
import vn.npstudio.deviceinfo.domain.repository.SystemInfoRepository

val sampleDeviceInfo = DeviceInfo(
    deviceName = "Galaxy Note8",
    hardware = DeviceHardware(
        manufacturer = "samsung",
        brand = "samsung",
        model = "SM-N950U1",
        device = "greatqlte",
        product = "greatqlteue",
        board = "msm8998",
        hardware = "qcom",
    ),
    vendor = VendorDetails(
        bootloaderLocked = true,
        productCode = "SM-N950UZKAXAA",
        serialNumber = "R28J9470XTT",
        salesCode = "XAA",
        country = "USA",
        countryIso = "US",
        warrantyBit = 0,
    ),
    identifiers = DeviceIdentifiers(
        androidId = "9774d56d682e549c",
        gsfId = "3A1B2C3D4E5F6071",
        advertisingId = null,
        hardwareSerial = GuardedValue.Restricted,
        fingerprint = "samsung/greatqlteue/greatqlte:9/PPR1/N950U1:user/release-keys",
        imei = GuardedValue.NeedsPermission("android.permission.READ_PHONE_STATE"),
        simSerial = GuardedValue.Restricted,
        subscriberId = GuardedValue.Unavailable,
        wifiMac = GuardedValue.Available("ac:5f:3e:00:11:22"),
        bluetoothMac = GuardedValue.Restricted,
        usbDebugging = true,
        developerOptions = true,
    ),
    telephony = TelephonyInfo(
        phoneType = PhoneType.GSM,
        simSlots = 2,
        simOperator = "Viettel",
        networkOperator = "Viettel",
        networkType = GuardedValue.NeedsPermission("android.permission.READ_PHONE_STATE"),
    ),
    features = mapOf(HardwareFeature.NFC to true, HardwareFeature.UWB to false),
    codecs = listOf(
        CodecInfo("c2.android.avc.decoder", CodecKind.VIDEO, listOf("video/avc"), false, false),
        CodecInfo("c2.qti.avc.encoder", CodecKind.VIDEO, listOf("video/avc"), true, true),
        CodecInfo("c2.android.aac.decoder", CodecKind.AUDIO, listOf("audio/mp4a-latm"), false, null),
    ),
)

val sampleDisplayInfo = DisplayInfo(
    name = "Built-in Screen",
    widthPx = 1440,
    heightPx = 2960,
    densityDpi = 560,
    density = 3.5f,
    xdpi = 521.0f,
    ydpi = 520.5f,
    fontScale = 1.0f,
    smallestWidthDp = 411,
    refreshRateHz = 60.000004f,
    supportedRefreshRatesHz = listOf(60.000004f),
    hdrTypes = listOf(HdrType.HDR10),
    wideColorGamut = true,
    hdrMaxLuminanceNits = 540f,
    adaptiveBrightness = true,
    screenTimeoutMillis = 300_000L,
)

val sampleWindowSnapshot = WindowSnapshot(widthPx = 1440, heightPx = 2960, hasCutout = false)

class FakeDeviceInfoRepository(
    var info: DeviceInfo = sampleDeviceInfo,
    var phonePermissionGranted: Boolean = false,
) : DeviceInfoRepository {
    var loadCount = 0
        private set

    override suspend fun getDeviceInfo(): DeviceInfo {
        loadCount++
        return info
    }

    override fun isPhonePermissionGranted(): Boolean = phonePermissionGranted
}

val sampleSystemInfo = SystemInfo(
    build = AndroidBuild(
        release = "9",
        apiLevel = 28,
        securityPatch = "2021-03-01",
        displayId = "PPR1.180610.011",
        buildId = "PPR1.180610.011",
        buildTimeMillis = 1_614_556_800_000L,
        type = "user",
        tags = "release-keys",
        bootloader = "N950U1UES9DUC1",
        baseband = "N950U1UES9DUC1",
    ),
    security = SystemSecurity(
        rooted = false,
        selinux = SelinuxMode.ENFORCING,
        systemAsRoot = false,
        seamlessUpdates = false,
        dynamicPartitions = false,
        treble = true,
        vndkVersion = "28",
    ),
    systemFeatures = listOf("android.hardware.nfc", "android.software.webview"),
    runtime = RuntimeInfo(
        kernelArchitecture = "aarch64",
        kernelVersion = "4.4.153",
        javaRuntime = "Android Runtime 0.9",
        javaVm = "Dalvik 2.1.0",
        vmHeapMaxBytes = 536_870_912L,
        securityProvider = "AndroidOpenSSL 1.0",
        playServicesVersion = "24.20.13",
        playSystemUpdate = null,
    ),
    region = RegionInfo(languageTag = "vi-VN", timeZoneId = "Asia/Ho_Chi_Minh", bootCount = 42),
    drm = null,
)

class FakeSystemInfoRepository(
    var info: SystemInfo = sampleSystemInfo,
    val uptime: Flow<Long> = flowOf(90_061_000L),
) : SystemInfoRepository {
    override suspend fun getSystemInfo(): SystemInfo = info
    override fun observeUptime(): Flow<Long> = uptime
}

val sampleCameraInfo = CameraInfo(
    id = "0",
    facing = LensFacing.BACK,
    hardwareLevel = CameraHardwareLevel.FULL,
    flashAvailable = true,
    capabilities = setOf(CameraCapability.BACKWARD_COMPATIBLE, CameraCapability.MANUAL_SENSOR, CameraCapability.RAW),
    physicalCameraIds = emptyList(),
    optics = CameraOptics(
        focalLengthsMm = listOf(4.3f),
        apertures = listOf(1.7f),
        filterDensities = listOf(0f),
        opticalStabilization = listOf("Off", "On"),
        focusDistanceCalibration = "Calibrated",
        minFocusDistanceDiopters = 10f,
        hyperfocalDistanceDiopters = 0.5f,
        sensorWidthMm = 5.64f,
        sensorHeightMm = 4.23f,
        pixelArraySize = CameraSize(4032, 3024),
        colorFilterArrangement = "RGGB",
        isoRange = IntSpan(50, 3200),
        exposureTimeRangeNs = LongSpan(10_000L, 2_000_000_000L),
        timestampSource = "Realtime",
        orientationDegrees = 90,
    ),
    controls = CameraControls(
        aeModes = listOf("Off", "On", "On auto flash"),
        targetFpsRanges = listOf(IntSpan(15, 30), IntSpan(30, 30)),
        compensationRange = IntSpan(-12, 12),
        compensationStep = CameraRational(1, 6),
        afModes = listOf("Off", "Auto", "Continuous picture"),
        awbModes = listOf("Off", "Auto"),
        antibandingModes = listOf("Auto"),
        maxAeRegions = 1,
        maxAfRegions = 1,
        maxAwbRegions = 0,
        effects = listOf("Off"),
        sceneModes = emptyList(),
        videoStabilizationModes = listOf("Off"),
        aberrationModes = listOf("Fast"),
        edgeModes = listOf("Off", "Fast"),
        hotPixelModes = listOf("Fast"),
        noiseReductionModes = listOf("Off", "Fast"),
        faceDetectModes = listOf("Off", "Simple"),
        maxFaceCount = 10,
        testPatternModes = listOf("Off"),
    ),
    output = CameraOutput(
        jpegSizes = listOf(CameraSize(4032, 3024), CameraSize(1920, 1080)),
        videoSizes = listOf(CameraSize(3840, 2160), CameraSize(1920, 1080)),
        thumbnailSizes = listOf(CameraSize(320, 240)),
        maxOutputStreamsProc = 3,
        maxOutputStreamsStalling = 1,
        maxOutputStreamsRaw = 1,
        partialResultCount = 1,
        maxDigitalZoom = 8f,
        zoomRatioRange = FloatSpan(1f, 8f),
        croppingType = "Center only",
    ),
)

val sampleFrontCameraInfo = sampleCameraInfo.copy(
    id = "1",
    facing = LensFacing.FRONT,
    hardwareLevel = CameraHardwareLevel.LIMITED,
    flashAvailable = false,
    capabilities = setOf(CameraCapability.BACKWARD_COMPATIBLE),
    optics = sampleCameraInfo.optics.copy(focalLengthsMm = listOf(2.6f), apertures = listOf(2.2f), minFocusDistanceDiopters = 0f),
    output = sampleCameraInfo.output.copy(jpegSizes = listOf(CameraSize(3264, 2448))),
)

val sampleCameras = listOf(sampleCameraInfo, sampleFrontCameraInfo)

class FakeCameraRepository(var cameras: List<CameraInfo> = sampleCameras) : CameraRepository {
    var loadCount = 0
        private set

    override suspend fun getCameras(): List<CameraInfo> {
        loadCount++
        return cameras
    }
}

class FakeDisplayRepository(var info: DisplayInfo = sampleDisplayInfo) : DisplayRepository {
    var loadCount = 0
        private set

    override suspend fun getDisplayInfo(): DisplayInfo {
        loadCount++
        return info
    }
}

val sampleCpuInfo = CpuInfo(
    socManufacturer = null,
    socModel = "Qualcomm Technologies, Inc MSM8998",
    soc = SocSpec("Qualcomm Snapdragon 835", "Kryo 280", 10),
    processorName = "AArch64 Processor rev 1 (aarch64)",
    kernelArchitecture = "aarch64",
    is64Bit = true,
    cpuHardware = "Qualcomm Technologies, Inc MSM8998",
    supportedAbis = listOf("arm64-v8a", "armeabi-v7a", "armeabi"),
    cores = (0..7).map { id ->
        if (id < 4) CpuCore(id, 300_000L, 1_900_800L) else CpuCore(id, 300_000L, 2_361_600L)
    },
    clusters = listOf(CpuCluster(4, 1_900_800L, 300_000L), CpuCluster(4, 2_361_600L, 300_000L)),
    governors = listOf("schedutil"),
    thermalStatus = null,
    thermalHeadroom = null,
    procCpuInfo = "processor\t: 0\nHardware\t: Qualcomm Technologies, Inc MSM8998",
    gpu = GpuInfo(
        renderer = "Adreno (TM) 540",
        vendor = "Qualcomm",
        glVersion = "OpenGL ES 3.2 V@415.0",
        glEsVersion = "3.2",
        glExtensions = listOf("GL_EXT_debug_marker", "GL_OES_EGL_image"),
        vulkanVersion = "1.1.0",
    ),
)

val sampleFrequencies = (0..7).map { CpuCoreFrequency(it, if (it == 7) null else 1_100_400L) }

class FakeCpuRepository(
    var info: CpuInfo = sampleCpuInfo,
    val frequencies: Flow<List<CpuCoreFrequency>> = flowOf(sampleFrequencies),
) : CpuRepository {
    override suspend fun getCpuInfo(): CpuInfo = info
    override fun observeFrequencies(): Flow<List<CpuCoreFrequency>> = frequencies
}

/** In-memory `/proc` and `/sys`; missing paths read as null like the real reader. */
class FakeSysFsReader(val files: MutableMap<String, String> = mutableMapOf()) : SysFsReader {
    override fun read(path: String): String? = files[path]?.trim()?.ifEmpty { null }
}

class FakeCpuInfoDataSource(
    var socManufacturer: String? = null,
    var socModel: String? = null,
    var hardware: String? = "qcom",
    var board: String? = null,
    var processors: Int = 8,
) : CpuInfoDataSource {
    override fun socManufacturer() = socManufacturer
    override fun socModel() = socModel
    override fun hardware() = hardware
    override fun board() = board
    override fun is64Bit() = true
    override fun kernelArchitecture() = "aarch64"
    override fun supportedAbis() = listOf("arm64-v8a")
    override fun availableProcessors() = processors
    override fun thermalStatus(): ThermalStatus? = ThermalStatus.NONE
    override fun thermalHeadroom(): Float? = null
}

class FakeGpuDataSource(
    var glStrings: GlStrings? = null,
    var glEsVersion: String? = null,
    var vulkanVersion: Int? = null,
) : GpuDataSource {
    override fun glStrings() = glStrings
    override fun glEsVersion() = glEsVersion
    override fun vulkanVersion() = vulkanVersion
}

class FakePlatformDataSource(
    var properties: Map<String, String> = emptyMap(),
    var selinux: SelinuxMode? = SelinuxMode.ENFORCING,
    var su: Boolean = false,
) : PlatformDataSource {
    override fun systemProperties() = properties
    override fun selinuxMode() = selinux
    override fun suBinaryFound() = su
}

val sampleBatteryInfo = BatteryInfo(
    levelPercent = 80,
    status = BatteryStatus.CHARGING,
    powerSource = PowerSource.AC,
    health = BatteryHealth.GOOD,
    temperatureTenthsCelsius = 312,
    voltageMillivolts = 4_215,
    technology = "Li-ion",
    present = true,
    cycleCount = null,
    designCapacityMah = 3_300,
    currentNowMicroamps = 450_000,
    currentAverageMicroamps = null,
    chargeCounterMicroampHours = 2_640_000,
    chargeTimeRemainingMillis = 5_100_000L,
    powerSaveMode = false,
)

class FakeBatteryRepository(
    val flow: Flow<BatteryInfo> = flowOf(sampleBatteryInfo),
) : BatteryRepository {
    override fun observe(): Flow<BatteryInfo> = flow
}

val sampleBatteryBroadcast = BatteryBroadcast(
    level = 80,
    scale = 100,
    status = 2,
    plugged = 1,
    health = 2,
    temperature = 312,
    voltage = 4_215,
    technology = "Li-ion",
    present = true,
    cycleCount = -1,
)

val sampleBatteryProperties = BatteryProperties(
    currentNow = 450_000,
    currentAverage = Int.MIN_VALUE,
    chargeCounter = 2_640_000,
    chargeTimeRemainingMillis = 5_100_000L,
    powerSaveMode = false,
)

val sampleBatteryExtras = BatteryExtras(designCapacityMah = 3_300.0, cycleCount = -1)

class FakeBatteryDataSource(
    var properties: BatteryProperties = sampleBatteryProperties,
    var extras: BatteryExtras = sampleBatteryExtras,
) : BatteryDataSource {
    val broadcasts = MutableSharedFlow<BatteryBroadcast>(replay = 1)
    var propertyReads = 0
        private set

    override fun batteryChanges(): Flow<BatteryBroadcast> = broadcasts

    override fun readProperties(): BatteryProperties {
        propertyReads++
        return properties
    }

    override fun readExtras(): BatteryExtras = extras
}

val sampleMemoryInfo = MemoryInfo(
    totalBytes = 6_000_000_000L,
    availableBytes = 1_500_000_000L,
    lowMemoryThresholdBytes = 226_000_000L,
    lowMemory = false,
)

val sampleThermalInfo = ThermalInfo(
    zones = listOf(
        ThermalZone(0, "cpu-0-0", 41.5),
        ThermalZone(1, "gpuss-0", 38.0),
        ThermalZone(2, "battery", 33.3),
        ThermalZone(3, "pm8998_tz", 35.4),
        ThermalZone(4, "quiet_therm", 30.0),
        ThermalZone(5, "tsens_tz_sensor7", 36.1),
    ),
    status = ThermalStatus.NONE,
    headroom = 0.42f,
    batteryCelsius = 33.3,
)

class FakeThermalRepository(val info: Flow<ThermalInfo> = flowOf(sampleThermalInfo)) : ThermalRepository {
    override fun observe(): Flow<ThermalInfo> = info
}

class FakeMemoryRepository(val ram: Flow<MemoryInfo> = flowOf(sampleMemoryInfo)) : MemoryRepository {
    override fun observeRam(): Flow<MemoryInfo> = ram
}

class FakeMemoryDataSource(
    var ram: MemoryInfo = sampleMemoryInfo,
) : MemoryDataSource {
    var ramReads = 0
        private set

    override fun readRam(): MemoryInfo {
        ramReads++
        return ram
    }
}

class FakeAppConfigLocalDataSource(
    val values: MutableMap<String, String> = mutableMapOf(),
) : AppConfigLocalDataSource {
    override fun getString(key: String): String? = values[key]

    override fun putString(key: String, value: String) {
        values[key] = value
    }
}

val sampleNetworkInfo = NetworkInfo(
    connection = ConnectionInfo(NetworkTransport.WIFI, vpn = false, validated = true, metered = false, downstreamKbps = 50_000, upstreamKbps = 20_000),
    link = LinkDetails("wlan0", listOf("192.168.1.10"), emptyList(), "192.168.1.1", listOf("8.8.8.8"), null, null, 1500),
    wifi = WifiDetails(
        enabled = true,
        connected = true,
        ssid = "Home",
        bssid = "aa:bb:cc:dd:ee:ff",
        rssiDbm = -55,
        linkSpeedMbps = 433,
        frequencyMhz = 5180,
        standard = WifiStandard.AC,
        features = mapOf(WifiFeature.BAND_5GHZ to true, WifiFeature.WIFI_6 to false),
    ),
    mobile = MobileDetails(false, dataEnabled = true, roaming = false, signalDbm = -95, telephony = sampleDeviceInfo.telephony),
    sims = GuardedValue.Available(listOf(SimCard(0, "Viettel", "Viettel", "vn", "452", "04", false))),
    traffic = TrafficSnapshot(4_000_000L, 1_000_000L, 1_000_000L, 250_000L),
)

class FakeNetworkRepository(val flow: Flow<NetworkInfo> = flowOf(sampleNetworkInfo)) : NetworkRepository {
    override fun observe(): Flow<NetworkInfo> = flow
}

val sampleStorageVolumes = listOf(
    StorageVolume(null, primary = true, totalBytes = 64_000_000_000L, freeBytes = 40_000_000_000L, systemBytes = 4_000_000_000L, type = StorageType.UFS),
    StorageVolume("SD card", primary = false, totalBytes = 32_000_000_000L, freeBytes = 8_000_000_000L, systemBytes = null, type = null),
)

class FakeStorageRepository(var volumes: List<StorageVolume> = sampleStorageVolumes) : StorageRepository {
    override suspend fun getVolumes(): List<StorageVolume> = volumes
}

fun scannedFile(
    uri: String,
    size: Long = 1_000,
    path: String? = null,
    category: FileCategory = FileCategory.OTHER,
    modified: Long = 0,
    source: FileSource = FileSource.MEDIA_STORE,
) = ScannedFile(uri, path?.substringAfterLast('/') ?: uri, path, size, modified, null, category, source)

class FakeMediaStoreFileDataSource(var access: MediaAccess, var files: List<ScannedFile>) : MediaStoreFileDataSource {
    var queries = 0
        private set

    override fun access(): MediaAccess = access

    override fun queryFiles(): List<ScannedFile> {
        queries++
        return files
    }
}

class FakeDocumentTreeDataSource(var walks: Map<String, TreeWalk>) : DocumentTreeDataSource {
    override fun grantedTrees(): List<String> = walks.keys.toList()

    override fun persist(treeUri: String) {
        walks = walks + (treeUri to TreeWalk(emptyList(), emptyList()))
    }

    override fun release(treeUri: String) {
        walks = walks - treeUri
    }

    override fun walk(treeUri: String): TreeWalk = walks.getValue(treeUri)
}

class FakeFileContentDataSource(var hashes: Map<String, String> = emptyMap()) : FileContentDataSource {
    override fun hash(file: ScannedFile): String? = hashes[file.uri]

    override fun readApk(file: ScannedFile): ApkDetails =
        ApkDetails(file, file.name, null, null, null, ApkStatusResolver.resolve(null, null))
}

class FakeAllFilesDataSource(
    var access: Boolean = true,
    var walk: TreeWalk = TreeWalk(emptyList(), emptyList()),
    var fail: Set<String> = emptySet(),
) : AllFilesDataSource {
    override fun hasAccess(): Boolean = access

    override fun walk(): TreeWalk = walk

    override fun delete(targets: List<DeleteTarget>): DeleteResult {
        val (failed, deleted) = targets.map { it.uri }.partition { it in fail }
        return DeleteResult(deleted.toSet(), failed.toSet())
    }
}

class FakeFileDeleteDataSource(var fail: Set<String> = emptySet()) : FileDeleteDataSource {
    val requests = mutableListOf<List<DeleteTarget>>()

    override fun delete(targets: List<DeleteTarget>): DeleteResult {
        requests += targets
        val (failed, deleted) = targets.map { it.uri }.partition { it in fail }
        return DeleteResult(deleted.toSet(), failed.toSet())
    }
}
