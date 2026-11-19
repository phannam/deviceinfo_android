package vn.npstudio.deviceinfo.domain.model

/** One Network tab snapshot; polled while the tab is visible. */
data class NetworkInfo(
    val connection: ConnectionInfo,
    val link: LinkDetails?,
    val wifi: WifiDetails,
    val mobile: MobileDetails,
    val sims: GuardedValue<List<SimCard>>,
    val traffic: TrafficSnapshot,
)

enum class NetworkTransport { WIFI, CELLULAR, ETHERNET, BLUETOOTH, OTHER }

/** The default network; [transport] is null when nothing is connected. [vpn] can be true on top of it. */
data class ConnectionInfo(
    val transport: NetworkTransport?,
    val vpn: Boolean,
    val validated: Boolean,
    val metered: Boolean?,
    val downstreamKbps: Int?,
    val upstreamKbps: Int?,
)

/** `LinkProperties` of the default network. */
data class LinkDetails(
    val interfaceName: String?,
    val ipv4: List<String>,
    val ipv6: List<String>,
    val gateway: String?,
    val dnsServers: List<String>,
    val domains: String?,
    val privateDnsServer: String?,
    val mtu: Int?,
)

/** [ssid] and [bssid] are null when Android redacts them (they need location access). */
data class WifiDetails(
    val enabled: Boolean?,
    val connected: Boolean,
    val ssid: String? = null,
    val bssid: String? = null,
    val rssiDbm: Int? = null,
    val linkSpeedMbps: Int? = null,
    val txLinkSpeedMbps: Int? = null,
    val rxLinkSpeedMbps: Int? = null,
    val frequencyMhz: Int? = null,
    val standard: WifiStandard? = null,
    val features: Map<WifiFeature, Boolean> = emptyMap(),
)

enum class WifiStandard { LEGACY, N, AC, AX, AD, BE }

enum class WifiFeature { BAND_5GHZ, BAND_6GHZ, BAND_60GHZ, WIFI_6, WIFI_7, P2P, AWARE, RTT, PASSPOINT, WPA3, ENHANCED_OPEN, STA_AP_CONCURRENCY, TDLS }

data class MobileDetails(
    val connected: Boolean,
    val dataEnabled: Boolean?,
    val roaming: Boolean?,
    val signalDbm: Int?,
    val telephony: TelephonyInfo,
)

data class SimCard(
    val slot: Int,
    val carrier: String?,
    val displayName: String?,
    val countryIso: String?,
    val mcc: String?,
    val mnc: String?,
    val roaming: Boolean,
)

/** `TrafficStats` byte counters since boot; null when the kernel does not report them. */
data class TrafficSnapshot(
    val totalRxBytes: Long?,
    val totalTxBytes: Long?,
    val mobileRxBytes: Long?,
    val mobileTxBytes: Long?,
)
