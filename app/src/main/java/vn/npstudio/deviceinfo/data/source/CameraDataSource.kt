package vn.npstudio.deviceinfo.data.source

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.MediaRecorder
import android.os.Build
import android.util.Size
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.npstudio.deviceinfo.domain.model.CameraCapability
import vn.npstudio.deviceinfo.domain.model.CameraControls
import vn.npstudio.deviceinfo.domain.model.CameraInfo
import vn.npstudio.deviceinfo.domain.model.CameraOptics
import vn.npstudio.deviceinfo.domain.model.CameraOutput
import vn.npstudio.deviceinfo.domain.model.CameraRational
import vn.npstudio.deviceinfo.domain.model.CameraSize
import vn.npstudio.deviceinfo.domain.model.FloatSpan
import vn.npstudio.deviceinfo.domain.model.IntSpan
import vn.npstudio.deviceinfo.domain.model.LongSpan
import javax.inject.Inject
import vn.npstudio.deviceinfo.data.source.CameraNames as N

interface CameraDataSource {
    fun getCameras(): List<CameraInfo>
}

/**
 * Reads `CameraCharacteristics` without opening a camera, so no CAMERA permission is needed. Keys the system
 * gates behind that permission (Android 10+) read as null. OEMs often hide extra lenses from third-party apps.
 */
class CameraDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : CameraDataSource {

    override fun getCameras(): List<CameraInfo> {
        val manager = context.getSystemService(CameraManager::class.java) ?: return emptyList()
        val ids = runCatching { manager.cameraIdList.toList() }.getOrDefault(emptyList())
        // A broken HAL can throw for one camera; the others are still shown.
        return ids.mapNotNull { id -> runCatching { read(id, manager.getCameraCharacteristics(id)) }.getOrNull() }
    }

    private fun read(id: String, c: CameraCharacteristics): CameraInfo = CameraInfo(
        id = id,
        facing = N.facing(c.safe(CameraCharacteristics.LENS_FACING)),
        hardwareLevel = N.hardwareLevel(c.safe(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)),
        flashAvailable = c.safe(CameraCharacteristics.FLASH_INFO_AVAILABLE),
        capabilities = c.safe(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
            ?.map { CameraCapability.of(it) }
            ?.filterNotNull()
            ?.toSet()
            .orEmpty(),
        physicalCameraIds = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { c.physicalCameraIds.sorted() }.getOrDefault(emptyList())
        } else {
            emptyList()
        },
        optics = optics(c),
        controls = controls(c),
        output = output(c),
    )

    private fun optics(c: CameraCharacteristics): CameraOptics {
        val physicalSize = c.safe(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
        return CameraOptics(
            focalLengthsMm = c.safe(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.toList().orEmpty(),
            apertures = c.safe(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)?.toList().orEmpty(),
            filterDensities = c.safe(CameraCharacteristics.LENS_INFO_AVAILABLE_FILTER_DENSITIES)?.toList().orEmpty(),
            opticalStabilization = N.names(
                N.OPTICAL_STABILIZATION,
                c.safe(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION),
            ),
            focusDistanceCalibration = c.safe(CameraCharacteristics.LENS_INFO_FOCUS_DISTANCE_CALIBRATION)
                ?.let { N.name(N.FOCUS_CALIBRATION, it) },
            minFocusDistanceDiopters = c.safe(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE),
            hyperfocalDistanceDiopters = c.safe(CameraCharacteristics.LENS_INFO_HYPERFOCAL_DISTANCE),
            sensorWidthMm = physicalSize?.width?.takeIf { it > 0f },
            sensorHeightMm = physicalSize?.height?.takeIf { it > 0f },
            pixelArraySize = c.safe(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)?.toCameraSize(),
            colorFilterArrangement = c.safe(CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT)
                ?.let { N.name(N.COLOR_FILTER_ARRANGEMENT, it) },
            isoRange = c.safe(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)?.let { IntSpan(it.lower, it.upper) },
            exposureTimeRangeNs = c.safe(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
                ?.let { LongSpan(it.lower, it.upper) },
            timestampSource = c.safe(CameraCharacteristics.SENSOR_INFO_TIMESTAMP_SOURCE)
                ?.let { N.name(N.TIMESTAMP_SOURCE, it) },
            orientationDegrees = c.safe(CameraCharacteristics.SENSOR_ORIENTATION),
        )
    }

    private fun controls(c: CameraCharacteristics) = CameraControls(
        aeModes = N.names(N.AE_MODES, c.safe(CameraCharacteristics.CONTROL_AE_AVAILABLE_MODES)),
        targetFpsRanges = c.safe(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
            ?.map { IntSpan(it.lower, it.upper) }
            ?.distinct()
            .orEmpty(),
        compensationRange = c.safe(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
            ?.let { IntSpan(it.lower, it.upper) },
        compensationStep = c.safe(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP)
            ?.takeIf { it.denominator != 0 }
            ?.let { CameraRational(it.numerator, it.denominator) },
        afModes = N.names(N.AF_MODES, c.safe(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)),
        awbModes = N.names(N.AWB_MODES, c.safe(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)),
        antibandingModes = N.names(
            N.ANTIBANDING_MODES,
            c.safe(CameraCharacteristics.CONTROL_AE_AVAILABLE_ANTIBANDING_MODES),
        ),
        maxAeRegions = c.safe(CameraCharacteristics.CONTROL_MAX_REGIONS_AE),
        maxAfRegions = c.safe(CameraCharacteristics.CONTROL_MAX_REGIONS_AF),
        maxAwbRegions = c.safe(CameraCharacteristics.CONTROL_MAX_REGIONS_AWB),
        effects = N.names(N.EFFECTS, c.safe(CameraCharacteristics.CONTROL_AVAILABLE_EFFECTS)),
        sceneModes = N.names(N.SCENE_MODES, c.safe(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES)),
        videoStabilizationModes = N.names(
            N.VIDEO_STABILIZATION_MODES,
            c.safe(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES),
        ),
        aberrationModes = N.names(
            N.QUALITY_MODES,
            c.safe(CameraCharacteristics.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES),
        ),
        edgeModes = N.names(N.EDGE_MODES, c.safe(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)),
        hotPixelModes = N.names(N.QUALITY_MODES, c.safe(CameraCharacteristics.HOT_PIXEL_AVAILABLE_HOT_PIXEL_MODES)),
        noiseReductionModes = N.names(
            N.NOISE_REDUCTION_MODES,
            c.safe(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES),
        ),
        faceDetectModes = N.names(
            N.FACE_DETECT_MODES,
            c.safe(CameraCharacteristics.STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES),
        ),
        maxFaceCount = c.safe(CameraCharacteristics.STATISTICS_INFO_MAX_FACE_COUNT),
        testPatternModes = N.names(N.TEST_PATTERN_MODES, c.safe(CameraCharacteristics.SENSOR_AVAILABLE_TEST_PATTERN_MODES)),
    )

    private fun output(c: CameraCharacteristics): CameraOutput {
        val map = c.safe(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        return CameraOutput(
            jpegSizes = runCatching { map?.getOutputSizes(ImageFormat.JPEG) }.getOrNull().toSortedSizes(),
            videoSizes = runCatching { map?.getOutputSizes(MediaRecorder::class.java) }.getOrNull().toSortedSizes(),
            thumbnailSizes = c.safe(CameraCharacteristics.JPEG_AVAILABLE_THUMBNAIL_SIZES).toSortedSizes(),
            maxOutputStreamsProc = c.safe(CameraCharacteristics.REQUEST_MAX_NUM_OUTPUT_PROC),
            maxOutputStreamsStalling = c.safe(CameraCharacteristics.REQUEST_MAX_NUM_OUTPUT_PROC_STALLING),
            maxOutputStreamsRaw = c.safe(CameraCharacteristics.REQUEST_MAX_NUM_OUTPUT_RAW),
            partialResultCount = c.safe(CameraCharacteristics.REQUEST_PARTIAL_RESULT_COUNT),
            maxDigitalZoom = c.safe(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM),
            zoomRatioRange = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                c.safe(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)?.let { FloatSpan(it.lower, it.upper) }
            } else {
                null
            },
            croppingType = c.safe(CameraCharacteristics.SCALER_CROPPING_TYPE)?.let { N.name(N.CROPPING_TYPE, it) },
        )
    }

    private fun <T> CameraCharacteristics.safe(key: CameraCharacteristics.Key<T>): T? = runCatching { get(key) }.getOrNull()

    private fun Size.toCameraSize() = CameraSize(width, height)

    /** Drops the `0 x 0` "no thumbnail" entry and duplicates. */
    private fun Array<Size>?.toSortedSizes(): List<CameraSize> = orEmpty()
        .map { it.toCameraSize() }
        .filter { it.width > 0 && it.height > 0 }
        .distinct()
        .sortedWith(compareByDescending<CameraSize> { it.pixels }.thenByDescending { it.width })
}
