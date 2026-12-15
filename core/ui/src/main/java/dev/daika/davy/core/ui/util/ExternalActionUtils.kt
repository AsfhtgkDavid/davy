package dev.daika.davy.core.ui.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

fun Context.copyTextToClipboard(label: String, text: String) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun Context.openExternalUrl(url: String): Boolean = launchIntentOrCopyFallback(
    intent = Intent(Intent.ACTION_VIEW, url.toUri()),
    fallbackLabel = url,
    fallbackText = url,
)

fun Context.openEmailClient(email: String): Boolean = launchIntentOrCopyFallback(
    intent = Intent(Intent.ACTION_SENDTO, "mailto:$email".toUri()),
    fallbackLabel = email,
    fallbackText = email,
)

private fun Context.launchIntentOrCopyFallback(
    intent: Intent,
    fallbackLabel: String,
    fallbackText: String,
): Boolean {
    if (findActivity() == null) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        startActivity(intent)
        true
    }.getOrElse {
        copyTextToClipboard(label = fallbackLabel, text = fallbackText)
        false
    }
}
