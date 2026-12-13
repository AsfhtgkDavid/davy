package dev.daika.davy.core.domain.model

data class NotificationSettings(
    val enabled: Boolean = false,
    val autoNotifyAllOngoing: Boolean = true,
)
