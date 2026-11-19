package vn.npstudio.deviceinfo.feature.camera

import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.domain.model.CameraCapability
import vn.npstudio.deviceinfo.domain.model.CameraHardwareLevel
import vn.npstudio.deviceinfo.domain.model.CameraInfo
import vn.npstudio.deviceinfo.domain.model.CameraSize
import vn.npstudio.deviceinfo.domain.model.IntSpan
import vn.npstudio.deviceinfo.domain.model.LensFacing
import vn.npstudio.deviceinfo.ui.format.ValueFormatter
import vn.npstudio.deviceinfo.ui.list.FeatureUiModel
import vn.npstudio.deviceinfo.ui.list.InfoRowUiModel
import vn.npstudio.deviceinfo.ui.list.InfoSection
import vn.npstudio.deviceinfo.ui.list.ListEntryUiModel
import vn.npstudio.deviceinfo.ui.list.RowAction
import vn.npstudio.deviceinfo.ui.list.SelectorOptionUiModel
import vn.npstudio.deviceinfo.ui.list.SelectorUiModel
import kotlin.math.atan
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

object CameraRowMapper {

    private const val SEPARATOR = " · "

    /** Diagonal of a 36 × 24 mm full-frame sensor. */
    private const val FULL_FRAME_DIAGONAL_MM = 43.27

    /** Sensor "type" names follow the old vidicon tubes: a 1" type is about 16 mm diagonal. */
    private const val MM_PER_OPTICAL_INCH = 16.0

    private const val NANOS_PER_SECOND = 1_000_000_000.0

    fun selector(cameras: List<CameraInfo>, selected: Int): SelectorUiModel = SelectorUiModel(
        options = cameras.map { camera ->
            val size = maxResolution(camera)
            SelectorOptionUiModel(
                title = joined(
                    listOfNotNull(
                        size?.let { UiText.res(R.string.value_megapixels, megapixels(it)) },
                        facingLabel(camera, cameras),
                    ),
                ) ?: facingLabel(camera, cameras),
                subtitle = size?.let(::sizeText),
                detail = joined(
                    listOfNotNull(
                        camera.optics.focalLengthsMm.firstOrNull()?.let { UiText.res(R.string.value_mm, it) },
                        camera.optics.apertures.firstOrNull()?.let { UiText.res(R.string.value_aperture, it) },
                    ),
                ),
            )
        },
        selected = selected,
        note = UiText.res(R.string.camera_note),
    )

    /** Sections for the selected [camera]; null when the device lists no camera. */
    fun sections(camera: CameraInfo?, cameras: List<CameraInfo>): List<InfoSection> {
        if (camera == null) {
            return listOf(InfoSection(rows = listOf(InfoRowUiModel(R.string.label_camera_count, UiText.res(R.string.common_none)))))
        }
        return listOf(
            InfoSection(R.string.section_camera_overview, R.drawable.ic_photo_camera, overviewRows(camera, cameras)),
            InfoSection(R.string.section_camera_lens, R.drawable.ic_camera, lensRows(camera)),
            InfoSection(R.string.section_camera_sensor, R.drawable.ic_straighten, sensorRows(camera)),
            InfoSection(R.string.section_camera_exposure, R.drawable.ic_tune, exposureRows(camera)),
            InfoSection(R.string.section_camera_processing, R.drawable.ic_image, processingRows(camera)),
            InfoSection(R.string.section_camera_output, R.drawable.ic_movie, outputRows(camera)),
            InfoSection(
                R.string.section_camera_capabilities,
                R.drawable.ic_done_all,
                features = CameraCapability.entries.map {
                    FeatureUiModel(UiText.Dynamic(it.label), supported = it in camera.capabilities)
                },
            ),
        )
    }

    /** Share report: one summary row per camera. */
    fun map(cameras: List<CameraInfo>): List<InfoRowUiModel> {
        if (cameras.isEmpty()) return listOf(InfoRowUiModel(R.string.label_camera_count, UiText.res(R.string.common_none)))
        return cameras.map { camera ->
            val size = maxResolution(camera)
            InfoRowUiModel(
                label = UiText.res(R.string.camera_report_label, facingText(camera.facing), camera.id),
                value = joined(
                    listOfNotNull(
                        size?.let { UiText.res(R.string.value_megapixels, megapixels(it)) },
                        size?.let(::sizeText),
                        camera.optics.focalLengthsMm.firstOrNull()?.let { UiText.res(R.string.value_mm, it) },
                        camera.optics.apertures.firstOrNull()?.let { UiText.res(R.string.value_aperture, it) },
                        camera.hardwareLevel?.let { UiText.Dynamic(hardwareLevelName(it)) },
                    ),
                ) ?: ValueFormatter.unavailable,
            )
        }
    }

    private fun overviewRows(camera: CameraInfo, cameras: List<CameraInfo>) = listOf(
        InfoRowUiModel(R.string.label_camera_id, UiText.Dynamic(camera.id)),
        InfoRowUiModel(R.string.label_camera_facing, facingLabel(camera, cameras)),
        InfoRowUiModel(
            R.string.label_camera_resolution,
            maxResolution(camera)?.let { size ->
                UiText.Joined(listOf(UiText.res(R.string.value_megapixels, megapixels(size)), sizeText(size)), SEPARATOR)
            } ?: ValueFormatter.unavailable,
        ),
        InfoRowUiModel(
            R.string.label_camera_hardware_level,
            camera.hardwareLevel?.let { UiText.Dynamic(hardwareLevelName(it)) } ?: ValueFormatter.unavailable,
        ),
        InfoRowUiModel(
            R.string.label_camera_orientation,
            camera.optics.orientationDegrees?.let { UiText.res(R.string.value_degrees_int, it) } ?: ValueFormatter.unavailable,
        ),
        InfoRowUiModel(R.string.label_camera_flash, ValueFormatter.yesNo(camera.flashAvailable)),
        InfoRowUiModel(
            R.string.label_camera_physical_ids,
            if (camera.physicalCameraIds.isEmpty()) UiText.res(R.string.common_none) else ValueFormatter.list(camera.physicalCameraIds),
        ),
    )

    private fun lensRows(camera: CameraInfo): List<InfoRowUiModel> {
        val optics = camera.optics
        val focal = optics.focalLengthsMm.firstOrNull()
        return listOf(
            InfoRowUiModel(R.string.label_camera_focal_lengths, floats(optics.focalLengthsMm, R.string.value_mm)),
            InfoRowUiModel(
                R.string.label_camera_equivalent_focal,
                equivalentFocalLength(camera)?.let { UiText.res(R.string.value_mm_int, it) } ?: ValueFormatter.unavailable,
            ),
            InfoRowUiModel(
                R.string.label_camera_field_of_view,
                focal?.let { fieldOfViewDegrees(camera, it) }?.let { UiText.res(R.string.value_degrees_decimal, it) }
                    ?: ValueFormatter.unavailable,
            ),
            InfoRowUiModel(R.string.label_camera_apertures, floats(optics.apertures, R.string.value_aperture)),
            InfoRowUiModel(R.string.label_camera_filter_densities, floats(optics.filterDensities, R.string.value_decimal_1)),
            InfoRowUiModel(R.string.label_camera_ois, ValueFormatter.list(optics.opticalStabilization)),
            InfoRowUiModel(R.string.label_camera_focus_calibration, ValueFormatter.text(optics.focusDistanceCalibration)),
            InfoRowUiModel(R.string.label_camera_min_focus, minFocusDistance(optics.minFocusDistanceDiopters)),
            InfoRowUiModel(R.string.label_camera_hyperfocal, hyperfocalDistance(optics.hyperfocalDistanceDiopters)),
        )
    }

    private fun sensorRows(camera: CameraInfo): List<InfoRowUiModel> {
        val optics = camera.optics
        val width = optics.sensorWidthMm
        val height = optics.sensorHeightMm
        return listOf(
            InfoRowUiModel(
                R.string.label_camera_sensor_size,
                if (width != null && height != null) UiText.res(R.string.value_sensor_size, width, height) else ValueFormatter.unavailable,
            ),
            InfoRowUiModel(R.string.label_camera_optical_format, opticalFormat(camera)),
            InfoRowUiModel(
                R.string.label_camera_pixel_array,
                optics.pixelArraySize?.let(::sizeText) ?: ValueFormatter.unavailable,
            ),
            InfoRowUiModel(
                R.string.label_camera_pixel_size,
                pixelSizeMicrons(camera)?.let { UiText.res(R.string.value_microns, it) } ?: ValueFormatter.unavailable,
            ),
            InfoRowUiModel(R.string.label_camera_color_filter, ValueFormatter.text(optics.colorFilterArrangement)),
            InfoRowUiModel(R.string.label_camera_iso_range, span(optics.isoRange)),
            InfoRowUiModel(
                R.string.label_camera_exposure_time,
                optics.exposureTimeRangeNs?.let {
                    UiText.res(R.string.value_range, exposureTime(it.lower), exposureTime(it.upper))
                } ?: ValueFormatter.unavailable,
            ),
            InfoRowUiModel(R.string.label_camera_timestamp_source, ValueFormatter.text(optics.timestampSource)),
        )
    }

    private fun exposureRows(camera: CameraInfo): List<InfoRowUiModel> {
        val controls = camera.controls
        return listOf(
            InfoRowUiModel(R.string.label_camera_ae_modes, ValueFormatter.list(controls.aeModes)),
            InfoRowUiModel(
                R.string.label_camera_fps_ranges,
                if (controls.targetFpsRanges.isEmpty()) {
                    ValueFormatter.unavailable
                } else {
                    UiText.Dynamic(controls.targetFpsRanges.joinToString(", ") { "[${it.lower}, ${it.upper}]" })
                },
            ),
            InfoRowUiModel(R.string.label_camera_compensation_range, compensationRange(camera)),
            InfoRowUiModel(
                R.string.label_camera_compensation_step,
                controls.compensationStep?.let { UiText.res(R.string.value_ev_step, it.numerator, it.denominator) }
                    ?: ValueFormatter.unavailable,
            ),
            InfoRowUiModel(R.string.label_camera_af_modes, ValueFormatter.list(controls.afModes)),
            InfoRowUiModel(R.string.label_camera_awb_modes, ValueFormatter.list(controls.awbModes)),
            InfoRowUiModel(R.string.label_camera_antibanding_modes, ValueFormatter.list(controls.antibandingModes)),
            InfoRowUiModel(R.string.label_camera_max_ae_regions, count(controls.maxAeRegions)),
            InfoRowUiModel(R.string.label_camera_max_af_regions, count(controls.maxAfRegions)),
            InfoRowUiModel(R.string.label_camera_max_awb_regions, count(controls.maxAwbRegions)),
        )
    }

    private fun processingRows(camera: CameraInfo): List<InfoRowUiModel> {
        val controls = camera.controls
        return listOf(
            InfoRowUiModel(R.string.label_camera_effects, ValueFormatter.list(controls.effects)),
            InfoRowUiModel(R.string.label_camera_scene_modes, ValueFormatter.list(controls.sceneModes)),
            InfoRowUiModel(R.string.label_camera_video_stabilization, ValueFormatter.list(controls.videoStabilizationModes)),
            InfoRowUiModel(R.string.label_camera_aberration_modes, ValueFormatter.list(controls.aberrationModes)),
            InfoRowUiModel(R.string.label_camera_edge_modes, ValueFormatter.list(controls.edgeModes)),
            InfoRowUiModel(R.string.label_camera_hot_pixel_modes, ValueFormatter.list(controls.hotPixelModes)),
            InfoRowUiModel(R.string.label_camera_noise_reduction_modes, ValueFormatter.list(controls.noiseReductionModes)),
            InfoRowUiModel(R.string.label_camera_face_detect_modes, ValueFormatter.list(controls.faceDetectModes)),
            InfoRowUiModel(R.string.label_camera_max_faces, count(controls.maxFaceCount)),
            InfoRowUiModel(R.string.label_camera_test_patterns, ValueFormatter.list(controls.testPatternModes)),
        )
    }

    private fun outputRows(camera: CameraInfo): List<InfoRowUiModel> {
        val output = camera.output
        return listOf(
            sizeListRow(R.string.label_camera_photo_resolutions, output.jpegSizes),
            sizeListRow(R.string.label_camera_video_resolutions, output.videoSizes),
            sizeListRow(R.string.label_camera_thumbnail_sizes, output.thumbnailSizes),
            InfoRowUiModel(R.string.label_camera_max_streams_processed, count(output.maxOutputStreamsProc)),
            InfoRowUiModel(R.string.label_camera_max_streams_stalling, count(output.maxOutputStreamsStalling)),
            InfoRowUiModel(R.string.label_camera_max_streams_raw, count(output.maxOutputStreamsRaw)),
            InfoRowUiModel(R.string.label_camera_partial_results, count(output.partialResultCount)),
            InfoRowUiModel(
                R.string.label_camera_max_digital_zoom,
                output.maxDigitalZoom?.let { UiText.res(R.string.value_zoom, it) } ?: ValueFormatter.unavailable,
            ),
            InfoRowUiModel(
                R.string.label_camera_zoom_ratio_range,
                output.zoomRatioRange?.let {
                    UiText.res(R.string.value_range, UiText.res(R.string.value_zoom, it.lower), UiText.res(R.string.value_zoom, it.upper))
                } ?: ValueFormatter.unavailable,
            ),
            InfoRowUiModel(R.string.label_camera_cropping_type, ValueFormatter.text(output.croppingType)),
        )
    }

    /** Opens the full list in a sheet; the row value is the count. */
    private fun sizeListRow(label: Int, sizes: List<CameraSize>): InfoRowUiModel {
        if (sizes.isEmpty()) return InfoRowUiModel(label, ValueFormatter.unavailable)
        return InfoRowUiModel(
            label = label,
            value = ValueFormatter.number(sizes.size),
            action = RowAction.ShowList(
                title = UiText.res(label),
                entries = sizes.map {
                    ListEntryUiModel("${it.width} × ${it.height}", UiText.res(R.string.value_megapixels_precise, it.pixels / 1_000_000.0))
                },
            ),
        )
    }

    /** Largest still-capture size, falling back to the sensor's pixel array. */
    fun maxResolution(camera: CameraInfo): CameraSize? = camera.output.jpegSizes.firstOrNull() ?: camera.optics.pixelArraySize

    /** One decimal, as phone spec sheets round it (4032 × 3024 = 12.2 MP). */
    fun megapixels(size: CameraSize): Double = (size.pixels / 100_000.0).roundToLong() / 10.0

    fun sensorDiagonalMm(camera: CameraInfo): Double? {
        val width = camera.optics.sensorWidthMm?.toDouble() ?: return null
        val height = camera.optics.sensorHeightMm?.toDouble() ?: return null
        return sqrt(width * width + height * height).takeIf { it > 0 }
    }

    fun pixelSizeMicrons(camera: CameraInfo): Double? {
        val width = camera.optics.sensorWidthMm ?: return null
        val pixels = camera.optics.pixelArraySize?.width?.takeIf { it > 0 } ?: return null
        return width * 1_000.0 / pixels
    }

    fun equivalentFocalLength(camera: CameraInfo): Int? {
        val focal = camera.optics.focalLengthsMm.firstOrNull()?.takeIf { it > 0f } ?: return null
        val diagonal = sensorDiagonalMm(camera) ?: return null
        return (focal * FULL_FRAME_DIAGONAL_MM / diagonal).roundToInt()
    }

    /** Diagonal field of view for [focalMm]. */
    fun fieldOfViewDegrees(camera: CameraInfo, focalMm: Float): Double? {
        if (focalMm <= 0f) return null
        val diagonal = sensorDiagonalMm(camera) ?: return null
        return Math.toDegrees(2 * atan(diagonal / (2 * focalMm)))
    }

    /** Approximate sensor type, such as `1/2.55"`; types of 1" or more print as `1.00"`. */
    fun opticalFormat(camera: CameraInfo): UiText {
        val diagonal = sensorDiagonalMm(camera) ?: return ValueFormatter.unavailable
        val inches = diagonal / MM_PER_OPTICAL_INCH
        return if (inches < 1) {
            UiText.res(R.string.value_optical_format_fraction, 1 / inches, diagonal)
        } else {
            UiText.res(R.string.value_optical_format_inches, inches, diagonal)
        }
    }

    /** Camera2 reports focus distances in diopters (1 / meters); 0 means fixed focus. */
    fun minFocusDistance(diopters: Float?): UiText = when {
        diopters == null -> ValueFormatter.unavailable
        diopters <= 0f -> UiText.res(R.string.value_fixed_focus)
        else -> UiText.res(R.string.value_focus_cm, 100.0 / diopters, diopters)
    }

    fun hyperfocalDistance(diopters: Float?): UiText = when {
        diopters == null || diopters <= 0f -> ValueFormatter.unavailable
        else -> UiText.res(R.string.value_focus_m, 1.0 / diopters, diopters)
    }

    /** Short exposures as `1/N s`, long ones in seconds. */
    fun exposureTime(nanos: Long): UiText {
        val seconds = nanos / NANOS_PER_SECOND
        return if (seconds < 1) {
            UiText.res(R.string.value_exposure_fraction, (1 / seconds).roundToLong())
        } else {
            UiText.res(R.string.value_exposure_seconds, seconds)
        }
    }

    /** Steps with the matching EV span, such as `-12 to 12 (-2.0 to 2.0 EV)`. */
    fun compensationRange(camera: CameraInfo): UiText {
        val range = camera.controls.compensationRange ?: return ValueFormatter.unavailable
        val step = camera.controls.compensationStep
        if (step == null || step.denominator == 0) return span(range)
        val ev = step.numerator.toDouble() / step.denominator
        return UiText.res(R.string.value_compensation_range, range.lower, range.upper, range.lower * ev, range.upper * ev)
    }

    fun hardwareLevelName(level: CameraHardwareLevel): String = when (level) {
        CameraHardwareLevel.LEGACY -> "Legacy"
        CameraHardwareLevel.EXTERNAL -> "External"
        CameraHardwareLevel.LIMITED -> "Limited"
        CameraHardwareLevel.FULL -> "Full"
        CameraHardwareLevel.LEVEL_3 -> "Level 3"
    }

    /** Adds the camera id when another camera faces the same way. */
    private fun facingLabel(camera: CameraInfo, cameras: List<CameraInfo>): UiText {
        val shared = cameras.count { it.facing == camera.facing } > 1
        return if (shared) UiText.res(R.string.camera_report_label, facingText(camera.facing), camera.id) else facingText(camera.facing)
    }

    private fun facingText(facing: LensFacing?): UiText = UiText.res(
        when (facing) {
            LensFacing.BACK -> R.string.camera_facing_back
            LensFacing.FRONT -> R.string.camera_facing_front
            LensFacing.EXTERNAL -> R.string.camera_facing_external
            null -> R.string.camera_facing_unknown
        },
    )

    private fun sizeText(size: CameraSize): UiText = UiText.res(R.string.value_size, size.width, size.height)

    private fun floats(values: List<Float>, format: Int): UiText =
        if (values.isEmpty()) ValueFormatter.unavailable else UiText.Joined(values.map { UiText.res(format, it) }, ", ")

    private fun span(range: IntSpan?): UiText =
        range?.let { UiText.res(R.string.value_range, it.lower, it.upper) } ?: ValueFormatter.unavailable

    private fun count(value: Int?): UiText = value?.let(ValueFormatter::number) ?: ValueFormatter.unavailable

    private fun joined(parts: List<UiText>): UiText? = parts.takeIf { it.isNotEmpty() }?.let { UiText.Joined(it, SEPARATOR) }
}
