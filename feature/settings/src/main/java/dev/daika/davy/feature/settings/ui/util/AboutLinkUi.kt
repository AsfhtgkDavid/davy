package dev.daika.davy.feature.settings.ui.util

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import dev.daika.davy.core.domain.model.ProjectCreditType
import dev.daika.davy.core.domain.model.ProjectLinkType
import dev.daika.davy.core.ui.R

internal val ProjectLinkType.icon: ImageVector
    get() = when (this) {
        ProjectLinkType.GITHUB -> Icons.Default.Code
        ProjectLinkType.ISSUES -> Icons.Default.BugReport
        ProjectLinkType.FDROID -> Icons.Default.Storefront
        ProjectLinkType.EMAIL -> Icons.Default.Email
        ProjectLinkType.LICENSE -> Icons.Default.Gavel
    }

@get:StringRes
internal val ProjectLinkType.titleRes: Int
    get() = when (this) {
        ProjectLinkType.GITHUB -> R.string.about_link_github_title
        ProjectLinkType.ISSUES -> R.string.about_link_issues_title
        ProjectLinkType.FDROID -> R.string.about_link_fdroid_title
        ProjectLinkType.EMAIL -> R.string.about_link_email_title
        ProjectLinkType.LICENSE -> R.string.about_link_license_title
    }

internal val ProjectCreditType.icon: ImageVector
    get() = when (this) {
        ProjectCreditType.APP_ICON -> Icons.Default.Palette
    }

@get:StringRes
internal val ProjectCreditType.titleRes: Int
    get() = when (this) {
        ProjectCreditType.APP_ICON -> R.string.about_credit_app_icon_title
    }
