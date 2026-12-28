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
    fun `project links cover all link types with non-blank fields`() {
        assertEquals(ProjectLinkType.entries, SupportProjectInfo.projectLinks.map { it.type })
        assertTrue(SupportProjectInfo.projectLinks.all { it.displayText.isNotBlank() && it.uri.isNotBlank() })
    }

    @Test
    fun `email link uri matches mailto scheme with display email`() {
        val emailLink = SupportProjectInfo.projectLinks.single { it.type == ProjectLinkType.EMAIL }
        assertEquals("mailto:${emailLink.displayText}", emailLink.uri)
    }

    @Test
    fun `project credits cover all credit types with non-blank fields`() {
        assertEquals(ProjectCreditType.entries, SupportProjectInfo.projectCredits.map { it.type })
        assertTrue(
            SupportProjectInfo.projectCredits.all {
                it.author.isNotBlank() && it.displayUrl.isNotBlank() && it.uri.isNotBlank()
            },
        )
    }
}
