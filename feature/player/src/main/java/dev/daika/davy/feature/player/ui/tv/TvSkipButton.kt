package dev.daika.davy.feature.player.ui.tv

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.daika.davy.core.ui.R
import dev.daika.davy.feature.player.SkipSegment

@Composable
fun TvSkipButton(
    activeSegment: SkipSegment?,
    visible: Boolean,
    requestFocusWhenVisible: Boolean,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible || activeSegment == null) return

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(activeSegment, requestFocusWhenVisible) {
        if (requestFocusWhenVisible) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Button(
        onClick = onSkip,
        modifier = modifier.focusRequester(focusRequester),
        shape = ButtonDefaults.shape(RoundedCornerShape(8.dp)),
        colors = ButtonDefaults.colors(
            containerColor = Color.Black.copy(alpha = 0.75f),
            contentColor = Color.White,
            focusedContainerColor = MaterialTheme.colorScheme.primary,
            focusedContentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Text(text = stringResource(R.string.player_skip))
    }
}
