package dev.daika.davy.feature.bookmarks.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.daika.davy.core.domain.model.Bookmark
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.TvMenuActionButton
import dev.daika.davy.core.ui.util.ignoreUnpairedSelectKeyUp

@Composable
fun TvBookmarkItemMenu(
    bookmark: Bookmark,
    onOpen: () -> Unit,
    onEditCategories: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val firstItemFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstItemFocusRequester.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(20.dp)
                .ignoreUnpairedSelectKeyUp(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = bookmark.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            TvMenuActionButton(
                text = stringResource(R.string.action_open),
                icon = Icons.Default.PlayArrow,
                onClick = {
                    onDismiss()
                    onOpen()
                },
                modifier = Modifier.focusRequester(firstItemFocusRequester),
            )

            TvMenuActionButton(
                text = stringResource(R.string.action_edit_categories),
                icon = Icons.Default.Edit,
                onClick = {
                    onDismiss()
                    onEditCategories()
                },
            )

            TvMenuActionButton(
                text = stringResource(R.string.action_remove_from_bookmarks),
                icon = Icons.Default.DeleteOutline,
                isDestructive = true,
                onClick = {
                    onRemove()
                    onDismiss()
                },
            )
        }
    }
}
