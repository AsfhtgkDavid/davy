package dev.daika.davy.feature.home.ui.tv

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.daika.davy.core.domain.model.SupportProjectInfo
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.TvDialogActionButton
import dev.daika.davy.core.ui.component.TvQrPreviewPanel
import dev.daika.davy.core.ui.component.TvWalletItemCard
import dev.daika.davy.core.ui.component.toQrPreview
import dev.daika.davy.core.ui.util.ignoreUnpairedSelectKeyUp

@Composable
internal fun TvSupportWelcomeDialog(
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
                    onSelect = { selectedWallet = wallet },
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
