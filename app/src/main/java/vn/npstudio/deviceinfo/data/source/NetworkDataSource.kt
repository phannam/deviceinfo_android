package vn.npstudio.deviceinfo.data.source

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.npstudio.deviceinfo.domain.model.ConnectionInfo
import vn.npstudio.deviceinfo.domain.model.GuardedValue
import vn.npstudio.deviceinfo.domain.model.LinkDetails
import vn.npstudio.deviceinfo.domain.model.NetworkTransport
import vn.npstudio.deviceinfo.domain.model.SimCard
import vn.npstudio.deviceinfo.domain.model.TrafficSnapshot
import vn.npstudio.deviceinfo.domain.model.WifiDetails
import vn.npstudio.deviceinfo.domain.model.WifiFeature
import vn.npstudio.deviceinfo.domain.model.WifiStandard
import java.net.Inet4Address
import java.net.Inet6Address
import javax.inject.Inject

/** Default network plus which transports have any connected network (a VPN hides the real one). */
data class ConnectivitySnapshot(
    val connection: ConnectionInfo,
    val link: LinkDetails?,
    val wifiConnected: Boolean,
    val cellularConnected: Boolean,
)

/** ConnectivityManager, WifiManager, TelephonyManager, and TrafficStats. Blocking; never throws. */
interface NetworkDataSource {
    fun connectivity(): ConnectivitySnapshot
    fun wifi(connected: Boolean): WifiDetails
    fun wifiFeatures(): Map<WifiFeature, Boolean>
    fun mobileSignalDbm(): Int?
    fun mobileDataEnabled(): Boolean?
    fun networkRoaming(): Boolean?
    fun simCards(): GuardedValue<List<SimCard>>
    fun traffic(): TrafficSnapshot
}

@SuppressLint("MissingPermission")
class NetworkDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : NetworkDataSource {

    private val connectivityManager get() = context.getSystemService(ConnectivityManager::class.java)
    private val wifiManager get() = context.getSystemService(WifiManager::class.java)
    private val telephonyManager get() = context.getSystemService(TelephonyManager::class.java)

    override fun connectivity(): ConnectivitySnapshot = try {
        connectivityManager?.let(::readConnectivity) ?: DISCONNECTED
    } catch (_: Exception) {
        DISCONNECTED
    }

    @Suppress("DEPRECATION")
    private fun readConnectivity(cm: ConnectivityManager): ConnectivitySnapshot {
        val active = cm.activeNetwork
        val activeCaps = active?.let(cm::getNetworkCapabilities)
        // allNetworks is deprecated for callbacks, but a one-shot snapshot is what this screen needs.
        val allCaps = cm.allNetworks.mapNotNull(cm::getNetworkCapabilities)
        val vpn = (allCaps + listOfNotNull(activeCaps)).any { it.hasTransport(NetworkCapabilities.TRANSPORT_VPN) }
        val physical = listOfNotNull(activeCaps).plus(allCaps).firstOrNull { transportOf(it) != null }
        return ConnectivitySnapshot(
            connection = ConnectionInfo(
                transport = physical?.let(::transportOf),
                vpn = vpn,
                validated = activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
                metered = activeCaps?.let { !it.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) },
                downstreamKbps = activeCaps?.linkDownstreamBandwidthKbps?.takeIf { it > 0 },
                upstreamKbps = activeCaps?.linkUpstreamBandwidthKbps?.takeIf { it > 0 },
            ),
            link = active?.let(cm::getLinkProperties)?.let(::linkDetails),
            wifiConnected = allCaps.any { it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) },
            cellularConnected = allCaps.any { it.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) },
        )
    }

    private fun transportOf(caps: NetworkCapabilities): NetworkTransport? = when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.CELLULAR
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
        caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> NetworkTransport.BLUETOOTH
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> null
        else -> NetworkTransport.OTHER
    }

    private fun linkDetails(link: LinkProperties): LinkDetails {
        val addresses = link.linkAddresses.map { it.address }
        return LinkDetails(
            interfaceName = link.interfaceName,
            ipv4 = addresses.filterIsInstance<Inet4Address>().mapNotNull { it.hostAddress },
            ipv6 = addresses.filterIsInstance<Inet6Address>().mapNotNull { it.hostAddress?.substringBefore('%') },
            gateway = link.routes.firstOrNull { it.isDefaultRoute && it.gateway?.isAnyLocalAddress == false }
                ?.gateway?.hostAddress,
            dnsServers = link.dnsServers.mapNotNull { it.hostAddress },
            domains = link.domains?.ifBlank { null },
            privateDnsServer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) link.privateDnsServerName else null,
            mtu = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) link.mtu.takeIf { it > 0 } else null,
        )
    }

    // connectionInfo is deprecated on API 31 but still reports signal, speed, and frequency.
    @Suppress("DEPRECATION")
    override fun wifi(connected: Boolean): WifiDetails {
        val wm = wifiManager ?: return WifiDetails(enabled = null, connected = false)
        val enabled = runCatching { wm.isWifiEnabled }.getOrNull()
        if (!connected) return WifiDetails(enabled = enabled, connected = false)
        val info = runCatching { wm.connectionInfo }.getOrNull() ?: return WifiDetails(enabled, connected = true)
        return WifiDetails(
            enabled = enabled,
            connected = true,
            ssid = info.ssid?.removeSurrounding("\"")?.takeUnless { it.isBlank() || it == WifiManager.UNKNOWN_SSID },
            bssid = info.bssid?.takeUnless { it == DEFAULT_BSSID },
            rssiDbm = info.rssi.takeIf { it in MIN_RSSI..-1 },
            linkSpeedMbps = info.linkSpeed.takeIf { it > 0 },
            txLinkSpeedMbps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) info.txLinkSpeedMbps.takeIf { it > 0 } else null,
            rxLinkSpeedMbps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) info.rxLinkSpeedMbps.takeIf { it > 0 } else null,
            frequencyMhz = info.frequency.takeIf { it > 0 },
            standard = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) standard(info.wifiStandard) else null,
        )
    }

    private fun standard(value: Int): WifiStandard? = when (value) {
        ScanResult.WIFI_STANDARD_LEGACY -> WifiStandard.LEGACY
        ScanResult.WIFI_STANDARD_11N -> WifiStandard.N
        ScanResult.WIFI_STANDARD_11AC -> WifiStandard.AC
        ScanResult.WIFI_STANDARD_11AX -> WifiStandard.AX
        ScanResult.WIFI_STANDARD_11AD -> WifiStandard.AD
        WIFI_STANDARD_11BE -> WifiStandard.BE
        else -> null
    }

    override fun wifiFeatures(): Map<WifiFeature, Boolean> {
        val wm = wifiManager
        val pm = context.packageManager
        val sdk = Build.VERSION.SDK_INT
        fun check(minSdk: Int, read: () -> Boolean): Boolean =
            sdk >= minSdk && runCatching(read).getOrDefault(false)
        return mapOf(
            WifiFeature.BAND_5GHZ to check(0) { wm?.is5GHzBandSupported == true },
            WifiFeature.BAND_6GHZ to check(Build.VERSION_CODES.R) { wm?.is6GHzBandSupported == true },
            WifiFeature.BAND_60GHZ to check(Build.VERSION_CODES.S) { wm?.is60GHzBandSupported == true },
            WifiFeature.WIFI_6 to check(Build.VERSION_CODES.R) {
                wm?.isWifiStandardSupported(ScanResult.WIFI_STANDARD_11AX) == true
            },
            WifiFeature.WIFI_7 to check(Build.VERSION_CODES.TIRAMISU) {
                wm?.isWifiStandardSupported(WIFI_STANDARD_11BE) == true
            },
            WifiFeature.P2P to check(0) { pm.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT) },
            WifiFeature.AWARE to check(0) { pm.hasSystemFeature(PackageManager.FEATURE_WIFI_AWARE) },
            WifiFeature.RTT to check(Build.VERSION_CODES.P) { pm.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT) },
            WifiFeature.PASSPOINT to check(Build.VERSION_CODES.Q) {
                pm.hasSystemFeature(PackageManager.FEATURE_WIFI_PASSPOINT)
            },
            WifiFeature.WPA3 to check(Build.VERSION_CODES.Q) { wm?.isWpa3SaeSupported == true },
            WifiFeature.ENHANCED_OPEN to check(Build.VERSION_CODES.Q) { wm?.isEnhancedOpenSupported == true },
            WifiFeature.STA_AP_CONCURRENCY to check(Build.VERSION_CODES.R) { wm?.isStaApConcurrencySupported == true },
            WifiFeature.TDLS to check(0) { wm?.isTdlsSupported == true },
        )
    }

    override fun mobileSignalDbm(): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return runCatching {
            telephonyManager?.signalStrength?.cellSignalStrengths
                ?.map { it.dbm }
                ?.firstOrNull { it in MIN_CELL_DBM..-1 }
        }.getOrNull()
    }

    override fun mobileDataEnabled(): Boolean? = runCatching { telephonyManager?.isDataEnabled }.getOrNull()

    override fun networkRoaming(): Boolean? = runCatching { telephonyManager?.isNetworkRoaming }.getOrNull()

    override fun simCards(): GuardedValue<List<SimCard>> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return GuardedValue.NeedsPermission(Manifest.permission.READ_PHONE_STATE)
        }
        return try {
            val manager = context.getSystemService(SubscriptionManager::class.java)
                ?: return GuardedValue.Unavailable
            val cards = manager.activeSubscriptionInfoList.orEmpty().map { sub ->
                SimCard(
                    slot = sub.simSlotIndex + 1,
                    carrier = sub.carrierName?.toString()?.trim()?.ifEmpty { null },
                    displayName = sub.displayName?.toString()?.trim()?.ifEmpty { null },
                    countryIso = sub.countryIso?.uppercase()?.ifEmpty { null },
                    mcc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) sub.mccString else null,
                    mnc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) sub.mncString else null,
                    roaming = manager.isNetworkRoaming(sub.subscriptionId),
                )
            }.sortedBy { it.slot }
            GuardedValue.Available(cards)
        } catch (_: SecurityException) {
            GuardedValue.Restricted
        }
    }

    override fun traffic(): TrafficSnapshot = TrafficSnapshot(
        totalRxBytes = counter(TrafficStats.getTotalRxBytes()),
        totalTxBytes = counter(TrafficStats.getTotalTxBytes()),
        mobileRxBytes = counter(TrafficStats.getMobileRxBytes()),
        mobileTxBytes = counter(TrafficStats.getMobileTxBytes()),
    )

    private fun counter(value: Long): Long? = value.takeIf { it != TrafficStats.UNSUPPORTED.toLong() && it >= 0 }

    private companion object {
        val DISCONNECTED = ConnectivitySnapshot(ConnectionInfo(null, false, false, null, null, null), null, false, false)
        const val DEFAULT_BSSID = "02:00:00:00:00:00"
        const val MIN_RSSI = -127
        const val MIN_CELL_DBM = -150

        // ScanResult.WIFI_STANDARD_11BE is API 33; the value is stable.
        const val WIFI_STANDARD_11BE = 8
    }
}
