package dev.daika.davy.core.domain.model

enum class ProjectLinkType {
    GITHUB,
    ISSUES,
    FDROID,
    EMAIL,
    LICENSE,
}

data class ProjectLink(
    val type: ProjectLinkType,
    val displayText: String,
    val uri: String,
)

enum class ProjectCreditType {
    APP_ICON,
}

data class ProjectCredit(
    val type: ProjectCreditType,
    val author: String,
    val displayUrl: String,
    val uri: String,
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

    private const val CONTACT_EMAIL = "david@daika.dev"

    val projectLinks: List<ProjectLink> = listOf(
        ProjectLink(
            type = ProjectLinkType.GITHUB,
            displayText = "github.com/AsfhtgkDavid/davy",
            uri = "https://github.com/AsfhtgkDavid/davy",
        ),
        ProjectLink(
            type = ProjectLinkType.ISSUES,
            displayText = "github.com/AsfhtgkDavid/davy/issues",
            uri = "https://github.com/AsfhtgkDavid/davy/issues",
        ),
        ProjectLink(
            type = ProjectLinkType.FDROID,
            displayText = "f-droid.org/packages/dev.daika.davy",
            uri = "https://f-droid.org/packages/dev.daika.davy/",
        ),
        ProjectLink(
            type = ProjectLinkType.EMAIL,
            displayText = CONTACT_EMAIL,
            uri = "mailto:$CONTACT_EMAIL",
        ),
        ProjectLink(
            type = ProjectLinkType.LICENSE,
            displayText = "GNU AGPL v3.0",
            uri = "https://github.com/AsfhtgkDavid/davy/blob/main/LICENSE",
        ),
    )

    val projectCredits: List<ProjectCredit> = listOf(
        ProjectCredit(
            type = ProjectCreditType.APP_ICON,
            author = "Sharon",
            displayUrl = "portfolio.avatheprophet.com",
            uri = "https://portfolio.avatheprophet.com",
        ),
    )
}
