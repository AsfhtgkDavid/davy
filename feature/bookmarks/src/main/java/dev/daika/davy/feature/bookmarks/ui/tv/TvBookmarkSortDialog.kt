package dev.daika.davy.feature.bookmarks.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.daika.davy.core.domain.model.BookmarkSortOrder
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.TvSelectableRow
import dev.daika.davy.core.ui.util.ifElse
import dev.daika.davy.core.ui.util.ignoreUnpairedSelectKeyUp
import dev.daika.davy.feature.bookmarks.ui.util.toDisplayTitle

@Composable
fun TvBookmarkSortDialog(
    currentSortOrder: BookmarkSortOrder,
    onSortSelected: (BookmarkSortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { initialFocusRequester.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    RoundedCornerShape(16.dp),
                )
                .padding(20.dp)
                .ignoreUnpairedSelectKeyUp(),
        ) {
            Text(
                text = stringResource(R.string.bookmarks_sort_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))

            BookmarkSortOrder.entries.forEach { order ->
                val isSelected = order == currentSortOrder
                TvSelectableRow(
                    text = order.toDisplayTitle(),
                    isSelected = isSelected,
                    onClick = { onSortSelected(order) },
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .ifElse(isSelected, Modifier.focusRequester(initialFocusRequester)),
                )
            }
        }
    }
}
