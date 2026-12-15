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

fun Context.openExternalUrl(url: String): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
        if (findActivity() == null) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    return runCatching {
        startActivity(intent)
        true
    }.getOrElse {
        copyTextToClipboard(label = url, text = url)
        false
    }
}

fun Context.openEmailClient(email: String): Boolean {
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:$email".toUri()).apply {
        if (findActivity() == null) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    return runCatching {
        startActivity(intent)
        true
    }.getOrElse {
        copyTextToClipboard(label = email, text = email)
        false
    }
}
