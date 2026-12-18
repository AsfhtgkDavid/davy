package dev.daika.davy.core.domain.repository

fun interface PlayerSupportChecker {
    fun isUrlSupported(iframeUrl: String): Boolean
}
