package dev.daika.davy.core.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.daika.davy.core.domain.model.CryptoWallet
import dev.daika.davy.core.domain.model.SupportProjectInfo
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.util.ignoreUnpairedSelectKeyUp

private data class TvQrPreview(
    val title: String,
    val subtitle: String,
    val qrContent: String,
)

private data class TvAboutLinkItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val qrContent: String,
)

@Composable
fun TvSupportWelcomeDialog(
    onDismiss: () -> Unit,
) {
    var showWallets by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .ignoreUnpairedSelectKeyUp(),
        ) {
            AnimatedContent(
                targetState = showWallets,
                label = "tvWelcomeSupportStep",
            ) { walletsVisible ->
                if (!walletsVisible) {
                    TvWelcomeOverviewStep(
                        onSupportClick = { showWallets = true },
                        onContinueClick = onDismiss,
                    )
                } else {
                    TvWelcomeWalletsStep(
                        onBackClick = { showWallets = false },
                        onDoneClick = onDismiss,
                    )
                }
            }
        }
    }
}

@Composable
private fun TvWelcomeOverviewStep(
    onSupportClick: () -> Unit,
    onContinueClick: () -> Unit,
) {
    val continueFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { continueFocusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .width(540.dp)
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = stringResource(R.string.welcome_support_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Text(
            text = stringResource(R.string.welcome_support_body),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
        ) {
            TvDialogActionButton(
                text = stringResource(R.string.welcome_support_action_support),
                onClick = onSupportClick,
            )
            TvDialogActionButton(
                text = stringResource(R.string.welcome_support_action_continue),
                isPrimary = true,
                onClick = onContinueClick,
                modifier = Modifier.focusRequester(continueFocusRequester),
            )
        }
    }
}

@Composable
private fun TvWelcomeWalletsStep(
    onBackClick: () -> Unit,
    onDoneClick: () -> Unit,
) {
    val wallets = SupportProjectInfo.cryptoWallets
    var selectedWallet by remember { mutableStateOf(wallets.first()) }
    val firstWalletFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstWalletFocusRequester.requestFocus() }
    }

    Row(
        modifier = Modifier
            .width(780.dp)
            .padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1.2f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.welcome_support_wallets_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.welcome_support_wallets_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            wallets.forEachIndexed { index, wallet ->
                TvWalletItemCard(
                    wallet = wallet,
                    onFocused = { selectedWallet = wallet },
                    onClick = { selectedWallet = wallet },
                    modifier = if (index == 0) {
                        Modifier.focusRequester(firstWalletFocusRequester)
                    } else {
                        Modifier
                    },
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TvDialogActionButton(
                    text = stringResource(R.string.action_back),
                    onClick = onBackClick,
                )
                TvDialogActionButton(
                    text = stringResource(R.string.action_done),
                    isPrimary = true,
                    onClick = onDoneClick,
                )
            }
        }

        TvQrPreviewPanel(
            preview = selectedWallet.toQrPreview(),
            modifier = Modifier.weight(0.95f),
        )
    }
}

@Composable
fun TvAboutDialog(
    versionName: String,
    onDismiss: () -> Unit,
) {
    val wallets = SupportProjectInfo.cryptoWallets
    val links = listOf(
        TvAboutLinkItem(
            icon = Icons.Default.Code,
            title = stringResource(R.string.about_link_github_title),
            subtitle = SupportProjectInfo.GITHUB_DISPLAY,
            qrContent = SupportProjectInfo.GITHUB_URL,
        ),
        TvAboutLinkItem(
            icon = Icons.Default.BugReport,
            title = stringResource(R.string.about_link_issues_title),
            subtitle = SupportProjectInfo.GITHUB_ISSUES_DISPLAY,
            qrContent = SupportProjectInfo.GITHUB_ISSUES_URL,
        ),
        TvAboutLinkItem(
            icon = Icons.Default.Storefront,
            title = stringResource(R.string.about_link_fdroid_title),
            subtitle = SupportProjectInfo.FDROID_DISPLAY,
            qrContent = SupportProjectInfo.FDROID_URL,
        ),
        TvAboutLinkItem(
            icon = Icons.Default.Email,
            title = stringResource(R.string.about_link_email_title),
            subtitle = SupportProjectInfo.CONTACT_EMAIL,
            qrContent = SupportProjectInfo.CONTACT_MAILTO_URI,
        ),
        TvAboutLinkItem(
            icon = Icons.Default.Gavel,
            title = stringResource(R.string.about_link_license_title),
            subtitle = SupportProjectInfo.LICENSE_NAME,
            qrContent = SupportProjectInfo.LICENSE_URL,
        ),
    )

    var activeQr by remember { mutableStateOf(wallets.first().toQrPreview()) }
    val firstItemFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstItemFocusRequester.requestFocus() }
    }

    val versionLabel = if (versionName.isNotBlank()) {
        stringResource(R.string.settings_about_version_format, versionName)
    } else {
        stringResource(R.string.app_name)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Row(
            modifier = Modifier
                .width(820.dp)
                .heightIn(max = 520.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(24.dp)
                .ignoreUnpairedSelectKeyUp(),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_about_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = versionLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.about_section_support),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    itemsIndexed(wallets) { index, wallet ->
                        TvWalletItemCard(
                            wallet = wallet,
                            onFocused = { activeQr = wallet.toQrPreview() },
                            onClick = { activeQr = wallet.toQrPreview() },
                            modifier = if (index == 0) {
                                Modifier.focusRequester(firstItemFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.about_section_links),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    itemsIndexed(links) { _, link ->
                        TvLinkItemCard(
                            item = link,
                            onFocused = {
                                activeQr = TvQrPreview(
                                    title = link.title,
                                    subtitle = link.subtitle,
                                    qrContent = link.qrContent,
                                )
                            },
                            onClick = {
                                activeQr = TvQrPreview(
                                    title = link.title,
                                    subtitle = link.subtitle,
                                    qrContent = link.qrContent,
                                )
                            },
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        TvDialogActionButton(
                            text = stringResource(R.string.action_close),
                            isPrimary = true,
                            onClick = onDismiss,
                        )
                    }
                }
            }

            TvQrPreviewPanel(
                preview = activeQr,
                modifier = Modifier.weight(0.95f),
            )
        }
    }
}

@Composable
private fun TvWalletItemCard(
    wallet: CryptoWallet,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { if (it.isFocused) onFocused() },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.primary,
            focusedContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = wallet.symbol,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = wallet.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = wallet.address,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TvLinkItemCard(
    item: TvAboutLinkItem,
    onFocused: () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { if (it.isFocused) onFocused() },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.primary,
            focusedContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TvQrPreviewPanel(
    preview: TvQrPreview,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        QrCodeImage(
            content = preview.qrContent,
            label = preview.title,
            size = 200.dp,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = preview.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = preview.subtitle,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.support_tv_scan_qr_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TvDialogActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = ButtonDefaults.shape(RoundedCornerShape(10.dp)),
        colors = ButtonDefaults.colors(
            containerColor = if (isPrimary) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (isPrimary) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            focusedContainerColor = MaterialTheme.colorScheme.primary,
            focusedContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

private fun CryptoWallet.toQrPreview() = TvQrPreview(
    title = "$symbol · $name",
    subtitle = address,
    qrContent = address,
)
