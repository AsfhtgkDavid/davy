package dev.daika.davy.core.ui.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.daika.davy.core.ui.R

fun Context.getAppVersionName(): String = runCatching {
    val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    packageInfo.versionName.orEmpty()
}.getOrDefault("")

@Composable
fun formatAppVersionLabel(versionName: String): String = if (versionName.isNotBlank()) {
    stringResource(R.string.settings_about_version_format, versionName)
} else {
    stringResource(R.string.app_name)
}
