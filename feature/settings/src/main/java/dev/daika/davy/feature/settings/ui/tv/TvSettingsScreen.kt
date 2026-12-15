package dev.daika.davy.feature.settings.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.TvAboutDialog
import dev.daika.davy.core.ui.util.getAppVersionName

@Composable
fun TvSettingsScreen(
    onSwitchModeClicked: () -> Unit,
) {
    val firstItemFocusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    val versionName = remember(context) { context.getAppVersionName() }
    val aboutSubtitle = if (versionName.isNotBlank()) {
        stringResource(R.string.settings_about_version_format, versionName)
    } else {
        stringResource(R.string.app_name)
    }
    var showAboutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { firstItemFocusRequester.requestFocus() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 48.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        item {
            TvSettingsSectionHeader(title = stringResource(R.string.settings_section_interface))
        }

        item {
            TvSettingsActionCard(
                icon = Icons.Default.PhoneAndroid,
                title = stringResource(R.string.settings_switch_to_mobile_title),
                subtitle = stringResource(R.string.settings_switch_to_mobile_subtitle),
                onClick = onSwitchModeClicked,
                modifier = Modifier.focusRequester(firstItemFocusRequester)
            )
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            TvSettingsSectionHeader(title = stringResource(R.string.settings_section_notifications))
        }

        item {
            TvSettingsActionCard(
                icon = Icons.Default.NotificationsOff,
                title = stringResource(R.string.settings_tv_notifications_unavailable_title),
                subtitle = stringResource(R.string.settings_tv_notifications_unavailable_subtitle),
                enabled = false,
                onClick = {}
            )
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            TvSettingsSectionHeader(title = stringResource(R.string.settings_section_about))
        }

        item {
            TvSettingsActionCard(
                icon = Icons.Default.Info,
                title = stringResource(R.string.settings_about_title),
                subtitle = aboutSubtitle,
                onClick = { showAboutDialog = true }
            )
        }
    }

    if (showAboutDialog) {
        TvAboutDialog(
            versionName = versionName,
            onDismiss = { showAboutDialog = false },
        )
    }
}

@Composable
private fun TvSettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun TvSettingsActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(0.75f),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.primary,
            focusedContentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
