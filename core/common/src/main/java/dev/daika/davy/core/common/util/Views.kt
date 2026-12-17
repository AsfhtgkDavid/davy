package dev.daika.davy.core.common.util

private val VIEW_UNITS = listOf(
    1_000L to "K",
    1_000_000L to "M",
    1_000_000_000L to "B",
)

fun formatViews(views: Long): String {
    if (views <= 0L) return "0"
    if (views < 1_000L) return views.toString()

    var unitIndex = 0
    while (unitIndex < VIEW_UNITS.lastIndex && views >= VIEW_UNITS[unitIndex + 1].first) {
        unitIndex++
    }

    while (true) {
        val (divisor, suffix) = VIEW_UNITS[unitIndex]
        val isTopUnit = unitIndex == VIEW_UNITS.lastIndex

        if (views < divisor * 10L) {
            val step = divisor / 10L
            val tenths = roundHalfUpDiv(views, step)
            if (tenths >= 100L) {
                return "${tenths / 10L}$suffix"
            }
            val whole = tenths / 10L
            val frac = tenths % 10L
            return if (frac == 0L) "$whole$suffix" else "$whole.$frac$suffix"
        } else {
            val rounded = roundHalfUpDiv(views, divisor)
            if (!isTopUnit && rounded >= 1_000L) {
                unitIndex++
                continue
            }
            return "$rounded$suffix"
        }
    }
}

private fun roundHalfUpDiv(value: Long, divisor: Long): Long =
    value / divisor + if (value % divisor >= divisor / 2L) 1L else 0L
