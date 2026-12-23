package dev.daika.davy.feature.bookmarks.ui.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.domain.model.CategoryMutationResult
import dev.daika.davy.core.domain.model.CategoryValidationError
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.toDisplayMessage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileManageCategoriesSheet(
    categories: List<BookmarkCategory>,
    onCreateCategory: suspend (String) -> CategoryMutationResult,
    onRenameCategory: suspend (Long, String) -> CategoryMutationResult,
    onCountExclusiveBookmarks: suspend (Long) -> Int,
    onDeleteCategory: (Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var categoryToRename by remember { mutableStateOf<BookmarkCategory?>(null) }
    var categoryDeleteTarget by remember { mutableStateOf<Pair<BookmarkCategory, Int>?>(null) }
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.action_manage_categories),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (categories.isEmpty()) {
                Text(
                    text = stringResource(R.string.bookmarks_manage_categories_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(categories, key = { it.id }) { category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.bodyLarge,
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
                            IconButton(onClick = { categoryToRename = category }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.cd_rename_category),
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val exclusiveCount = onCountExclusiveBookmarks(category.id)
                                        categoryDeleteTarget = category to exclusiveCount
                                    }
                                }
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
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.action_create_category))
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showCreateDialog) {
        MobileCategoryNameDialog(
            title = stringResource(R.string.bookmarks_create_category_title),
            confirmLabel = stringResource(R.string.action_create),
            initialValue = "",
            onConfirm = onCreateCategory,
            onDismiss = { showCreateDialog = false },
        )
    }

    categoryToRename?.let { category ->
        MobileCategoryNameDialog(
            title = stringResource(R.string.bookmarks_rename_category_title),
            confirmLabel = stringResource(R.string.action_rename),
            initialValue = category.name,
            onConfirm = { newName -> onRenameCategory(category.id, newName) },
            onDismiss = { categoryToRename = null },
        )
    }

    categoryDeleteTarget?.let { (category, exclusiveCount) ->
        AlertDialog(
            onDismissRequest = { categoryDeleteTarget = null },
            title = { Text(text = stringResource(R.string.bookmarks_delete_category_title)) },
            text = {
                Text(text = deleteCategoryConfirmationText(category, exclusiveCount))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCategory(category.id)
                        categoryDeleteTarget = null
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryDeleteTarget = null }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun MobileCategoryNameDialog(
    title: String,
    confirmLabel: String,
    initialValue: String,
    onConfirm: suspend (String) -> CategoryMutationResult,
    onDismiss: () -> Unit,
) {
    var name by remember(initialValue) { mutableStateOf(initialValue) }
    var error by remember { mutableStateOf<CategoryValidationError?>(null) }
    val scope = rememberCoroutineScope()

    fun submit() {
        scope.launch {
            when (val result = onConfirm(name)) {
                is CategoryMutationResult.Success -> onDismiss()
                is CategoryMutationResult.Error -> error = result.error
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                singleLine = true,
                isError = error != null,
                label = { Text(text = stringResource(R.string.bookmarks_category_name_placeholder)) },
                supportingText = error?.let { err ->
                    {
                        Text(text = err.toDisplayMessage())
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = ::submit) {
                Text(text = confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun deleteCategoryConfirmationText(
    category: BookmarkCategory,
    exclusiveCount: Int,
): String = when {
    category.bookmarkCount == 0 -> stringResource(
        R.string.bookmarks_delete_category_message_empty,
        category.name,
    )

    exclusiveCount == 0 -> stringResource(
        R.string.bookmarks_delete_category_message_shared,
        category.name,
    )

    else -> pluralStringResource(
        R.plurals.bookmarks_delete_category_message_orphans,
        exclusiveCount,
        category.name,
        exclusiveCount,
    )
}
