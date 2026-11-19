package vn.npstudio.deviceinfo.data.source

import vn.npstudio.deviceinfo.domain.model.CameraHardwareLevel
import vn.npstudio.deviceinfo.domain.model.LensFacing

/** Display names for Camera2 metadata enums; codes mirror the `CameraMetadata` constants. */
object CameraNames {

    val AE_MODES = mapOf(
        0 to "Off", 1 to "On", 2 to "Auto Flash", 3 to "Always Flash", 4 to "Auto Flash Red-eye",
        5 to "External Flash", 6 to "Low Light Boost",
    )
    val AF_MODES = mapOf(
        0 to "Off", 1 to "Auto", 2 to "Macro", 3 to "Continuous Video", 4 to "Continuous Picture", 5 to "EDOF",
    )
    val AWB_MODES = mapOf(
        0 to "Off", 1 to "Auto", 2 to "Incandescent", 3 to "Fluorescent", 4 to "Warm Fluorescent",
        5 to "Daylight", 6 to "Cloudy Daylight", 7 to "Twilight", 8 to "Shade",
    )
    val ANTIBANDING_MODES = mapOf(0 to "Off", 1 to "50Hz", 2 to "60Hz", 3 to "Auto")
    val EFFECTS = mapOf(
        0 to "Off", 1 to "Mono", 2 to "Negative", 3 to "Solarize", 4 to "Sepia", 5 to "Posterize",
        6 to "Whiteboard", 7 to "Blackboard", 8 to "Aqua",
    )
    val SCENE_MODES = mapOf(
        0 to "Disabled", 1 to "Face Priority", 2 to "Action", 3 to "Portrait", 4 to "Landscape", 5 to "Night",
        6 to "Night Portrait", 7 to "Theatre", 8 to "Beach", 9 to "Snow", 10 to "Sunset", 11 to "Steady Photo",
        12 to "Fireworks", 13 to "Sports", 14 to "Party", 15 to "Candlelight", 16 to "Barcode",
        17 to "High Speed Video", 18 to "HDR", 19 to "Face Priority Low Light",
    )
    val VIDEO_STABILIZATION_MODES = mapOf(0 to "Off", 1 to "On", 2 to "Preview Stabilization")
    val QUALITY_MODES = mapOf(0 to "Off", 1 to "Fast", 2 to "High Quality")
    val EDGE_MODES = QUALITY_MODES + (3 to "Zero Shutter Lag")
    val NOISE_REDUCTION_MODES = QUALITY_MODES + mapOf(3 to "Minimal", 4 to "Zero Shutter Lag")
    val FACE_DETECT_MODES = mapOf(0 to "Off", 1 to "Simple", 2 to "Full")
    val TEST_PATTERN_MODES = mapOf(
        0 to "Off", 1 to "Solid Color", 2 to "Color Bars", 3 to "Color Bars Fade to Gray", 4 to "PN9",
        5 to "Black", 256 to "Custom",
    )
    val OPTICAL_STABILIZATION = mapOf(0 to "Off", 1 to "On")
    val FOCUS_CALIBRATION = mapOf(0 to "Uncalibrated", 1 to "Approximate", 2 to "Calibrated")
    val COLOR_FILTER_ARRANGEMENT = mapOf(
        0 to "RGGB", 1 to "GRBG", 2 to "GBRG", 3 to "BGGR", 4 to "RGB", 5 to "Mono", 6 to "NIR",
    )
    val TIMESTAMP_SOURCE = mapOf(0 to "Unknown", 1 to "Realtime")
    val CROPPING_TYPE = mapOf(0 to "Center Only", 1 to "Freeform")

    /** Vendor or newer codes keep their number so nothing silently disappears. */
    fun name(names: Map<Int, String>, code: Int): String = names[code] ?: "Unknown ($code)"

    fun names(names: Map<Int, String>, codes: IntArray?): List<String> =
        codes?.distinct()?.map { name(names, it) }.orEmpty()

    fun facing(code: Int?): LensFacing? = when (code) {
        0 -> LensFacing.FRONT
        1 -> LensFacing.BACK
        2 -> LensFacing.EXTERNAL
        else -> null
    }

    fun hardwareLevel(code: Int?): CameraHardwareLevel? = when (code) {
        0 -> CameraHardwareLevel.LIMITED
        1 -> CameraHardwareLevel.FULL
        2 -> CameraHardwareLevel.LEGACY
        3 -> CameraHardwareLevel.LEVEL_3
        4 -> CameraHardwareLevel.EXTERNAL
        else -> null
    }
}
