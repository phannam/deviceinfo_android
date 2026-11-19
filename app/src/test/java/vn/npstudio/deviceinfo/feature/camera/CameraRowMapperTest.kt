package vn.npstudio.deviceinfo.feature.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.domain.model.CameraCapability
import vn.npstudio.deviceinfo.domain.model.CameraSize
import vn.npstudio.deviceinfo.testing.sampleCameraInfo
import vn.npstudio.deviceinfo.testing.sampleCameras
import vn.npstudio.deviceinfo.testing.sampleFrontCameraInfo
import vn.npstudio.deviceinfo.ui.format.ValueFormatter
import vn.npstudio.deviceinfo.ui.list.InfoRowUiModel
import vn.npstudio.deviceinfo.ui.list.InfoSection
import vn.npstudio.deviceinfo.ui.list.ListEntryUiModel
import vn.npstudio.deviceinfo.ui.list.RowAction

class CameraRowMapperTest {

    private fun List<InfoSection>.row(label: Int): InfoRowUiModel =
        flatMap { it.rows }.single { it.label == UiText.res(label) }

    @Test
    fun megapixels_roundsLikeSpecSheets() {
        assertEquals(12.2, CameraRowMapper.megapixels(CameraSize(4032, 3024)), 0.0)
        assertEquals(8.0, CameraRowMapper.megapixels(CameraSize(3264, 2448)), 0.0)
        assertEquals(CameraSize(4032, 3024), CameraRowMapper.maxResolution(sampleCameraInfo))
        val noJpeg = sampleCameraInfo.copy(output = sampleCameraInfo.output.copy(jpegSizes = emptyList()))
        assertEquals(sampleCameraInfo.optics.pixelArraySize, CameraRowMapper.maxResolution(noJpeg))
    }

    @Test
    fun derivedOptics_useSensorDiagonal() {
        assertEquals(7.05, CameraRowMapper.sensorDiagonalMm(sampleCameraInfo)!!, 0.001)
        assertEquals(26, CameraRowMapper.equivalentFocalLength(sampleCameraInfo))
        assertEquals(1.40, CameraRowMapper.pixelSizeMicrons(sampleCameraInfo)!!, 0.01)
        assertEquals(78.7, CameraRowMapper.fieldOfViewDegrees(sampleCameraInfo, 4.3f)!!, 0.1)
        assertEquals(
            UiText.res(R.string.value_optical_format_fraction, 16.0 / CameraRowMapper.sensorDiagonalMm(sampleCameraInfo)!!, CameraRowMapper.sensorDiagonalMm(sampleCameraInfo)!!),
            CameraRowMapper.opticalFormat(sampleCameraInfo),
        )

        val noSensor = sampleCameraInfo.copy(optics = sampleCameraInfo.optics.copy(sensorWidthMm = null))
        assertNull(CameraRowMapper.equivalentFocalLength(noSensor))
        assertNull(CameraRowMapper.fieldOfViewDegrees(noSensor, 4.3f))
        assertEquals(ValueFormatter.unavailable, CameraRowMapper.opticalFormat(noSensor))
    }

    @Test
    fun focusDistances_convertDiopters() {
        assertEquals(UiText.res(R.string.value_focus_cm, 10.0, 10f), CameraRowMapper.minFocusDistance(10f))
        assertEquals(UiText.res(R.string.value_fixed_focus), CameraRowMapper.minFocusDistance(0f))
        assertEquals(ValueFormatter.unavailable, CameraRowMapper.minFocusDistance(null))
        assertEquals(UiText.res(R.string.value_focus_m, 2.0, 0.5f), CameraRowMapper.hyperfocalDistance(0.5f))
        assertEquals(ValueFormatter.unavailable, CameraRowMapper.hyperfocalDistance(0f))
    }

    @Test
    fun exposureAndCompensation_areReadable() {
        assertEquals(UiText.res(R.string.value_exposure_fraction, 100_000L), CameraRowMapper.exposureTime(10_000L))
        assertEquals(UiText.res(R.string.value_exposure_seconds, 2.0), CameraRowMapper.exposureTime(2_000_000_000L))
        val ev = 1.0 / 6
        assertEquals(
            UiText.res(R.string.value_compensation_range, -12, 12, -12 * ev, 12 * ev),
            CameraRowMapper.compensationRange(sampleCameraInfo),
        )
        val noStep = sampleCameraInfo.copy(controls = sampleCameraInfo.controls.copy(compensationStep = null))
        assertEquals(UiText.res(R.string.value_range, -12, 12), CameraRowMapper.compensationRange(noStep))
    }

    @Test
    fun selector_showsMegapixelsFacingAndLens() {
        val selector = CameraRowMapper.selector(sampleCameras, 1)

        assertEquals(1, selector.selected)
        assertEquals(UiText.res(R.string.camera_note), selector.note)
        val back = selector.options[0]
        assertEquals(
            UiText.Joined(listOf(UiText.res(R.string.value_megapixels, 12.2), UiText.res(R.string.camera_facing_back)), " · "),
            back.title,
        )
        assertEquals(UiText.res(R.string.value_size, 4032, 3024), back.subtitle)
        assertEquals(
            UiText.Joined(listOf(UiText.res(R.string.value_mm, 4.3f), UiText.res(R.string.value_aperture, 1.7f)), " · "),
            back.detail,
        )
    }

    @Test
    fun selector_addsIdWhenTwoCamerasShareFacing() {
        val second = sampleCameraInfo.copy(id = "2")
        val title = CameraRowMapper.selector(listOf(sampleCameraInfo, second), 0).options[1].title

        assertEquals(
            UiText.Joined(
                listOf(
                    UiText.res(R.string.value_megapixels, 12.2),
                    UiText.res(R.string.camera_report_label, UiText.res(R.string.camera_facing_back), "2"),
                ),
                " · ",
            ),
            title,
        )
    }

    @Test
    fun sections_listSizesInSheetAndCapabilitiesAsChecklist() {
        val sections = CameraRowMapper.sections(sampleCameraInfo, sampleCameras)

        val photos = sections.row(R.string.label_camera_photo_resolutions)
        assertEquals(UiText.Dynamic("2"), photos.value)
        assertEquals(
            ListEntryUiModel("4032 × 3024", UiText.res(R.string.value_megapixels_precise, 12.192768)),
            (photos.action as RowAction.ShowList).entries.first(),
        )
        assertEquals(ValueFormatter.unavailable, sections.row(R.string.label_camera_scene_modes).value)
        assertEquals(UiText.res(R.string.common_none), sections.row(R.string.label_camera_physical_ids).value)
        assertEquals(UiText.Dynamic("[15, 30], [30, 30]"), sections.row(R.string.label_camera_fps_ranges).value)

        val features = sections.single { it.title == UiText.res(R.string.section_camera_capabilities) }.features
        assertEquals(CameraCapability.entries.size, features.size)
        assertEquals(
            sampleCameraInfo.capabilities.map { UiText.Dynamic(it.label) }.toSet(),
            features.filter { it.supported }.map { it.label }.toSet(),
        )
    }

    @Test
    fun sections_withoutCamerasShowNone() {
        val sections = CameraRowMapper.sections(null, emptyList())

        assertEquals(UiText.res(R.string.common_none), sections.single().rows.single().value)
        assertEquals(sections.single().rows, CameraRowMapper.map(emptyList()))
    }

    @Test
    fun map_summarizesEachCamera() {
        val rows = CameraRowMapper.map(sampleCameras)

        assertEquals(2, rows.size)
        assertEquals(UiText.res(R.string.camera_report_label, UiText.res(R.string.camera_facing_front), "1"), rows[1].label)
        assertEquals(
            UiText.Joined(
                listOf(
                    UiText.res(R.string.value_megapixels, CameraRowMapper.megapixels(CameraSize(3264, 2448))),
                    UiText.res(R.string.value_size, 3264, 2448),
                    UiText.res(R.string.value_mm, sampleFrontCameraInfo.optics.focalLengthsMm.first()),
                    UiText.res(R.string.value_aperture, sampleFrontCameraInfo.optics.apertures.first()),
                    UiText.Dynamic("Limited"),
                ),
                " · ",
            ),
            rows[1].value,
        )
    }
}
