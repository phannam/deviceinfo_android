package vn.npstudio.deviceinfo.feature.network

import androidx.annotation.StringRes
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.domain.model.GuardedValue
import vn.npstudio.deviceinfo.domain.model.LinkDetails
import vn.npstudio.deviceinfo.domain.model.MobileDetails
import vn.npstudio.deviceinfo.domain.model.NetworkInfo
import vn.npstudio.deviceinfo.domain.model.NetworkTransport
import vn.npstudio.deviceinfo.domain.model.SimCard
import vn.npstudio.deviceinfo.domain.model.TrafficSnapshot
import vn.npstudio.deviceinfo.domain.model.WifiDetails
import vn.npstudio.deviceinfo.domain.model.WifiFeature
import vn.npstudio.deviceinfo.domain.model.WifiStandard
import vn.npstudio.deviceinfo.feature.device.DeviceRowMapper
import vn.npstudio.deviceinfo.ui.format.ValueFormatter
import vn.npstudio.deviceinfo.ui.list.FeatureUiModel
import vn.npstudio.deviceinfo.ui.list.HeroUiModel
import vn.npstudio.deviceinfo.ui.list.InfoRowUiModel
import vn.npstudio.deviceinfo.ui.list.InfoSection
import vn.npstudio.deviceinfo.ui.list.reportRows

object NetworkRowMapper {

    fun sections(info: NetworkInfo): List<InfoSection> = listOf(
        InfoSection(R.string.section_traffic, R.drawable.ic_swap_vert, trafficRows(info.traffic)),
        InfoSection(R.string.section_connection, R.drawable.ic_lan, connectionRows(info)),
        InfoSection(R.string.section_wifi, R.drawable.ic_wifi, wifiRows(info.wifi), features = wifiFeatures(info.wifi)),
        InfoSection(R.string.section_mobile_data, R.drawable.ic_signal_cellular, mobileRows(info.mobile)),
    ) + simSections(info.sims)

    fun map(info: NetworkInfo): List<InfoRowUiModel> = sections(info).reportRows()

    /** Active transport, its name (SSID or operator and network type), VPN, and signal strength. */
    fun hero(info: NetworkInfo): HeroUiModel {
        val transport = info.connection.transport
        val name: String? = when (transport) {
            NetworkTransport.WIFI -> info.wifi.ssid
            NetworkTransport.CELLULAR -> listOfNotNull(
                info.mobile.telephony.networkOperator,
                (info.mobile.telephony.networkType as? GuardedValue.Available)?.value,
            ).joinToString(" · ").ifEmpty { null }
            else -> null
        }
        val subtitle = listOfNotNull(
            name?.let(UiText::Dynamic),
            UiText.res(R.string.value_vpn).takeIf { info.connection.vpn },
        )
        val signal = when (transport) {
            NetworkTransport.WIFI -> info.wifi.rssiDbm
            NetworkTransport.CELLULAR -> info.mobile.signalDbm
            else -> null
        }
        return HeroUiModel(
            badgeIcon = when (transport) {
                NetworkTransport.WIFI -> R.drawable.ic_wifi
                NetworkTransport.CELLULAR -> R.drawable.ic_signal_cellular
                null -> R.drawable.ic_cloud_off
                else -> R.drawable.ic_lan
            },
            title = UiText.res(transportRes(transport)),
            subtitle = if (subtitle.isEmpty()) null else UiText.Joined(subtitle, " · "),
            detail = signal?.let { UiText.res(R.string.value_dbm, it) },
        )
    }

    /** Non-mobile is total minus mobile; each share row shows its part of the total as progress. */
    private fun trafficRows(traffic: TrafficSnapshot): List<InfoRowUiModel> {
        val totalRx = traffic.totalRxBytes
        val totalTx = traffic.totalTxBytes
        if (totalRx == null || totalTx == null) {
            return listOf(InfoRowUiModel(R.string.label_traffic_total, ValueFormatter.unavailable))
        }
        val mobileRx = traffic.mobileRxBytes ?: 0L
        val mobileTx = traffic.mobileTxBytes ?: 0L
        val total = totalRx + totalTx
        return listOf(
            shareRow(
                R.string.label_traffic_non_mobile,
                (totalRx - mobileRx).coerceAtLeast(0),
                (totalTx - mobileTx).coerceAtLeast(0),
                total,
            ),
            shareRow(R.string.label_traffic_mobile, mobileRx, mobileTx, total),
            InfoRowUiModel(
                R.string.label_traffic_total,
                UiText.res(
                    R.string.value_traffic_total,
                    ValueFormatter.bytes(total),
                    ValueFormatter.bytes(totalRx),
                    ValueFormatter.bytes(totalTx),
                ),
            ),
        )
    }

    private fun shareRow(@StringRes label: Int, rx: Long, tx: Long, total: Long): InfoRowUiModel {
        val share = if (total > 0) (rx + tx) * 100f / total else 0f
        return InfoRowUiModel(
            label,
            UiText.res(
                R.string.value_traffic_share,
                ValueFormatter.bytes(rx + tx),
                UiText.res(R.string.value_percent_decimal, share),
                ValueFormatter.bytes(rx),
                ValueFormatter.bytes(tx),
            ),
            progress = kotlin.math.round(share).toInt().coerceIn(0, 100),
        )
    }

    private fun connectionRows(info: NetworkInfo): List<InfoRowUiModel> {
        val connection = info.connection
        val connected = connection.transport != null
        val status = when {
            !connected -> R.string.value_not_connected
            connection.validated -> R.string.value_connected
            else -> R.string.value_connected_no_internet
        }
        val bandwidth = connection.downstreamKbps?.let { down ->
            UiText.res(R.string.value_bandwidth, speed(down), connection.upstreamKbps?.let(::speed) ?: ValueFormatter.unavailable)
        }
        return listOfNotNull(
            InfoRowUiModel(R.string.label_net_status, UiText.res(status)),
            InfoRowUiModel(R.string.label_net_type, UiText.res(transportRes(connection.transport))),
            InfoRowUiModel(R.string.label_net_vpn, ValueFormatter.yesNo(connection.vpn)),
            connection.metered?.takeIf { connected }?.let { InfoRowUiModel(R.string.label_net_metered, ValueFormatter.yesNo(it)) },
            bandwidth?.let { InfoRowUiModel(R.string.label_net_bandwidth, it) },
        ) + info.link?.let(::linkRows).orEmpty()
    }

    private fun linkRows(link: LinkDetails): List<InfoRowUiModel> = listOfNotNull(
        link.interfaceName?.let { InfoRowUiModel(R.string.label_net_interface, UiText.Dynamic(it)) },
        lines(R.string.label_net_ipv4, link.ipv4),
        lines(R.string.label_net_ipv6, link.ipv6),
        link.gateway?.let { InfoRowUiModel(R.string.label_net_gateway, UiText.Dynamic(it)) },
        lines(R.string.label_net_dns, link.dnsServers),
        link.privateDnsServer?.let { InfoRowUiModel(R.string.label_net_private_dns, UiText.Dynamic(it)) },
        link.domains?.let { InfoRowUiModel(R.string.label_net_domains, UiText.Dynamic(it)) },
        link.mtu?.let { InfoRowUiModel(R.string.label_net_mtu, ValueFormatter.number(it)) },
    )

    private fun wifiRows(wifi: WifiDetails): List<InfoRowUiModel> {
        val status = when {
            wifi.connected -> R.string.value_connected
            wifi.enabled == false -> R.string.value_wifi_off
            else -> R.string.value_not_connected
        }
        val statusRow = InfoRowUiModel(R.string.label_wifi_status, UiText.res(status))
        if (!wifi.connected) return listOf(statusRow)
        val frequency = wifi.frequencyMhz
        return listOfNotNull(
            statusRow,
            InfoRowUiModel(R.string.label_wifi_ssid, wifi.ssid?.let(UiText::Dynamic) ?: UiText.res(R.string.value_ssid_hidden)),
            wifi.bssid?.let { InfoRowUiModel(R.string.label_wifi_bssid, UiText.Dynamic(it)) },
            wifi.rssiDbm?.let { InfoRowUiModel(R.string.label_wifi_signal, UiText.res(R.string.value_dbm, it)) },
            wifi.linkSpeedMbps?.let { InfoRowUiModel(R.string.label_wifi_link_speed, linkSpeed(it, wifi)) },
            frequency?.let {
                val band = WifiChannels.band(it)
                InfoRowUiModel(
                    R.string.label_wifi_frequency,
                    if (band == null) {
                        UiText.res(R.string.value_frequency_mhz, it.toLong())
                    } else {
                        UiText.res(R.string.value_wifi_frequency, it, band)
                    },
                )
            },
            frequency?.let(WifiChannels::channel)?.let { InfoRowUiModel(R.string.label_wifi_channel, ValueFormatter.number(it)) },
            wifi.standard?.let { InfoRowUiModel(R.string.label_wifi_standard, UiText.res(standardRes(it))) },
        )
    }

    private fun linkSpeed(mbps: Int, wifi: WifiDetails): UiText {
        val tx = wifi.txLinkSpeedMbps
        val rx = wifi.rxLinkSpeedMbps
        return if (tx != null && rx != null) {
            UiText.res(R.string.value_link_speed_tx_rx, mbps, tx, rx)
        } else {
            UiText.res(R.string.value_mbps, mbps)
        }
    }

    private fun wifiFeatures(wifi: WifiDetails): List<FeatureUiModel> = wifi.features.map { (feature, supported) ->
        FeatureUiModel(UiText.res(featureRes(feature)), supported)
    }

    private fun mobileRows(mobile: MobileDetails): List<InfoRowUiModel> = with(mobile.telephony) {
        listOfNotNull(
            InfoRowUiModel(
                R.string.label_mobile_status,
                UiText.res(if (mobile.connected) R.string.value_connected else R.string.value_not_connected),
            ),
            InfoRowUiModel(R.string.label_mobile_data, ValueFormatter.onOff(mobile.dataEnabled)),
            InfoRowUiModel(R.string.label_mobile_multi_sim, ValueFormatter.supported(simSlots?.let { it > 1 })),
            InfoRowUiModel(R.string.label_device_sim_slots, simSlots?.let(ValueFormatter::number) ?: ValueFormatter.unavailable),
            InfoRowUiModel(R.string.label_device_phone_type, UiText.res(DeviceRowMapper.phoneTypeRes(phoneType))),
            InfoRowUiModel(R.string.label_device_network_operator, ValueFormatter.text(networkOperator)),
            InfoRowUiModel(R.string.label_device_sim_operator, ValueFormatter.text(simOperator)),
            DeviceRowMapper.guardedRow(R.string.label_device_network_type, networkType),
            InfoRowUiModel(R.string.label_mobile_roaming, ValueFormatter.yesNo(mobile.roaming)),
            mobile.signalDbm?.let { InfoRowUiModel(R.string.label_mobile_signal, UiText.res(R.string.value_dbm, it)) },
        )
    }

    private fun simSections(sims: GuardedValue<List<SimCard>>): List<InfoSection> {
        val placeholder = when (sims) {
            is GuardedValue.Available -> if (sims.value.isEmpty()) {
                InfoRowUiModel(R.string.label_sim_info, UiText.res(R.string.value_no_sim))
            } else {
                return sims.value.map(::simSection)
            }
            is GuardedValue.NeedsPermission -> DeviceRowMapper.guardedRow(R.string.label_sim_info, GuardedValue.NeedsPermission(sims.permission))
            GuardedValue.Restricted -> DeviceRowMapper.guardedRow(R.string.label_sim_info, GuardedValue.Restricted)
            GuardedValue.Unavailable -> DeviceRowMapper.guardedRow(R.string.label_sim_info, GuardedValue.Unavailable)
        }
        return listOf(InfoSection(R.string.section_sim_cards, R.drawable.ic_sim_card, listOf(placeholder)))
    }

    private fun simSection(sim: SimCard): InfoSection = InfoSection(
        title = UiText.res(R.string.section_sim_n, sim.slot),
        icon = R.drawable.ic_sim_card,
        rows = listOfNotNull(
            InfoRowUiModel(R.string.label_sim_carrier, ValueFormatter.text(sim.carrier)),
            sim.displayName?.takeIf { it != sim.carrier }?.let { InfoRowUiModel(R.string.label_sim_display_name, UiText.Dynamic(it)) },
            InfoRowUiModel(R.string.label_sim_country, ValueFormatter.text(sim.countryIso)),
            if (sim.mcc != null && sim.mnc != null) {
                InfoRowUiModel(R.string.label_sim_mcc_mnc, UiText.Dynamic("${sim.mcc} / ${sim.mnc}"))
            } else {
                null
            },
            InfoRowUiModel(R.string.label_mobile_roaming, ValueFormatter.yesNo(sim.roaming)),
        ),
    )

    private fun lines(@StringRes label: Int, values: List<String>): InfoRowUiModel? =
        values.takeIf { it.isNotEmpty() }?.let { InfoRowUiModel(label, UiText.Dynamic(it.joinToString("\n"))) }

    private fun speed(kbps: Int): UiText =
        if (kbps >= 1_000) UiText.res(R.string.value_mbps, kbps / 1_000) else UiText.res(R.string.value_kbps, kbps)

    @StringRes
    private fun transportRes(transport: NetworkTransport?): Int = when (transport) {
        null -> R.string.value_not_connected
        NetworkTransport.WIFI -> R.string.value_transport_wifi
        NetworkTransport.CELLULAR -> R.string.value_transport_cellular
        NetworkTransport.ETHERNET -> R.string.value_transport_ethernet
        NetworkTransport.BLUETOOTH -> R.string.value_transport_bluetooth
        NetworkTransport.OTHER -> R.string.value_transport_other
    }

    @StringRes
    private fun standardRes(standard: WifiStandard): Int = when (standard) {
        WifiStandard.LEGACY -> R.string.value_wifi_standard_legacy
        WifiStandard.N -> R.string.value_wifi_standard_n
        WifiStandard.AC -> R.string.value_wifi_standard_ac
        WifiStandard.AX -> R.string.value_wifi_standard_ax
        WifiStandard.AD -> R.string.value_wifi_standard_ad
        WifiStandard.BE -> R.string.value_wifi_standard_be
    }

    @StringRes
    private fun featureRes(feature: WifiFeature): Int = when (feature) {
        WifiFeature.BAND_5GHZ -> R.string.feature_wifi_5ghz
        WifiFeature.BAND_6GHZ -> R.string.feature_wifi_6ghz
        WifiFeature.BAND_60GHZ -> R.string.feature_wifi_60ghz
        WifiFeature.WIFI_6 -> R.string.feature_wifi_6
        WifiFeature.WIFI_7 -> R.string.feature_wifi_7
        WifiFeature.P2P -> R.string.feature_wifi_p2p
        WifiFeature.AWARE -> R.string.feature_wifi_aware
        WifiFeature.RTT -> R.string.feature_wifi_rtt
        WifiFeature.PASSPOINT -> R.string.feature_wifi_passpoint
        WifiFeature.WPA3 -> R.string.feature_wifi_wpa3
        WifiFeature.ENHANCED_OPEN -> R.string.feature_wifi_enhanced_open
        WifiFeature.STA_AP_CONCURRENCY -> R.string.feature_wifi_sta_ap
        WifiFeature.TDLS -> R.string.feature_wifi_tdls
    }
}
