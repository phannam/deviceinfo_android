package vn.npstudio.deviceinfo.data.source

import vn.npstudio.deviceinfo.domain.model.SocSpec

/**
 * Marketing names of common chips, keyed by the model or platform name the device reports
 * (`Build.SOC_MODEL`, `/proc/cpuinfo` Hardware, `ro.board.platform`, `Build.BOARD`, `Build.HARDWARE`).
 * Best effort: unknown chips fall back to the raw model name.
 */
object SocCatalog {

    private val QUALCOMM = listOf(
        "msm8917" to SocSpec("Qualcomm Snapdragon 425", "Cortex-A53", 28),
        "msm8937" to SocSpec("Qualcomm Snapdragon 430", "Cortex-A53", 28),
        "sdm450" to SocSpec("Qualcomm Snapdragon 450", "Cortex-A53", 14),
        "msm8953" to SocSpec("Qualcomm Snapdragon 625", "Cortex-A53", 14),
        "sdm630" to SocSpec("Qualcomm Snapdragon 630", "Cortex-A53", 14),
        "sdm636" to SocSpec("Qualcomm Snapdragon 636", "Kryo 260", 14),
        "sdm660" to SocSpec("Qualcomm Snapdragon 660", "Kryo 260", 14),
        "sm6125" to SocSpec("Qualcomm Snapdragon 665", "Kryo 260", 11),
        "sdm670" to SocSpec("Qualcomm Snapdragon 670", "Kryo 360", 10),
        "sm6150" to SocSpec("Qualcomm Snapdragon 675", "Kryo 460", 11),
        "sm6225" to SocSpec("Qualcomm Snapdragon 680", "Kryo 265", 6),
        "sm6375" to SocSpec("Qualcomm Snapdragon 695", "Kryo 660", 6),
        "sdm710" to SocSpec("Qualcomm Snapdragon 710", "Kryo 360", 10),
        "sm7125" to SocSpec("Qualcomm Snapdragon 720G", "Kryo 465", 8),
        "sm7150" to SocSpec("Qualcomm Snapdragon 730", "Kryo 470", 8),
        "sm7225" to SocSpec("Qualcomm Snapdragon 750G", "Kryo 570", 8),
        "sm7250" to SocSpec("Qualcomm Snapdragon 765", "Kryo 475", 7),
        "sm7325" to SocSpec("Qualcomm Snapdragon 778G", "Kryo 670", 6),
        "sm4350" to SocSpec("Qualcomm Snapdragon 480", "Kryo 460", 8),
        "msm8996" to SocSpec("Qualcomm Snapdragon 820", "Kryo", 14),
        "msm8996pro" to SocSpec("Qualcomm Snapdragon 821", "Kryo", 14),
        "msm8998" to SocSpec("Qualcomm Snapdragon 835", "Kryo 280", 10),
        "sdm845" to SocSpec("Qualcomm Snapdragon 845", "Kryo 385", 10),
        "sm8150" to SocSpec("Qualcomm Snapdragon 855", "Kryo 485", 7),
        "sm8250" to SocSpec("Qualcomm Snapdragon 865", "Kryo 585", 7),
        "sm8350" to SocSpec("Qualcomm Snapdragon 888", "Kryo 680", 5),
        "sm6450" to SocSpec("Qualcomm Snapdragon 6 Gen 1", processNm = 4),
        "sm7450" to SocSpec("Qualcomm Snapdragon 7 Gen 1", processNm = 4),
        "sm7550" to SocSpec("Qualcomm Snapdragon 7 Gen 3", processNm = 4),
        "sm8450" to SocSpec("Qualcomm Snapdragon 8 Gen 1", processNm = 4),
        "sm8475" to SocSpec("Qualcomm Snapdragon 8+ Gen 1", processNm = 4),
        "sm8550" to SocSpec("Qualcomm Snapdragon 8 Gen 2", processNm = 4),
        "sm8635" to SocSpec("Qualcomm Snapdragon 8s Gen 3", processNm = 4),
        "sm8650" to SocSpec("Qualcomm Snapdragon 8 Gen 3", processNm = 4),
        "sm8750" to SocSpec("Qualcomm Snapdragon 8 Elite", "Oryon", 3),
    )

    private val SAMSUNG = listOf(
        "exynos7870" to SocSpec("Samsung Exynos 7870", "Cortex-A53", 14),
        "exynos7885" to SocSpec("Samsung Exynos 7885", processNm = 14),
        "exynos7904" to SocSpec("Samsung Exynos 7904", processNm = 14),
        "exynos850" to SocSpec("Samsung Exynos 850", "Cortex-A55", 8),
        "exynos9611" to SocSpec("Samsung Exynos 9611", processNm = 10),
        "exynos8890" to SocSpec("Samsung Exynos 8890", "Exynos M1", 14),
        "exynos8895" to SocSpec("Samsung Exynos 8895", "Exynos M2", 10),
        "exynos9810" to SocSpec("Samsung Exynos 9810", "Exynos M3", 10),
        "exynos9820" to SocSpec("Samsung Exynos 9820", "Exynos M4", 8),
        "exynos990" to SocSpec("Samsung Exynos 990", "Exynos M5", 7),
        "exynos2100" to SocSpec("Samsung Exynos 2100", processNm = 5),
        "s5e9925" to SocSpec("Samsung Exynos 2200", processNm = 4),
        "s5e9945" to SocSpec("Samsung Exynos 2400", processNm = 4),
        "s5e8825" to SocSpec("Samsung Exynos 1280", processNm = 5),
        "s5e8835" to SocSpec("Samsung Exynos 1380", processNm = 5),
        "s5e8845" to SocSpec("Samsung Exynos 1480", processNm = 4),
    )

    private val OTHERS = listOf(
        "mt6762" to SocSpec("MediaTek Helio P22", "Cortex-A53", 12),
        "mt6765" to SocSpec("MediaTek Helio P35", "Cortex-A53", 12),
        "mt6789" to SocSpec("MediaTek Helio G99", processNm = 6),
        "mt6833" to SocSpec("MediaTek Dimensity 700", processNm = 7),
        "mt6853" to SocSpec("MediaTek Dimensity 720", processNm = 7),
        "mt6873" to SocSpec("MediaTek Dimensity 800", processNm = 7),
        "mt6983" to SocSpec("MediaTek Dimensity 9000", processNm = 4),
        "mt6985" to SocSpec("MediaTek Dimensity 9200", processNm = 4),
        "mt6989" to SocSpec("MediaTek Dimensity 9300", processNm = 4),
        "mt6991" to SocSpec("MediaTek Dimensity 9400", processNm = 3),
        "gs101" to SocSpec("Google Tensor", processNm = 5),
        "gs201" to SocSpec("Google Tensor G2", processNm = 5),
        "zuma" to SocSpec("Google Tensor G3", processNm = 4),
        "zumapro" to SocSpec("Google Tensor G4", processNm = 4),
        "kirin659" to SocSpec("HiSilicon Kirin 659", "Cortex-A53", 16),
        "kirin710" to SocSpec("HiSilicon Kirin 710", processNm = 12),
        "kirin960" to SocSpec("HiSilicon Kirin 960", processNm = 16),
        "kirin970" to SocSpec("HiSilicon Kirin 970", processNm = 10),
        "kirin980" to SocSpec("HiSilicon Kirin 980", processNm = 7),
        "kirin990" to SocSpec("HiSilicon Kirin 990", processNm = 7),
    )

    /** Qualcomm platform code names used by `ro.board.platform` on newer devices. */
    private val ALIASES = mapOf(
        "msmnile" to "sm8150",
        "kona" to "sm8250",
        "lahaina" to "sm8350",
        "taro" to "sm8450",
        "kalama" to "sm8550",
        "pineapple" to "sm8650",
        "sun" to "sm8750",
        "lito" to "sm7250",
        "atoll" to "sm7125",
        "trinket" to "sm6125",
        "yupik" to "sm7325",
    )

    private val CATALOG: Map<String, SocSpec> = (QUALCOMM + SAMSUNG + OTHERS).toMap()

    private val MEDIATEK_MODEL = Regex("""^(mt\d{4})""")

    /** Tries every word (`samsung`/`universal` prefixes removed; `universal9810` -> `exynos9810`) of every candidate, in order; for example `Qualcomm Technologies, Inc MSM8998`. */
    fun find(candidates: List<String?>): SocSpec? = candidates.asSequence()
        .filterNotNull()
        .flatMap { it.lowercase().split(Regex("[^a-z0-9]+")).asSequence() }
        .filter { it.isNotEmpty() }
        .firstNotNullOfOrNull { word ->
            val bare = word.removePrefix("samsung").removePrefix("universal")
            val key = ALIASES[bare] ?: MEDIATEK_MODEL.find(bare)?.value ?: bare
            CATALOG[key] ?: CATALOG["exynos$key"]
        }
}
