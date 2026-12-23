package dev.daika.davy.feature.bookmarks.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Category
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.Bookmark
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.TvAnimeItem
import dev.daika.davy.core.ui.component.TvBookmarkCategoriesDialog
import dev.daika.davy.core.ui.component.toDisplayTitle
import dev.daika.davy.feature.bookmarks.BookmarksScreenViewModel

@Composable
fun TvBookmarksScreen(
    onAnimeSelected: (Anime) -> Unit,
    bookmarksViewModel: BookmarksScreenViewModel = hiltViewModel(),
) {
    val uiState by bookmarksViewModel.uiState.collectAsStateWithLifecycle()
    var showSortDialog by remember { mutableStateOf(false) }
    var showManageCategories by remember { mutableStateOf(false) }
    var bookmarkForMenu by remember { mutableStateOf<Bookmark?>(null) }
    var bookmarkForCategoryEdit by remember { mutableStateOf<Bookmark?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.bookmarks_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { showSortDialog = true },
                    shape = ButtonDefaults.shape(RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.primary,
                        focusedContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.outline_sort_24),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = uiState.sortOrder.toDisplayTitle())
                }

                Button(
                    onClick = { showManageCategories = true },
                    shape = ButtonDefaults.shape(RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.primary,
                        focusedContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Category,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.action_manage_categories))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        TvCategoryTabsRow(
            categories = uiState.categories,
            selectedCategoryId = uiState.selectedCategoryId,
            onSelectCategory = bookmarksViewModel::selectCategory,
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (uiState.bookmarks.isEmpty()) {
            val isAllTab = uiState.selectedCategoryId == null
            TvBookmarksEmptyState(
                title = stringResource(
                    if (isAllTab) {
                        R.string.bookmarks_empty_title
                    } else {
                        R.string.bookmarks_empty_category_title
                    }
                ),
                subtitle = stringResource(
                    if (isAllTab) {
                        R.string.bookmarks_empty_subtitle
                    } else {
                        R.string.bookmarks_empty_category_subtitle
                    }
                ),
            )
        } else {
            TvBookmarksGrid(
                bookmarks = uiState.bookmarks,
                onAnimeSelected = onAnimeSelected,
                onBookmarkLongClick = { bookmarkForMenu = it },
            )
        }
    }

    if (showSortDialog) {
        TvBookmarkSortDialog(
            currentSortOrder = uiState.sortOrder,
            onSortSelected = {
                bookmarksViewModel.setSortOrder(it)
                showSortDialog = false
            },
            onDismiss = { showSortDialog = false },
        )
    }

    bookmarkForMenu?.let { bookmark ->
        TvBookmarkItemMenu(
            bookmark = bookmark,
            onOpen = { onAnimeSelected(bookmark.toAnime()) },
            onEditCategories = { bookmarkForCategoryEdit = bookmark },
            onRemove = { bookmarksViewModel.removeBookmark(bookmark.animeId) },
            onDismiss = { bookmarkForMenu = null },
        )
    }

    bookmarkForCategoryEdit?.let { bookmark ->
        TvBookmarkCategoriesDialog(
            animeTitle = bookmark.title,
            isBookmarked = true,
            categories = uiState.categories,
            initialSelectedCategoryIds = bookmark.categoryIds,
            onSave = { selectedIds ->
                bookmarksViewModel.saveBookmarkCategories(bookmark, selectedIds)
            },
            onRemoveBookmark = {
                bookmarksViewModel.removeBookmark(bookmark.animeId)
            },
            onCreateCategory = bookmarksViewModel::createCategory,
            onDismiss = { bookmarkForCategoryEdit = null },
        )
    }

    if (showManageCategories) {
        TvManageCategoriesDialog(
            categories = uiState.categories,
            onCreateCategory = bookmarksViewModel::createCategory,
            onRenameCategory = bookmarksViewModel::renameCategory,
            onCountExclusiveBookmarks = bookmarksViewModel::countExclusiveBookmarks,
            onDeleteCategory = bookmarksViewModel::deleteCategory,
            onDismiss = { showManageCategories = false },
        )
    }
}

@Composable
private fun TvCategoryTabsRow(
    categories: List<BookmarkCategory>,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all_tab") {
            TvCategoryChip(
                label = stringResource(R.string.bookmarks_tab_all),
                selected = selectedCategoryId == null,
                onClick = { onSelectCategory(null) },
                modifier = Modifier.focusProperties {
                    left = FocusRequester.Cancel
                },
            )
        }
        items(categories, key = { it.id }) { category ->
            TvCategoryChip(
                label = category.name,
                selected = selectedCategoryId == category.id,
                onClick = { onSelectCategory(category.id) },
            )
        }
    }
}

@Composable
private fun TvCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        modifier = modifier.onFocusChanged { isFocused = it.isFocused },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(20.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            focusedContainerColor = MaterialTheme.colorScheme.primary,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isFocused -> MaterialTheme.colorScheme.onPrimary
                selected -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun TvBookmarksGrid(
    bookmarks: List<Bookmark>,
    onAnimeSelected: (Anime) -> Unit,
    onBookmarkLongClick: (Bookmark) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnCount = remember(maxWidth) {
            maxOf(1, ((maxWidth + 8.dp) / 158.dp).toInt())
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            contentPadding = PaddingValues(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(
                items = bookmarks,
                key = { _, bookmark -> bookmark.animeId },
                contentType = { _, _ -> "TvBookmarkItem" },
            ) { index, bookmark ->
                TvAnimeItem(
                    index = index,
                    anime = bookmark.toAnime(),
                    onAnimeSelected = onAnimeSelected,
                    onLongClick = { onBookmarkLongClick(bookmark) },
                    modifier = Modifier.focusProperties {
                        left = if (index % columnCount == 0) {
                            FocusRequester.Cancel
                        } else {
                            FocusRequester.Default
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun TvBookmarksEmptyState(
    title: String,
    subtitle: String,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp),
        ) {
            Icon(
                imageVector = Icons.Default.BookmarkBorder,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
