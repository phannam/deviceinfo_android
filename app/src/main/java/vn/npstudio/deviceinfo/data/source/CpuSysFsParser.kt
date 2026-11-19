package vn.npstudio.deviceinfo.data.source

/** Pure parsers for CPU files in `/proc` and `/sys`. */
object CpuSysFsParser {

    const val CPUINFO_PATH = "/proc/cpuinfo"
    const val POSSIBLE_PATH = "/sys/devices/system/cpu/possible"

    fun cpuDir(core: Int) = "/sys/devices/system/cpu/cpu$core"
    fun minFreqPath(core: Int) = "${cpuDir(core)}/cpufreq/cpuinfo_min_freq"
    fun maxFreqPath(core: Int) = "${cpuDir(core)}/cpufreq/cpuinfo_max_freq"
    fun curFreqPath(core: Int) = "${cpuDir(core)}/cpufreq/scaling_cur_freq"
    fun governorPath(core: Int) = "${cpuDir(core)}/cpufreq/scaling_governor"
    fun onlinePath(core: Int) = "${cpuDir(core)}/online"

    /** Qualcomm Adreno (kgsl, Hz) and Samsung Exynos (gpusysfs, MHz) GPU files. */
    const val KGSL_MODEL_PATH = "/sys/class/kgsl/kgsl-3d0/gpu_model"
    const val KGSL_MAX_CLOCK_HZ_PATH = "/sys/class/kgsl/kgsl-3d0/max_gpuclk"
    const val GPUSYSFS_MODEL_PATH = "/sys/devices/platform/gpusysfs/gpu_model"
    const val GPUSYSFS_MAX_CLOCK_MHZ_PATH = "/sys/devices/platform/gpusysfs/gpu_max_clock"

    /** Parses a CPU list such as `0-7` or `0-3,4-7` or `0,2`. Returns empty on bad input. */
    fun parseCpuList(text: String?): List<Int> {
        if (text.isNullOrBlank()) return emptyList()
        val ids = sortedSetOf<Int>()
        for (part in text.trim().split(',')) {
            val bounds = part.trim().split('-')
            val start = bounds[0].toIntOrNull() ?: return emptyList()
            val end = if (bounds.size == 2) bounds[1].toIntOrNull() ?: return emptyList() else start
            if (bounds.size > 2 || end < start) return emptyList()
            ids.addAll(start..end)
        }
        return ids.toList()
    }

    /** Parses a frequency file in kHz. Returns null for blank, missing, or non-positive values. */
    fun parseKhz(text: String?): Long? = text?.trim()?.toLongOrNull()?.takeIf { it > 0 }

    /** Returns the `Hardware` value of `/proc/cpuinfo`, or null when the line is absent. */
    fun parseHardware(cpuinfo: String?): String? = cpuinfo
        ?.lineSequence()
        ?.firstOrNull { it.substringBefore(':').trim().equals("Hardware", ignoreCase = true) }
        ?.substringAfter(':', "")
        ?.trim()
        ?.ifEmpty { null }

    /** `Processor` (older ARM kernels) or `model name` line; `processor : N` core lines are skipped. */
    fun parseProcessorName(cpuinfo: String?): String? = cpuinfo
        ?.lineSequence()
        ?.map { it.substringBefore(':').trim() to it.substringAfter(':', "").trim() }
        ?.firstOrNull { (key, value) ->
            (key == "Processor" || key.equals("model name", ignoreCase = true)) &&
                value.isNotEmpty() && value.toIntOrNull() == null
        }
        ?.second

    /** `CPU implementer` and `CPU part` per `processor` block, keyed by core id. */
    fun parseCoreParts(cpuinfo: String?): Map<Int, Pair<Int, Int>> {
        if (cpuinfo == null) return emptyMap()
        val parts = mutableMapOf<Int, Pair<Int, Int>>()
        var core: Int? = null
        var implementer: Int? = null
        for (line in cpuinfo.lineSequence()) {
            val key = line.substringBefore(':').trim()
            val value = line.substringAfter(':', "").trim()
            when {
                key == "processor" -> {
                    core = value.toIntOrNull()
                    implementer = null
                }
                key == "CPU implementer" -> implementer = parseHex(value)
                key == "CPU part" -> {
                    val id = core
                    val vendor = implementer
                    val part = parseHex(value)
                    if (id != null && vendor != null && part != null) parts[id] = vendor to part
                }
            }
        }
        return parts
    }

    /** `key : value` lines of `/proc/cpuinfo`; blank and malformed lines are skipped. */
    fun parseEntries(cpuinfo: String?): List<Pair<String, String>> = cpuinfo
        ?.lineSequence()
        ?.filter { ':' in it }
        ?.map { it.substringBefore(':').trim() to it.substringAfter(':').trim() }
        ?.filter { it.first.isNotEmpty() }
        ?.toList()
        .orEmpty()

    /** Vulkan `VK_MAKE_VERSION` packing: 10 bits major (+ variant), 10 bits minor, 12 bits patch. */
    fun vulkanVersion(packed: Int): String? {
        if (packed <= 0) return null
        val major = (packed ushr VK_MAJOR_SHIFT) and VK_MAJOR_MASK
        val minor = (packed ushr VK_MINOR_SHIFT) and VK_MINOR_MASK
        return "$major.$minor.${packed and VK_PATCH_MASK}"
    }

    private fun parseHex(value: String): Int? = value.removePrefix("0x").removePrefix("0X").toIntOrNull(16)

    private const val VK_MAJOR_SHIFT = 22
    private const val VK_MAJOR_MASK = 0x7f
    private const val VK_MINOR_SHIFT = 12
    private const val VK_MINOR_MASK = 0x3ff
    private const val VK_PATCH_MASK = 0xfff
}
