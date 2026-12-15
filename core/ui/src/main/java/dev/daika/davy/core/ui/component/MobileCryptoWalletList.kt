package dev.daika.davy.core.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.daika.davy.core.domain.model.CryptoWallet
import dev.daika.davy.core.domain.model.SupportProjectInfo
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.util.copyTextToClipboard
import kotlinx.coroutines.delay

@Composable
fun MobileCryptoWalletList(
    wallets: List<CryptoWallet> = SupportProjectInfo.cryptoWallets,
) {
    val context = LocalContext.current
    var copiedSymbol by remember { mutableStateOf<String?>(null) }
    var expandedQrSymbol by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedSymbol) {
        if (copiedSymbol != null) {
            delay(2000)
            copiedSymbol = null
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        wallets.forEach { wallet ->
            val isCopied = copiedSymbol == wallet.symbol
            val isQrExpanded = expandedQrSymbol == wallet.symbol

            MobileCryptoWalletCard(
                wallet = wallet,
                isCopied = isCopied,
                isQrExpanded = isQrExpanded,
                onCopyClick = {
                    context.copyTextToClipboard(label = wallet.symbol, text = wallet.address)
                    copiedSymbol = wallet.symbol
                },
                onToggleQrClick = {
                    expandedQrSymbol = if (isQrExpanded) null else wallet.symbol
                },
            )
        }
    }
}

@Composable
private fun MobileCryptoWalletCard(
    wallet: CryptoWallet,
    isCopied: Boolean,
    isQrExpanded: Boolean,
    onCopyClick: () -> Unit,
    onToggleQrClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onCopyClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = if (isCopied) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = wallet.symbol,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = wallet.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )

                if (isCopied) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.support_wallet_copied),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_address),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = onToggleQrClick,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = if (isQrExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.QrCode2,
                        contentDescription = stringResource(
                            if (isQrExpanded) R.string.cd_hide_qr else R.string.cd_show_qr
                        ),
                        tint = if (isQrExpanded) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = wallet.address,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (isQrExpanded) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
            )

            AnimatedVisibility(visible = isQrExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    QrCodeImage(
                        content = wallet.address,
                        label = wallet.name,
                        size = 176.dp,
                    )
                }
            }
        }
    }
}
