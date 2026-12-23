package dev.daika.davy.feature.bookmarks.ui.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.Bookmark
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.domain.model.BookmarkSortOrder
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.EmptyState
import dev.daika.davy.core.ui.component.MobileBaseAnimeCard
import dev.daika.davy.core.ui.component.MobileBookmarkCategoriesSheet
import dev.daika.davy.feature.bookmarks.BookmarksScreenViewModel
import dev.daika.davy.feature.bookmarks.ui.util.toDisplayTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileBookmarksScreen(
    onBackPressed: () -> Unit,
    onAnimeSelected: (Anime) -> Unit,
    bookmarksViewModel: BookmarksScreenViewModel = hiltViewModel(),
) {
    val uiState by bookmarksViewModel.uiState.collectAsStateWithLifecycle()
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showManageCategories by remember { mutableStateOf(false) }
    var bookmarkForMenu by remember { mutableStateOf<Bookmark?>(null) }
    var bookmarkForCategoryEdit by remember { mutableStateOf<Bookmark?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.bookmarks_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(
                                painter = painterResource(R.drawable.outline_sort_24),
                                contentDescription = stringResource(R.string.cd_sort),
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                        ) {
                            BookmarkSortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = { Text(text = order.toDisplayTitle()) },
                                    trailingIcon = if (uiState.sortOrder == order) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = stringResource(R.string.cd_selected),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        bookmarksViewModel.setSortOrder(order)
                                        sortMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    IconButton(onClick = { showManageCategories = true }) {
                        Icon(
                            imageVector = Icons.Default.Category,
                            contentDescription = stringResource(R.string.cd_manage_categories),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            MobileCategoryFilterRow(
                categories = uiState.categories,
                selectedCategoryId = uiState.selectedCategoryId,
                onSelectCategory = bookmarksViewModel::selectCategory,
            )

            if (uiState.bookmarks.isEmpty()) {
                val isAllTab = uiState.selectedCategoryId == null
                EmptyState(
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
                    icon = Icons.Default.BookmarkBorder,
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = uiState.bookmarks,
                        key = { it.animeId },
                        contentType = { "BookmarkCard" },
                    ) { bookmark ->
                        MobileBaseAnimeCard(
                            anime = bookmark.toAnime(),
                            onClick = { onAnimeSelected(bookmark.toAnime()) },
                            onLongClick = { bookmarkForMenu = bookmark },
                        )
                    }
                }
            }
        }
    }

    bookmarkForMenu?.let { bookmark ->
        MobileBookmarkItemMenuSheet(
            bookmark = bookmark,
            onEditCategories = {
                bookmarkForMenu = null
                bookmarkForCategoryEdit = bookmark
            },
            onRemoveBookmark = {
                bookmarksViewModel.removeBookmark(bookmark.animeId)
                bookmarkForMenu = null
            },
            onDismiss = { bookmarkForMenu = null },
        )
    }

    bookmarkForCategoryEdit?.let { bookmark ->
        MobileBookmarkCategoriesSheet(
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
        MobileManageCategoriesSheet(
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
private fun MobileCategoryFilterRow(
    categories: List<BookmarkCategory>,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
) {
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all_tab") {
            FilterChip(
                selected = selectedCategoryId == null,
                onClick = { onSelectCategory(null) },
                label = { Text(text = stringResource(R.string.bookmarks_tab_all)) },
                colors = chipColors,
            )
        }
        items(categories, key = { it.id }) { category ->
            FilterChip(
                selected = selectedCategoryId == category.id,
                onClick = { onSelectCategory(category.id) },
                label = { Text(text = category.name) },
                colors = chipColors,
            )
        }
    }
}
