package dev.daika.davy.core.common.util

private const val THOUSAND = 1_000L
private const val MILLION = 1_000_000L
private const val BILLION = 1_000_000_000L
private const val DECIMAL_BASE = 10L
private const val DECIMAL_CARRY_TENTHS = 100L

private val VIEW_UNITS = listOf(
    THOUSAND to "K",
    MILLION to "M",
    BILLION to "B",
)

fun formatViews(views: Long): String = when {
    views <= 0L -> "0"
    views < THOUSAND -> views.toString()
    else -> formatScaledViews(views)
}

private fun formatScaledViews(views: Long): String {
    var unitIndex = 0
    while (unitIndex < VIEW_UNITS.lastIndex && views >= VIEW_UNITS[unitIndex + 1].first) {
        unitIndex++
    }

    while (true) {
        val (divisor, suffix) = VIEW_UNITS[unitIndex]
        val isTopUnit = unitIndex == VIEW_UNITS.lastIndex

        if (views < divisor * DECIMAL_BASE) {
            return formatTenths(views, divisor, suffix)
        }

        val rounded = roundHalfUpDiv(views, divisor)
        if (!isTopUnit && rounded >= THOUSAND) {
            unitIndex++
            continue
        }
        return "$rounded$suffix"
    }
}

private fun formatTenths(views: Long, divisor: Long, suffix: String): String {
    val step = divisor / DECIMAL_BASE
    val tenths = roundHalfUpDiv(views, step)
    val whole = tenths / DECIMAL_BASE
    val frac = tenths % DECIMAL_BASE
    return if (tenths >= DECIMAL_CARRY_TENTHS || frac == 0L) {
        "$whole$suffix"
    } else {
        "$whole.$frac$suffix"
    }
}

private fun roundHalfUpDiv(value: Long, divisor: Long): Long =
    value / divisor + if (value % divisor >= divisor / 2L) 1L else 0L
