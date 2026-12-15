package dev.daika.davy.core.ui.util

import dev.daika.davy.core.domain.model.SupportProjectInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeGeneratorTest {

    @Test
    fun `encodeMatrix generates valid QR for all wallets and links`() {
        val payloads = SupportProjectInfo.cryptoWallets.map { it.address } + listOf(
            SupportProjectInfo.GITHUB_URL,
            SupportProjectInfo.GITHUB_ISSUES_URL,
            SupportProjectInfo.FDROID_URL,
            SupportProjectInfo.LICENSE_URL,
            SupportProjectInfo.CONTACT_MAILTO_URI,
        )

        payloads.forEach { payload ->
            val matrix = QrCodeGenerator.encodeMatrix(payload, sizePx = 128)
            assertNotNull("Expected matrix for $payload", matrix)
            requireNotNull(matrix)
            assertEquals(128, matrix.width)
            assertEquals(128, matrix.height)
            assertEquals(128 * 128, matrix.pixels.size)
            assertTrue(
                "Expected both dark and light modules for $payload",
                matrix.pixels.distinct().size == 2,
            )
        }
    }

    @Test
    fun `encodeMatrix returns null for blank content or invalid size`() {
        assertNull(QrCodeGenerator.encodeMatrix("", sizePx = 128))
        assertNull(QrCodeGenerator.encodeMatrix("   ", sizePx = 128))
        assertNull(QrCodeGenerator.encodeMatrix("test", sizePx = 0))
        assertNull(QrCodeGenerator.encodeMatrix("test", sizePx = -10))
    }
}
