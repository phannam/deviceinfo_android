package vn.npstudio.deviceinfo.domain.model

enum class LensFacing { BACK, FRONT, EXTERNAL }

/** `INFO_SUPPORTED_HARDWARE_LEVEL`, from least to most capable (EXTERNAL sits next to LIMITED). */
enum class CameraHardwareLevel { LEGACY, EXTERNAL, LIMITED, FULL, LEVEL_3 }

/** `REQUEST_AVAILABLE_CAPABILITIES` values this app names; [code] is the Camera2 constant. */
enum class CameraCapability(val code: Int, val label: String) {
    BACKWARD_COMPATIBLE(0, "Backward Compatible"),
    MANUAL_SENSOR(1, "Manual Sensor"),
    MANUAL_POST_PROCESSING(2, "Manual Post Processing"),
    RAW(3, "RAW"),
    PRIVATE_REPROCESSING(4, "Private Reprocessing"),
    READ_SENSOR_SETTINGS(5, "Read Sensor Settings"),
    BURST_CAPTURE(6, "Burst Capture"),
    YUV_REPROCESSING(7, "YUV Reprocessing"),
    DEPTH_OUTPUT(8, "Depth Output"),
    CONSTRAINED_HIGH_SPEED_VIDEO(9, "Constrained High Speed Video"),
    MOTION_TRACKING(10, "Motion Tracking"),
    LOGICAL_MULTI_CAMERA(11, "Logical Multi-Camera"),
    MONOCHROME(12, "Monochrome"),
    SECURE_IMAGE_DATA(13, "Secure Image Data"),
    SYSTEM_CAMERA(14, "System Camera"),
    OFFLINE_PROCESSING(15, "Offline Processing"),
    ULTRA_HIGH_RESOLUTION_SENSOR(16, "Ultra High Resolution Sensor"),
    REMOSAIC_REPROCESSING(17, "Remosaic Reprocessing"),
    DYNAMIC_RANGE_TEN_BIT(18, "10-bit Dynamic Range"),
    STREAM_USE_CASE(19, "Stream Use Case"),
    COLOR_SPACE_PROFILES(20, "Color Space Profiles"),
    ;

    companion object {
        fun of(code: Int): CameraCapability? = entries.firstOrNull { it.code == code }
    }
}

data class CameraSize(val width: Int, val height: Int) {
    val pixels: Long get() = width.toLong() * height
}

data class IntSpan(val lower: Int, val upper: Int)

data class LongSpan(val lower: Long, val upper: Long)

data class FloatSpan(val lower: Float, val upper: Float)

data class CameraRational(val numerator: Int, val denominator: Int)

/** Optics and sensor; distances are in diopters (0 = fixed focus or infinity), as Camera2 reports them. */
data class CameraOptics(
    val focalLengthsMm: List<Float>,
    val apertures: List<Float>,
    val filterDensities: List<Float>,
    val opticalStabilization: List<String>,
    val focusDistanceCalibration: String?,
    val minFocusDistanceDiopters: Float?,
    val hyperfocalDistanceDiopters: Float?,
    val sensorWidthMm: Float?,
    val sensorHeightMm: Float?,
    val pixelArraySize: CameraSize?,
    val colorFilterArrangement: String?,
    val isoRange: IntSpan?,
    val exposureTimeRangeNs: LongSpan?,
    val timestampSource: String?,
    val orientationDegrees: Int?,
)

/** Control modes as display names, in Camera2 order. */
data class CameraControls(
    val aeModes: List<String>,
    val targetFpsRanges: List<IntSpan>,
    val compensationRange: IntSpan?,
    val compensationStep: CameraRational?,
    val afModes: List<String>,
    val awbModes: List<String>,
    val antibandingModes: List<String>,
    val maxAeRegions: Int?,
    val maxAfRegions: Int?,
    val maxAwbRegions: Int?,
    val effects: List<String>,
    val sceneModes: List<String>,
    val videoStabilizationModes: List<String>,
    val aberrationModes: List<String>,
    val edgeModes: List<String>,
    val hotPixelModes: List<String>,
    val noiseReductionModes: List<String>,
    val faceDetectModes: List<String>,
    val maxFaceCount: Int?,
    val testPatternModes: List<String>,
)

/** Output sizes are sorted by pixel count, largest first. */
data class CameraOutput(
    val jpegSizes: List<CameraSize>,
    val videoSizes: List<CameraSize>,
    val thumbnailSizes: List<CameraSize>,
    val maxOutputStreamsProc: Int?,
    val maxOutputStreamsStalling: Int?,
    val maxOutputStreamsRaw: Int?,
    val partialResultCount: Int?,
    val maxDigitalZoom: Float?,
    val zoomRatioRange: FloatSpan?,
    val croppingType: String?,
)

/** One camera as Camera2 exposes it; several physical lenses on one side may share a single logical camera. */
data class CameraInfo(
    val id: String,
    val facing: LensFacing?,
    val hardwareLevel: CameraHardwareLevel?,
    val flashAvailable: Boolean?,
    val capabilities: Set<CameraCapability>,
    val physicalCameraIds: List<String>,
    val optics: CameraOptics,
    val controls: CameraControls,
    val output: CameraOutput,
)
