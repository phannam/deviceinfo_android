package vn.npstudio.deviceinfo.feature.network

/** IEEE channel and band of a Wi-Fi center frequency. */
object WifiChannels {

    /** Band in GHz as shown to users, for example `2.4` or `5`; null outside Wi-Fi bands. */
    fun band(mhz: Int): String? = when (mhz) {
        in 2_400..2_500 -> "2.4"
        in 4_900..5_899 -> "5"
        in 5_925..7_125 -> "6"
        in 58_320..70_200 -> "60"
        else -> null
    }

    fun channel(mhz: Int): Int? = when (mhz) {
        2_484 -> 14
        in 2_412..2_472 -> (mhz - 2_407) / 5
        in 4_900..5_899 -> (mhz - 5_000) / 5
        in 5_925..7_125 -> (mhz - 5_950) / 5
        in 58_320..70_200 -> (mhz - 56_160) / 2_160
        else -> null
    }
}
