package dev.daika.davy.core.ui.util

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent

private const val DEFAULT_FILL_FRACTION_ALPHA = 0.18f

fun Modifier.handleDPadKeyEvents(
    onLeft: (() -> Unit)? = null,
    onRight: (() -> Unit)? = null,
    onEnter: (() -> Unit)? = null
) = onPreviewKeyEvent {
    when (it.nativeKeyEvent.keyCode) {
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_SYSTEM_NAVIGATION_LEFT -> {
            onLeft?.apply {
                if (it.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    invoke()
                    return@onPreviewKeyEvent true
                }
            }
        }

        KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT -> {
            onRight?.apply {
                if (it.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    invoke()
                    return@onPreviewKeyEvent true
                }
            }
        }

        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
            onEnter?.apply {
                if (it.nativeKeyEvent.action == KeyEvent.ACTION_UP) {
                    invoke()
                    return@onPreviewKeyEvent true
                }
            }
        }
    }

    false
}

/**
 * Used to apply modifiers conditionally.
 */
fun Modifier.ifElse(
    condition: () -> Boolean,
    ifTrueModifier: Modifier,
    ifFalseModifier: Modifier = Modifier
): Modifier = then(if (condition()) ifTrueModifier else ifFalseModifier)

/**
 * Used to apply modifiers conditionally.
 */
fun Modifier.ifElse(
    condition: Boolean,
    ifTrueModifier: Modifier,
    ifFalseModifier: Modifier = Modifier
): Modifier = ifElse({ condition }, ifTrueModifier, ifFalseModifier)

@Composable
fun Modifier.ignoreUnpairedSelectKeyUp(): Modifier {
    var hasSeenFreshKeyDown by remember { mutableStateOf(false) }

    return onPreviewKeyEvent { keyEvent ->
        val native = keyEvent.nativeKeyEvent
        val isSelectKey = native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                native.keyCode == KeyEvent.KEYCODE_ENTER ||
                native.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER

        if (!isSelectKey) return@onPreviewKeyEvent false

        when (native.action) {
            KeyEvent.ACTION_DOWN -> {
                if (native.repeatCount == 0) {
                    hasSeenFreshKeyDown = true
                    false
                } else {
                    !hasSeenFreshKeyDown
                }
            }

            KeyEvent.ACTION_UP -> {
                if (!hasSeenFreshKeyDown) {
                    true
                } else {
                    hasSeenFreshKeyDown = false
                    false
                }
            }

            else -> false
        }
    }
}

fun Modifier.fillFractionBackground(
    fraction: Float,
    color: Color,
    alpha: Float = DEFAULT_FILL_FRACTION_ALPHA,
): Modifier {
    val coercedFraction = fraction.coerceIn(0f, 1f)
    val fillColor = color.copy(alpha = color.alpha * alpha)
    return drawBehind {
        if (coercedFraction > 0f) {
            drawRect(
                color = fillColor,
                size = Size(
                    width = size.width * coercedFraction,
                    height = size.height,
                )
            )
        }
    }
}