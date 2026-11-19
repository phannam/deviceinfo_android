package vn.npstudio.deviceinfo.feature.display

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.domain.model.HdrType
import vn.npstudio.deviceinfo.testing.byLabel
import vn.npstudio.deviceinfo.testing.sampleDisplayInfo
import vn.npstudio.deviceinfo.testing.sampleWindowSnapshot
import vn.npstudio.deviceinfo.ui.format.ValueFormatter

class DisplayRowMapperTest {

    @Test
    fun map_formatsDisplayAndWindowRows() {
        val rows = DisplayRowMapper.map(sampleDisplayInfo, sampleWindowSnapshot.copy(heightPx = 2768)).byLabel()

        assertEquals(UiText.res(R.string.value_resolution, 1440, 2960), rows[UiText.res(R.string.label_display_resolution)])
        assertEquals(UiText.res(R.string.value_resolution, 1440, 2768), rows[UiText.res(R.string.label_display_window_size)])
        assertEquals(UiText.res(R.string.value_dpi_bucket, 560, "xxxhdpi"), rows[UiText.res(R.string.label_display_density_dpi)])
        assertEquals(UiText.Joined(listOf(UiText.res(R.string.value_hz_int, 60)), ", "), rows[UiText.res(R.string.label_display_supported_refresh_rates)])
        assertEquals(UiText.Dynamic("HDR10"), rows[UiText.res(R.string.label_display_hdr)])
        assertEquals(UiText.res(R.string.common_yes), rows[UiText.res(R.string.label_display_wide_color_gamut)])
        assertEquals(UiText.res(R.string.common_no), rows[UiText.res(R.string.label_display_cutout)])
        assertEquals(UiText.Dynamic("Built-in Screen"), rows[UiText.res(R.string.label_display_name)])
        assertEquals(UiText.Dynamic("QHD+"), rows[UiText.res(R.string.label_display_resolution_class)])
        assertEquals(UiText.Dynamic("18.5:9"), rows[UiText.res(R.string.label_display_aspect_ratio)])
        assertEquals(UiText.res(R.string.value_nits, 540), rows[UiText.res(R.string.label_display_hdr_luminance)])
        assertEquals(UiText.res(R.string.value_brightness_adaptive), rows[UiText.res(R.string.label_display_brightness_mode)])
        assertEquals(UiText.res(R.string.value_duration_minutes, 5), rows[UiText.res(R.string.label_display_screen_timeout)])
        assertEquals(UiText.res(R.string.value_dpi_with_dp, 521.0f, 411), rows[UiText.res(R.string.label_display_xdpi)])
        assertEquals(UiText.res(R.string.value_dpi_with_dp, 520.5f, 846), rows[UiText.res(R.string.label_display_ydpi)])
        assertEquals(UiText.res(R.string.value_dp, 411), rows[UiText.res(R.string.label_display_smallest_width)])
        assertEquals(
            UiText.res(R.string.value_scale, sampleDisplayInfo.density * sampleDisplayInfo.fontScale),
            rows[UiText.res(R.string.label_display_scaled_density)],
        )
    }

    @Test
    fun hero_summarizesResolutionAndCapabilities() {
        val hero = DisplayRowMapper.hero(sampleDisplayInfo)
        val ppi = DisplayRowMapper.pixelsPerInch(sampleDisplayInfo)!!
        val inches = DisplayRowMapper.estimatedDiagonalInches(sampleDisplayInfo)!!

        assertEquals(UiText.Dynamic("Built-in Screen"), hero.title)
        assertEquals(
            UiText.Joined(listOf(UiText.res(R.string.value_resolution, 1440, 2960), UiText.res(R.string.value_ppi, ppi)), " · "),
            hero.subtitle,
        )
        assertEquals(
            UiText.Joined(
                listOf(
                    UiText.res(R.string.value_inches, inches),
                    UiText.res(R.string.value_hz_int, 60),
                    UiText.Dynamic("HDR"),
                    UiText.Dynamic("QHD+"),
                ),
                " · ",
            ),
            hero.detail,
        )
    }

    @Test
    fun hero_withoutNameOrPixelsFallsBack() {
        val hero = DisplayRowMapper.hero(
            sampleDisplayInfo.copy(name = null, widthPx = null, heightPx = null, refreshRateHz = null, hdrTypes = emptyList()),
        )

        assertEquals(UiText.res(R.string.hero_display_default), hero.title)
        assertNull(hero.subtitle)
        assertNull(hero.detail)
    }

    @Test
    fun hdrLuminance_hiddenWithoutHdr() {
        val rows = DisplayRowMapper.map(sampleDisplayInfo.copy(hdrTypes = emptyList()), null).byLabel()

        assertEquals(ValueFormatter.unavailable, rows[UiText.res(R.string.label_display_hdr_luminance)])
    }

    @Test
    fun resolutionClass_usesShortSideAndAspect() {
        assertEquals("FHD", DisplayRowMapper.resolutionClass(1080, 1920))
        assertEquals("FHD+", DisplayRowMapper.resolutionClass(2400, 1080))
        assertEquals("HD+", DisplayRowMapper.resolutionClass(720, 1600))
        assertEquals("UHD", DisplayRowMapper.resolutionClass(3840, 2160))
        assertNull(DisplayRowMapper.resolutionClass(480, 800))
        assertNull(DisplayRowMapper.resolutionClass(null, 800))
    }

    @Test
    fun aspectRatio_dropsWholeNumberDecimal() {
        assertEquals("16:9", DisplayRowMapper.aspectRatio(1080, 1920))
        assertEquals("20:9", DisplayRowMapper.aspectRatio(2400, 1080))
        assertEquals("19.5:9", DisplayRowMapper.aspectRatio(1170, 2532))
        assertNull(DisplayRowMapper.aspectRatio(0, 1920))
    }

    @Test
    fun pixelsPerInch_divideDiagonalPixelsByInches() {
        val info = sampleDisplayInfo.copy(widthPx = 1500, heightPx = 2000, xdpi = 500f, ydpi = 500f)

        assertEquals(500, DisplayRowMapper.pixelsPerInch(info))
        assertNull(DisplayRowMapper.pixelsPerInch(info.copy(heightPx = null)))
    }

    @Test
    fun screenTimeout_formatsMinutesSecondsAndNever() {
        assertEquals(UiText.res(R.string.value_duration_minutes, 2), DisplayRowMapper.screenTimeout(120_000))
        assertEquals(UiText.res(R.string.value_duration_seconds, 15), DisplayRowMapper.screenTimeout(15_000))
        assertEquals(UiText.res(R.string.value_timeout_never), DisplayRowMapper.screenTimeout(Int.MAX_VALUE.toLong()))
        assertEquals(ValueFormatter.unavailable, DisplayRowMapper.screenTimeout(null))
    }

    @Test
    fun map_withoutWindowShowsUnavailableWindowRows() {
        val rows = DisplayRowMapper.map(sampleDisplayInfo, null).byLabel()

        assertEquals(ValueFormatter.unavailable, rows[UiText.res(R.string.label_display_window_size)])
        assertEquals(ValueFormatter.unavailable, rows[UiText.res(R.string.label_display_cutout)])
    }

    @Test
    fun map_missingValuesAreUnavailable() {
        val info = sampleDisplayInfo.copy(heightPx = null, supportedRefreshRatesHz = emptyList(), hdrTypes = null)
        val rows = DisplayRowMapper.map(info, sampleWindowSnapshot).byLabel()

        assertEquals(ValueFormatter.unavailable, rows[UiText.res(R.string.label_display_resolution)])
        assertEquals(ValueFormatter.unavailable, rows[UiText.res(R.string.label_display_estimated_size)])
        assertEquals(ValueFormatter.unavailable, rows[UiText.res(R.string.label_display_supported_refresh_rates)])
        assertEquals(ValueFormatter.unavailable, rows[UiText.res(R.string.label_display_hdr)])
    }

    @Test
    fun hdr_emptyIsNotSupportedAndListIsOrdered() {
        val none = DisplayRowMapper.map(sampleDisplayInfo.copy(hdrTypes = emptyList()), null).byLabel()
        val many = DisplayRowMapper.map(
            sampleDisplayInfo.copy(hdrTypes = listOf(HdrType.HDR10_PLUS, HdrType.HDR10, HdrType.DOLBY_VISION)),
            null,
        ).byLabel()

        assertEquals(UiText.res(R.string.value_hdr_none), none[UiText.res(R.string.label_display_hdr)])
        assertEquals(UiText.Dynamic("Dolby Vision, HDR10, HDR10+"), many[UiText.res(R.string.label_display_hdr)])
    }

    @Test
    fun densityBucket_usesUpperBounds() {
        assertEquals("mdpi", DisplayRowMapper.densityBucket(160))
        assertEquals("xhdpi", DisplayRowMapper.densityBucket(280))
        assertEquals("xxhdpi", DisplayRowMapper.densityBucket(480))
        assertEquals("xxxhdpi", DisplayRowMapper.densityBucket(560))
    }

    @Test
    fun estimatedDiagonal_usesPhysicalPixelsAndDpi() {
        val info = sampleDisplayInfo.copy(widthPx = 1500, heightPx = 2000, xdpi = 500f, ydpi = 500f)

        assertEquals(5.0, DisplayRowMapper.estimatedDiagonalInches(info)!!, 0.0001)
        assertNull(DisplayRowMapper.estimatedDiagonalInches(info.copy(xdpi = 0f)))
    }
}
