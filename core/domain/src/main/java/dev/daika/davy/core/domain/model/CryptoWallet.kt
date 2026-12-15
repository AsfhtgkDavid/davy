package dev.daika.davy.core.domain.model

data class CryptoWallet(
    val symbol: String,
    val name: String,
    val address: String,
)

object SupportProjectInfo {
    val cryptoWallets: List<CryptoWallet> = listOf(
        CryptoWallet(
            symbol = "TON",
            name = "Toncoin",
            address = "UQD6fbJ73BmC7qPgoR_UrilSBu6kcBMPeNg-J9ZHlZOE1gFQ",
        ),
        CryptoWallet(
            symbol = "BTC",
            name = "Bitcoin",
            address = "bc1q5xmq99krq0vykhzpgc5upl5vzttfdl2feflf53",
        ),
        CryptoWallet(
            symbol = "ETH",
            name = "Ethereum",
            address = "0x87B0F2f291015Acd4a2A941cefE492F56E362d11",
        ),
        CryptoWallet(
            symbol = "XMR",
            name = "Monero",
            address = "8Bf41hGnngn1S8vHzaRuTg14VfowCWU1nLQUmWerudh11fSZVDGMuXu4qSmnpoCw8tWbKYBPc6KWEWHb1PvjNTy1Q4SUywR",
        ),
    )

    const val GITHUB_URL = "https://github.com/AsfhtgkDavid/davy"
    const val GITHUB_DISPLAY = "github.com/AsfhtgkDavid/davy"
    const val GITHUB_ISSUES_URL = "https://github.com/AsfhtgkDavid/davy/issues"
    const val GITHUB_ISSUES_DISPLAY = "github.com/AsfhtgkDavid/davy/issues"
    const val FDROID_URL = "https://f-droid.org/packages/dev.daika.davy/"
    const val FDROID_DISPLAY = "f-droid.org/packages/dev.daika.davy"
    const val LICENSE_NAME = "GNU AGPL v3.0"
    const val LICENSE_URL = "https://github.com/AsfhtgkDavid/davy/blob/main/LICENSE"
    const val CONTACT_EMAIL = "david@daika.dev"
    const val CONTACT_MAILTO_URI = "mailto:david@daika.dev"
}
