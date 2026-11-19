package vn.npstudio.deviceinfo.feature.display

import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.domain.model.DisplayInfo
import vn.npstudio.deviceinfo.domain.model.HdrType
import vn.npstudio.deviceinfo.domain.model.WindowSnapshot
import vn.npstudio.deviceinfo.ui.format.ValueFormatter
import vn.npstudio.deviceinfo.ui.list.HeroUiModel
import vn.npstudio.deviceinfo.ui.list.InfoRowUiModel
import vn.npstudio.deviceinfo.ui.list.InfoSection
import vn.npstudio.deviceinfo.ui.list.reportRows
import kotlin.math.roundToInt
import kotlin.math.sqrt

object DisplayRowMapper {

    private const val SEPARATOR = " · "
    private const val HDR = "HDR"

    /** Taller than 16:9 by more than rounding earns the "+" suffix (FHD+, QHD+). */
    private const val WIDE_ASPECT = 16.0 / 9.0 + 0.05

    /** Timeouts this long are the "never" sentinel (`Int.MAX_VALUE` on most builds). */
    private const val NEVER_TIMEOUT_MILLIS = Int.MAX_VALUE / 2L

    fun hero(info: DisplayInfo): HeroUiModel {
        val ppi = pixelsPerInch(info)
        return HeroUiModel(
            badgeIcon = R.drawable.ic_smartphone,
            title = info.name?.let(UiText::Dynamic) ?: UiText.res(R.string.hero_display_default),
            subtitle = joinedOrNull(
                listOfNotNull(
                    resolution(info.widthPx, info.heightPx).takeIf { info.widthPx != null && info.heightPx != null },
                    ppi?.let { UiText.res(R.string.value_ppi, it) },
                ),
            ),
            detail = joinedOrNull(
                listOfNotNull(
                    estimatedDiagonalInches(info)?.let { UiText.res(R.string.value_inches, it) },
                    info.refreshRateHz?.let(ValueFormatter::refreshRate),
                    UiText.Dynamic(HDR).takeIf { !info.hdrTypes.isNullOrEmpty() },
                    resolutionClass(info.widthPx, info.heightPx)?.let(UiText::Dynamic),
                ),
            ),
        )
    }

    /** [window] is null when the Activity window has not been measured (for example, in the share report). */
    fun sections(info: DisplayInfo, window: WindowSnapshot?): List<InfoSection> = listOf(
        InfoSection(R.string.section_screen, R.drawable.ic_smartphone, screenRows(info, window)),
        InfoSection(R.string.section_refresh_color, R.drawable.ic_tune, refreshColorRows(info)),
        InfoSection(R.string.section_display_brightness, R.drawable.ic_brightness, brightnessRows(info)),
        InfoSection(R.string.section_display_density, R.drawable.ic_straighten, densityRows(info)),
        InfoSection(R.string.section_window, R.drawable.ic_web_asset, windowRows(window)),
    )

    /** The display name lives in the hero, so the report gets it as an extra first row. */
    fun map(info: DisplayInfo, window: WindowSnapshot?): List<InfoRowUiModel> =
        listOf(InfoRowUiModel(R.string.label_display_name, ValueFormatter.text(info.name))) +
            sections(info, window).reportRows()

    private fun screenRows(info: DisplayInfo, window: WindowSnapshot?) = listOf(
        InfoRowUiModel(R.string.label_display_resolution, resolution(info.widthPx, info.heightPx)),
        InfoRowUiModel(
            R.string.label_display_resolution_class,
            ValueFormatter.text(resolutionClass(info.widthPx, info.heightPx)),
        ),
        InfoRowUiModel(R.string.label_display_aspect_ratio, ValueFormatter.text(aspectRatio(info.widthPx, info.heightPx))),
        InfoRowUiModel(
            R.string.label_display_estimated_size,
            estimatedDiagonalInches(info)?.let { UiText.res(R.string.value_inches, it) } ?: ValueFormatter.unavailable,
        ),
        InfoRowUiModel(
            R.string.label_display_pixel_density,
            pixelsPerInch(info)?.let { UiText.res(R.string.value_ppi, it) } ?: ValueFormatter.unavailable,
        ),
        InfoRowUiModel(R.string.label_display_cutout, ValueFormatter.yesNo(window?.hasCutout)),
    )

    private fun refreshColorRows(info: DisplayInfo) = listOf(
        InfoRowUiModel(R.string.label_display_refresh_rate, ValueFormatter.refreshRate(info.refreshRateHz)),
        InfoRowUiModel(R.string.label_display_supported_refresh_rates, refreshRates(info.supportedRefreshRatesHz)),
        InfoRowUiModel(R.string.label_display_hdr, hdr(info.hdrTypes)),
        InfoRowUiModel(
            R.string.label_display_hdr_luminance,
            info.hdrMaxLuminanceNits
                ?.takeIf { !info.hdrTypes.isNullOrEmpty() }
                ?.let { UiText.res(R.string.value_nits, it.roundToInt()) }
                ?: ValueFormatter.unavailable,
        ),
        InfoRowUiModel(R.string.label_display_wide_color_gamut, ValueFormatter.yesNo(info.wideColorGamut)),
    )

    private fun brightnessRows(info: DisplayInfo) = listOf(
        InfoRowUiModel(
            R.string.label_display_brightness_mode,
            when (info.adaptiveBrightness) {
                true -> UiText.res(R.string.value_brightness_adaptive)
                false -> UiText.res(R.string.value_brightness_manual)
                null -> ValueFormatter.unavailable
            },
        ),
        InfoRowUiModel(R.string.label_display_screen_timeout, screenTimeout(info.screenTimeoutMillis)),
    )

    private fun densityRows(info: DisplayInfo) = listOf(
        InfoRowUiModel(
            R.string.label_display_density_dpi,
            UiText.res(R.string.value_dpi_bucket, info.densityDpi, densityBucket(info.densityDpi)),
        ),
        InfoRowUiModel(R.string.label_display_xdpi, dpiWithDp(info.xdpi, info.widthPx, info.density)),
        InfoRowUiModel(R.string.label_display_ydpi, dpiWithDp(info.ydpi, info.heightPx, info.density)),
        InfoRowUiModel(R.string.label_display_density, UiText.res(R.string.value_scale, info.density)),
        InfoRowUiModel(R.string.label_display_scaled_density, UiText.res(R.string.value_scale, info.density * info.fontScale)),
        InfoRowUiModel(R.string.label_display_font_scale, UiText.res(R.string.value_scale, info.fontScale)),
        InfoRowUiModel(
            R.string.label_display_smallest_width,
            info.smallestWidthDp?.let { UiText.res(R.string.value_dp, it) } ?: ValueFormatter.unavailable,
        ),
    )

    private fun windowRows(window: WindowSnapshot?) = listOf(
        InfoRowUiModel(R.string.label_display_window_size, resolution(window?.widthPx, window?.heightPx)),
    )

    fun densityBucket(dpi: Int): String = when {
        dpi <= 120 -> "ldpi"
        dpi <= 160 -> "mdpi"
        dpi <= 213 -> "tvdpi"
        dpi <= 240 -> "hdpi"
        dpi <= 320 -> "xhdpi"
        dpi <= 480 -> "xxhdpi"
        else -> "xxxhdpi"
    }

    /** Diagonal from physical pixels and OEM-reported dpi; some builds report wrong dpi. */
    fun estimatedDiagonalInches(info: DisplayInfo): Double? {
        val width = info.widthPx ?: return null
        val height = info.heightPx ?: return null
        if (info.xdpi <= 0f || info.ydpi <= 0f) return null
        val w = width / info.xdpi.toDouble()
        val h = height / info.ydpi.toDouble()
        return sqrt(w * w + h * h)
    }

    /** Diagonal pixels over the estimated diagonal inches. */
    fun pixelsPerInch(info: DisplayInfo): Int? {
        val width = info.widthPx ?: return null
        val height = info.heightPx ?: return null
        val inches = estimatedDiagonalInches(info)?.takeIf { it > 0 } ?: return null
        return (sqrt(width.toDouble() * width + height.toDouble() * height) / inches).roundToInt()
    }

    /** Marketing class from the short side, such as `FHD+` for 1080 × 2400. */
    fun resolutionClass(width: Int?, height: Int?): String? {
        if (width == null || height == null || width <= 0 || height <= 0) return null
        val short = minOf(width, height)
        val base = when {
            short >= 2160 -> "UHD"
            short >= 1440 -> "QHD"
            short >= 1080 -> "FHD"
            short >= 720 -> "HD"
            short >= 540 -> "qHD"
            else -> return null
        }
        return if (maxOf(width, height).toDouble() / short > WIDE_ASPECT) "$base+" else base
    }

    /** Long side over short side as `N:9`, with one decimal when needed (`18.5:9`). */
    fun aspectRatio(width: Int?, height: Int?): String? {
        if (width == null || height == null || width <= 0 || height <= 0) return null
        val tenths = (maxOf(width, height) * 90.0 / minOf(width, height)).roundToInt()
        val ratio = if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
        return "$ratio:9"
    }

    fun screenTimeout(millis: Long?): UiText = when {
        millis == null -> ValueFormatter.unavailable
        millis >= NEVER_TIMEOUT_MILLIS -> UiText.res(R.string.value_timeout_never)
        millis % 60_000 == 0L -> UiText.res(R.string.value_duration_minutes, (millis / 60_000).toInt())
        else -> UiText.res(R.string.value_duration_seconds, (millis / 1_000).toInt())
    }

    private fun dpiWithDp(dpi: Float, px: Int?, density: Float): UiText {
        if (px == null || density <= 0f) return UiText.res(R.string.value_dpi_decimal, dpi)
        return UiText.res(R.string.value_dpi_with_dp, dpi, (px / density).roundToInt())
    }

    private fun joinedOrNull(parts: List<UiText>): UiText? =
        parts.takeIf { it.isNotEmpty() }?.let { UiText.Joined(it, SEPARATOR) }

    private fun resolution(width: Int?, height: Int?): UiText {
        if (width == null || height == null) return ValueFormatter.unavailable
        return UiText.res(R.string.value_resolution, width, height)
    }

    private fun refreshRates(rates: List<Float>): UiText =
        if (rates.isEmpty()) ValueFormatter.unavailable else UiText.Joined(rates.map(ValueFormatter::refreshRate), ", ")

    private fun hdr(types: List<HdrType>?): UiText = when {
        types == null -> ValueFormatter.unavailable
        types.isEmpty() -> UiText.res(R.string.value_hdr_none)
        else -> UiText.Dynamic(types.sortedBy { it.ordinal }.joinToString(", ", transform = ::hdrName))
    }

    private fun hdrName(type: HdrType): String = when (type) {
        HdrType.DOLBY_VISION -> "Dolby Vision"
        HdrType.HDR10 -> "HDR10"
        HdrType.HLG -> "HLG"
        HdrType.HDR10_PLUS -> "HDR10+"
    }
}
