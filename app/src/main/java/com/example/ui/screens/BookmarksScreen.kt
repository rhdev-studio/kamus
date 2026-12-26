package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EntrySummary
import com.example.data.model.SearchFilter
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.EntryResultRow
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.vm.LibraryViewModel
import kotlinx.coroutines.launch

@Composable
fun BookmarksScreen(
    viewModel: LibraryViewModel,
    onBack: () -> Unit,
    onOpenEntry: (Int, String, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val activeFilter by viewModel.bookmarkFilter.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 6.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("bookmarks_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.detailBackDesc,
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Column {
                        Text(
                            text = strings.bookmarksTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = strings.bookmarksCount(bookmarks.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val filters = listOf(
                        SearchFilter.ALL to strings.filterAll,
                        SearchFilter.EN_TO_ID to "EN",
                        SearchFilter.ID_TO_EN to "ID",
                    )
                    filters.forEach { (filter, label) ->
                        val selected = activeFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setBookmarkFilter(filter) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = Color.Transparent,
                            ),
                            modifier = Modifier.testTag("bookmark_filter_${filter.name.lowercase()}"),
                        )
                    }
                }

                if (bookmarks.isEmpty()) {
                    EmptyStateBlock(
                        icon = Icons.Rounded.Bookmarks,
                        title = strings.bookmarksEmptyTitle,
                        body = strings.bookmarksEmptyBody,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bookmarks_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(
                            items = bookmarks,
                            key = { "bm_${it.entryId}" },
                        ) { item ->
                            val summary = EntrySummary(
                                id = item.entryId,
                                headword = item.headword,
                                normWord = item.headword.lowercase(),
                                lang = item.lang,
                                pos = item.pos,
                                shortGloss = item.shortGloss,
                            )
                            EntryResultRow(
                                entry = summary,
                                onClick = { onOpenEntry(item.entryId, item.headword, item.lang) },
                                modifier = Modifier.animateItem(),
                                trailingContent = {
                                    IconButton(
                                        onClick = {
                                            viewModel.removeBookmark(item)
                                            scope.launch {
                                                val result = snackbarHostState.showSnackbar(
                                                    message = strings.bookmarksRemovedToast(item.headword),
                                                    actionLabel = strings.bookmarksUndo,
                                                    duration = SnackbarDuration.Short,
                                                )
                                                if (result == SnackbarResult.ActionPerformed) {
                                                    viewModel.restoreBookmark(item)
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("remove_bookmark_${item.entryId}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BookmarkRemove,
                                            contentDescription = strings.bookmarksRemoveDesc,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
