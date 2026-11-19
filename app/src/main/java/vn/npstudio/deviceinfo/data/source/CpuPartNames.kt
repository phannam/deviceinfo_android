package vn.npstudio.deviceinfo.data.source

/** Core names for `CPU implementer` and `CPU part` values of `/proc/cpuinfo` (Linux `cputype.h`, util-linux). */
object CpuPartNames {

    private const val ARM = 0x41
    private const val QUALCOMM = 0x51
    private const val SAMSUNG = 0x53

    private val names: Map<Int, Map<Int, String>> = mapOf(
        ARM to mapOf(
            0xc07 to "Cortex-A7",
            0xc09 to "Cortex-A9",
            0xc0f to "Cortex-A15",
            0xc0e to "Cortex-A17",
            0xd01 to "Cortex-A32",
            0xd03 to "Cortex-A53",
            0xd04 to "Cortex-A35",
            0xd05 to "Cortex-A55",
            0xd07 to "Cortex-A57",
            0xd08 to "Cortex-A72",
            0xd09 to "Cortex-A73",
            0xd0a to "Cortex-A75",
            0xd0b to "Cortex-A76",
            0xd0d to "Cortex-A77",
            0xd41 to "Cortex-A78",
            0xd44 to "Cortex-X1",
            0xd46 to "Cortex-A510",
            0xd47 to "Cortex-A710",
            0xd48 to "Cortex-X2",
            0xd4d to "Cortex-A715",
            0xd4e to "Cortex-X3",
            0xd80 to "Cortex-A520",
            0xd81 to "Cortex-A720",
            0xd82 to "Cortex-X4",
            0xd85 to "Cortex-X925",
            0xd87 to "Cortex-A725",
        ),
        QUALCOMM to mapOf(
            0x001 to "Oryon",
            0x04d to "Krait",
            0x06f to "Krait",
            0x201 to "Kryo",
            0x205 to "Kryo",
            0x211 to "Kryo",
            0x800 to "Kryo 2xx Gold",
            0x801 to "Kryo 2xx Silver",
            0x802 to "Kryo 3xx Gold",
            0x803 to "Kryo 3xx Silver",
            0x804 to "Kryo 4xx Gold",
            0x805 to "Kryo 4xx Silver",
        ),
        SAMSUNG to mapOf(
            0x001 to "Exynos M1",
            0x002 to "Exynos M3",
            0x003 to "Exynos M4",
            0x004 to "Exynos M5",
        ),
    )

    fun name(implementer: Int, part: Int): String? = names[implementer]?.get(part)
}
