package dev.daika.davy.feature.settings.ui.mobile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.util.hasNotificationPermission
import kotlinx.coroutines.launch

@Composable
internal fun rememberNotificationToggleHandler(
    snackbarHostState: SnackbarHostState,
    onNotificationsEnabledChanged: (Boolean) -> Unit,
): (Boolean) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val permissionDeniedMessage = stringResource(R.string.notification_permission_denied)
    val openSystemSettingsLabel = stringResource(R.string.action_open_system_settings)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onNotificationsEnabledChanged(true)
        } else {
            onNotificationsEnabledChanged(false)
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = permissionDeniedMessage,
                    actionLabel = openSystemSettingsLabel
                )
                if (result == SnackbarResult.ActionPerformed) {
                    openAppNotificationSettings(context)
                }
            }
        }
    }

    return { enabled ->
        if (!enabled) {
            onNotificationsEnabledChanged(false)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !context.hasNotificationPermission()) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onNotificationsEnabledChanged(true)
        }
    }
}

private fun openAppNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    runCatching { context.startActivity(intent) }
}
