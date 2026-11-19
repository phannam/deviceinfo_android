package vn.npstudio.deviceinfo.feature.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.text.UiText
import vn.npstudio.deviceinfo.domain.model.GuardedValue
import vn.npstudio.deviceinfo.domain.model.NetworkTransport
import vn.npstudio.deviceinfo.testing.sampleNetworkInfo

class NetworkRowMapperTest {

    @Test
    fun hero_wifi_showsSsidAndRssi() {
        val hero = NetworkRowMapper.hero(sampleNetworkInfo)

        assertEquals(R.drawable.ic_wifi, hero.badgeIcon)
        assertEquals(UiText.Joined(listOf(UiText.Dynamic("Home")), " · "), hero.subtitle)
        assertEquals(UiText.res(R.string.value_dbm, -55), hero.detail)
    }

    @Test
    fun hero_disconnectedWithVpn_showsOfflineBadgeAndVpn() {
        val info = sampleNetworkInfo.copy(connection = sampleNetworkInfo.connection.copy(transport = null, vpn = true))
        val hero = NetworkRowMapper.hero(info)

        assertEquals(R.drawable.ic_cloud_off, hero.badgeIcon)
        assertEquals(UiText.Joined(listOf(UiText.res(R.string.value_vpn)), " · "), hero.subtitle)
        assertNull(hero.detail)
    }

    @Test
    fun hero_cellular_usesOperatorAndMobileSignal() {
        val info = sampleNetworkInfo.copy(connection = sampleNetworkInfo.connection.copy(transport = NetworkTransport.CELLULAR))
        val hero = NetworkRowMapper.hero(info)

        assertEquals(R.drawable.ic_signal_cellular, hero.badgeIcon)
        assertEquals(UiText.Joined(listOf(UiText.Dynamic("Viettel")), " · "), hero.subtitle)
        assertEquals(UiText.res(R.string.value_dbm, -95), hero.detail)
    }

    @Test
    fun sections_oneSectionPerSim() {
        val sections = NetworkRowMapper.sections(sampleNetworkInfo)

        assertEquals(UiText.res(R.string.section_sim_n, 0), sections.last().title)
    }

    @Test
    fun sections_simPermissionMissing_showsPlaceholder() {
        val info = sampleNetworkInfo.copy(sims = GuardedValue.NeedsPermission("android.permission.READ_PHONE_STATE"))
        val last = NetworkRowMapper.sections(info).last()

        assertEquals(UiText.res(R.string.section_sim_cards), last.title)
        assertEquals(1, last.rows.size)
    }

    @Test
    fun sections_labelsUniquePerSection() {
        NetworkRowMapper.sections(sampleNetworkInfo).forEach { section ->
            val labels = section.rows.map { it.label }
            assertEquals(labels.distinct(), labels)
        }
    }
}
