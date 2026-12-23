package dev.daika.davy.feature.bookmarks.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.domain.model.CategoryMutationResult
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.TvCategoryNameDialog
import dev.daika.davy.core.ui.util.ifElse
import dev.daika.davy.core.ui.util.ignoreUnpairedSelectKeyUp
import dev.daika.davy.feature.bookmarks.ui.util.CategoryDeleteTarget
import dev.daika.davy.feature.bookmarks.ui.util.deleteCategoryConfirmationText
import kotlinx.coroutines.launch

@Composable
fun TvManageCategoriesDialog(
    categories: List<BookmarkCategory>,
    onCreateCategory: suspend (String) -> CategoryMutationResult,
    onRenameCategory: suspend (Long, String) -> CategoryMutationResult,
    onCountExclusiveBookmarks: suspend (Long) -> Int,
    onDeleteCategory: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var categoryToRename by remember { mutableStateOf<BookmarkCategory?>(null) }
    var categoryDeleteTarget by remember { mutableStateOf<CategoryDeleteTarget?>(null) }
    val initialFocusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        runCatching { initialFocusRequester.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(460.dp)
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
                text = stringResource(R.string.action_manage_categories),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (categories.isEmpty()) {
                Text(
                    text = stringResource(R.string.bookmarks_manage_categories_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(categories, key = { _, item -> item.id }) { index, category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.bookmarks_category_count,
                                        category.bookmarkCount,
                                        category.bookmarkCount,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            IconButton(
                                onClick = { categoryToRename = category },
                                modifier = Modifier.ifElse(
                                    index == 0,
                                    Modifier.focusRequester(initialFocusRequester),
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.cd_rename_category),
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val exclusiveCount = onCountExclusiveBookmarks(category.id)
                                        categoryDeleteTarget = CategoryDeleteTarget(category, exclusiveCount)
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_category),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .ifElse(categories.isEmpty(), Modifier.focusRequester(initialFocusRequester)),
                shape = ButtonDefaults.shape(RoundedCornerShape(8.dp)),
                colors = ButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    focusedContainerColor = MaterialTheme.colorScheme.primary,
                    focusedContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.action_create_category))
                }
            }
        }
    }

    if (showCreateDialog) {
        TvCategoryNameDialog(
            title = stringResource(R.string.bookmarks_create_category_title),
            confirmLabel = stringResource(R.string.action_create),
            initialValue = "",
            onConfirm = onCreateCategory,
            onSuccess = {},
            onDismiss = { showCreateDialog = false },
        )
    }

    categoryToRename?.let { category ->
        TvCategoryNameDialog(
            title = stringResource(R.string.bookmarks_rename_category_title),
            confirmLabel = stringResource(R.string.action_rename),
            initialValue = category.name,
            onConfirm = { newName -> onRenameCategory(category.id, newName) },
            onSuccess = {},
            onDismiss = { categoryToRename = null },
        )
    }

    categoryDeleteTarget?.let { (category, exclusiveCount) ->
        TvDeleteCategoryConfirmDialog(
            category = category,
            exclusiveCount = exclusiveCount,
            onConfirmDelete = {
                onDeleteCategory(category.id)
                categoryDeleteTarget = null
            },
            onDismiss = { categoryDeleteTarget = null },
        )
    }
}

@Composable
private fun TvDeleteCategoryConfirmDialog(
    category: BookmarkCategory,
    exclusiveCount: Int,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancelFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { cancelFocusRequester.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                    RoundedCornerShape(16.dp),
                )
                .padding(20.dp)
                .ignoreUnpairedSelectKeyUp(),
        ) {
            Text(
                text = stringResource(R.string.bookmarks_delete_category_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = deleteCategoryConfirmationText(category, exclusiveCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.focusRequester(cancelFocusRequester),
                    shape = ButtonDefaults.shape(RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.primary,
                        focusedContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }

                Button(
                    onClick = onConfirmDelete,
                    shape = ButtonDefaults.shape(RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                        focusedContainerColor = MaterialTheme.colorScheme.error,
                        focusedContentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(text = stringResource(R.string.action_delete))
                }
            }
        }
    }
}
