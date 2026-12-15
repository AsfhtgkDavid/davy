package dev.daika.davy.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportProjectInfoTest {

    @Test
    fun `crypto wallets contain TON, BTC, ETH, XMR with non-blank addresses`() {
        val symbols = SupportProjectInfo.cryptoWallets.map { it.symbol }
        assertEquals(listOf("TON", "BTC", "ETH", "XMR"), symbols)
        assertTrue(SupportProjectInfo.cryptoWallets.all { it.name.isNotBlank() && it.address.isNotBlank() })
    }

    @Test
    fun `contact mailto matches contact email`() {
        assertEquals("mailto:${SupportProjectInfo.CONTACT_EMAIL}", SupportProjectInfo.CONTACT_MAILTO_URI)
    }
}
