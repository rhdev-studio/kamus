package com.example.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EntrySummary
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.EntryResultRow
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.vm.LibraryViewModel
import kotlinx.coroutines.launch

@Composable
fun HistoryScreen(
    viewModel: LibraryViewModel,
    onBack: () -> Unit,
    onOpenEntry: (Int, String, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    var showClearDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val (todayItems, earlierItems) = remember(history) {
        history.partition { DateUtils.isToday(it.searchedAt) }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(strings.historyClearDialogTitle) },
            text = { Text(strings.historyClearDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllHistory()
                        showClearDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar(strings.historyClearedToast)
                        }
                    },
                    modifier = Modifier.testTag("confirm_clear_history_button"),
                ) {
                    Text(
                        text = strings.historyClearConfirm,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.historyCancel)
                }
            },
        )
    }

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
                        .padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("history_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.detailBackDesc,
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Text(
                            text = strings.historyTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    if (history.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.testTag("clear_all_history_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = " ${strings.historyClearAll}",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }

                if (history.isEmpty()) {
                    EmptyStateBlock(
                        icon = Icons.Rounded.History,
                        title = strings.historyEmptyTitle,
                        body = strings.historyEmptyBody,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("history_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (todayItems.isNotEmpty()) {
                            item(key = "hdr_today") {
                                Text(
                                    text = strings.historyToday,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                            items(
                                items = todayItems,
                                key = { "ht_${it.entryId}" },
                            ) { item ->
                                EntryResultRow(
                                    entry = EntrySummary(
                                        id = item.entryId,
                                        headword = item.headword,
                                        normWord = item.headword.lowercase(),
                                        lang = item.lang,
                                        pos = item.pos,
                                        shortGloss = item.shortGloss,
                                    ),
                                    onClick = { onOpenEntry(item.entryId, item.headword, item.lang) },
                                    modifier = Modifier.animateItem(),
                                    trailingContent = {
                                        IconButton(
                                            onClick = { viewModel.removeHistory(item.entryId) },
                                            modifier = Modifier.testTag("remove_history_${item.entryId}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = strings.historyRemoveDesc,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    },
                                )
                            }
                        }

                        if (earlierItems.isNotEmpty()) {
                            item(key = "hdr_earlier") {
                                Text(
                                    text = strings.historyEarlier,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                                )
                            }
                            items(
                                items = earlierItems,
                                key = { "he_${it.entryId}" },
                            ) { item ->
                                EntryResultRow(
                                    entry = EntrySummary(
                                        id = item.entryId,
                                        headword = item.headword,
                                        normWord = item.headword.lowercase(),
                                        lang = item.lang,
                                        pos = item.pos,
                                        shortGloss = item.shortGloss,
                                    ),
                                    onClick = { onOpenEntry(item.entryId, item.headword, item.lang) },
                                    modifier = Modifier.animateItem(),
                                    trailingContent = {
                                        IconButton(
                                            onClick = { viewModel.removeHistory(item.entryId) },
                                            modifier = Modifier.testTag("remove_history_${item.entryId}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = strings.historyRemoveDesc,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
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
}
