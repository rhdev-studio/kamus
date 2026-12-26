package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ai.OnlineTranslationResult
import com.example.ai.TranslationUiState
import com.example.data.db.SearchHistoryEntity
import com.example.data.model.EntrySummary
import com.example.tts.TtsState
import com.example.ui.components.AmbientLogoGlow
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.EntryResultRow
import com.example.ui.components.GeminiBottomSearchBar
import com.example.ui.components.InflectionRedirectCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.IpaFontFamily
import com.example.ui.vm.SearchViewModel
import kotlinx.coroutines.delay

private enum class SearchCanvasState {
    IDLE,
    SEARCHING,
    RESULTS,
    NOT_FOUND,
}

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onOpenMenu: () -> Unit,
    onOpenEntry: (Int) -> Unit,
    onOpenRecent: (Int, String, Int) -> Unit = { id, _, _ -> onOpenEntry(id) },
    onToggleTheme: (Boolean) -> Unit,
    onOpenPackSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val isFullPackInstalled by viewModel.isFullPackInstalled.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val focusManager = LocalFocusManager.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val isNotFound = !state.isSearching &&
        state.query.isNotBlank() &&
        state.response.query.isNotBlank() &&
        state.response.redirects.isEmpty() &&
        state.response.results.isEmpty()

    val recentItems = remember(recentHistory) { recentHistory.take(8) }
    // Slightly soft darker circle behind the top-left menu (and balanced top-right theme button)
    val topButtonBg = if (isDark) Color(0xFF2B313E) else Color(0xFFDFE2EE)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding(),
        ) {
            // Minimal Reference Top Bar: 28.dp Menu (left) + one-tap Dark/Light toggle (right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = CircleShape,
                    color = topButtonBg,
                ) {
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier.testTag("top_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = strings.navBookmarks,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = topButtonBg,
                ) {
                    IconButton(
                        onClick = { onToggleTheme(!isDark) },
                        modifier = Modifier.testTag("top_theme_toggle_button"),
                    ) {
                        AnimatedContent(
                            targetState = isDark,
                            transitionSpec = {
                                (fadeIn(tween(180)) + scaleIn(spring(stiffness = Spring.StiffnessMedium)))
                                    .togetherWith(fadeOut(tween(120)) + scaleOut(tween(120)))
                            },
                            label = "theme_icon_switch",
                        ) { dark ->
                            Icon(
                                imageVector = if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = if (dark) strings.settingsThemeLight else strings.settingsThemeDark,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            val response = state.response
            val hasAny = response.redirects.isNotEmpty() ||
                response.results.isNotEmpty() ||
                response.typoSuggestions.isNotEmpty() ||
                (isNotFound && translationState !is TranslationUiState.Idle)

            val canvasState = when {
                state.query.isBlank() -> SearchCanvasState.IDLE
                hasAny -> SearchCanvasState.RESULTS
                state.isSearching -> SearchCanvasState.SEARCHING
                else -> SearchCanvasState.NOT_FOUND
            }

            val resultsAlpha by animateFloatAsState(
                targetValue = if (state.isSearching && hasAny) 0.35f else 1f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                label = "search_results_fade",
            )

            // Spacious Main Canvas with smooth fade-in / fade-out transitions between search states
            AnimatedContent(
                targetState = canvasState,
                transitionSpec = {
                    fadeIn(tween(durationMillis = 240, easing = FastOutSlowInEasing))
                        .togetherWith(
                            fadeOut(tween(durationMillis = 160, easing = FastOutSlowInEasing)),
                        )
                },
                label = "search_canvas_transition",
                modifier = Modifier.weight(1f),
            ) { currentCanvas ->
                when (currentCanvas) {
                    SearchCanvasState.IDLE -> {
                        if (recentHistory.isEmpty()) {
                            // Exact reference aesthetic: serene centered emblem + headline
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    AmbientLogoGlow(
                                        modifier = Modifier.size(216.dp),
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.ic_kamus_hero),
                                            contentDescription = strings.appName,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(96.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = strings.searchSubtitle,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        } else {
                            // Emblem header + ultra-clean Recent Lookups (word + translation only)
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("recent_lookups_list"),
                                contentPadding = PaddingValues(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 8.dp,
                                    bottom = 10.dp,
                                ),
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                item(key = "ambient_emblem") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 24.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            AmbientLogoGlow(modifier = Modifier.size(160.dp)) {
                                                Image(
                                                    painter = painterResource(R.drawable.ic_kamus_hero),
                                                    contentDescription = strings.appName,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.size(75.dp),
                                                )
                                            }
                                            Text(
                                                text = strings.appName,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                                            )
                                        }
                                    }
                                }
                                item(key = "recent_label") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 4.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = strings.searchRecentTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        TextButton(
                                            onClick = viewModel::clearRecentHistory,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("clear_recent_lookups_button"),
                                        ) {
                                            Text(
                                                text = strings.historyClearConfirm,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                                itemsIndexed(
                                    items = recentItems,
                                    key = { _, it -> "recent_${it.entryId}" },
                                ) { index, item ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(),
                                    ) {
                                        CleanRecentRow(
                                            item = item,
                                            onClick = { onOpenRecent(item.entryId, item.headword, item.lang) },
                                        )
                                        if (index < recentItems.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SearchCanvasState.SEARCHING -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("search_loading_indicator"),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                            )
                        }
                    }

                    SearchCanvasState.NOT_FOUND -> {
                        EmptyStateBlock(
                            icon = Icons.Rounded.SearchOff,
                            title = strings.searchNoResultsTitle,
                            body = "${strings.searchNoResultsBody} ${strings.translateOnlineHint}",
                            action = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    TextButton(
                                        onClick = viewModel::clearQuery,
                                        modifier = Modifier.testTag("reset_query_button"),
                                    ) {
                                        Text(text = strings.searchResetQuery)
                                    }
                                    if (!isFullPackInstalled) {
                                        TextButton(
                                            onClick = onOpenPackSettings,
                                            modifier = Modifier.testTag("install_full_pack_hint_button"),
                                        ) {
                                            Text(text = strings.packGetFullHint)
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    SearchCanvasState.RESULTS -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = resultsAlpha }
                                .testTag("search_results_list"),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 8.dp,
                                bottom = 10.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (isNotFound && translationState !is TranslationUiState.Idle) {
                                item(key = "online_translation_panel") {
                                    OnlineTranslationSection(
                                        state = translationState,
                                        ttsState = ttsState,
                                        isDark = isDark,
                                        onSpeak = viewModel::speakTranslation,
                                        onClearTtsNotice = viewModel::clearTtsNotice,
                                        onRetry = {
                                            viewModel.translateCurrentQuery(strings.translateOnlineTimeout)
                                        },
                                        modifier = Modifier
                                            .padding(bottom = 10.dp)
                                            .animateItem(
                                                fadeInSpec = tween(220, easing = FastOutSlowInEasing),
                                                fadeOutSpec = tween(150, easing = FastOutSlowInEasing),
                                            ),
                                    )
                                }
                            }

                            if (response.redirects.isNotEmpty()) {
                                items(
                                    items = response.redirects,
                                    key = { "red_${it.surface}_${it.rootEntry.id}" },
                                ) { redirect ->
                                    InflectionRedirectCard(
                                        redirect = redirect,
                                        onClick = { onOpenEntry(redirect.rootEntry.id) },
                                        modifier = Modifier
                                            .padding(bottom = 8.dp)
                                            .animateItem(
                                                fadeInSpec = tween(200, easing = FastOutSlowInEasing),
                                                fadeOutSpec = tween(140, easing = FastOutSlowInEasing),
                                            ),
                                    )
                                }
                            }

                            if (response.results.isNotEmpty()) {
                                itemsIndexed(
                                    items = response.results,
                                    key = { _, it -> "res_${it.id}" },
                                ) { index, entry: EntrySummary ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(
                                                fadeInSpec = tween(200, easing = FastOutSlowInEasing),
                                                fadeOutSpec = tween(140, easing = FastOutSlowInEasing),
                                            ),
                                    ) {
                                        EntryResultRow(
                                            entry = entry,
                                            onClick = { onOpenEntry(entry.id) },
                                            flat = true,
                                        )
                                        if (index < response.results.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            )
                                        }
                                    }
                                }
                            }

                            if (response.typoSuggestions.isNotEmpty()) {
                                if (isNotFound && translationState is TranslationUiState.Idle) {
                                    item(key = "not_found_translate_hint") {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Translate,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Text(
                                                    text = strings.translateOnlineHint,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                                item(key = "typo_header") {
                                    Text(
                                        text = strings.searchTypoSuggestions,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp),
                                    )
                                }
                                itemsIndexed(
                                    items = response.typoSuggestions,
                                    key = { _, it -> "typo_${it.id}" },
                                ) { index, entry ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(
                                                fadeInSpec = tween(200, easing = FastOutSlowInEasing),
                                                fadeOutSpec = tween(140, easing = FastOutSlowInEasing),
                                            ),
                                    ) {
                                        EntryResultRow(
                                            entry = entry,
                                            onClick = { onOpenEntry(entry.id) },
                                            flat = true,
                                        )
                                        if (index < response.typoSuggestions.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Smooth Diffused Ambient Glow Composer Card pinned to the bottom, glides above keyboard
            GeminiBottomSearchBar(
                query = state.query,
                isSearching = state.isSearching,
                showTranslateButton = isNotFound,
                isTranslating = translationState is TranslationUiState.Loading,
                onQueryChange = viewModel::onQueryChange,
                onClear = viewModel::clearQuery,
                onSubmit = {
                    val firstRedirect = state.response.redirects.firstOrNull()?.rootEntry?.id
                    val firstResult = state.response.results.firstOrNull()?.id
                    val target = firstRedirect ?: firstResult
                    if (target != null && state.query.isNotBlank()) {
                        focusManager.clearFocus()
                        onOpenEntry(target)
                    } else if (isNotFound) {
                        focusManager.clearFocus()
                        viewModel.translateCurrentQuery(strings.translateOnlineTimeout)
                    } else {
                        focusManager.clearFocus()
                    }
                },
                onTranslateClick = {
                    focusManager.clearFocus()
                    viewModel.translateCurrentQuery(strings.translateOnlineTimeout)
                },
            )
        }
    }
}

/**
 * Ultra-clean recent lookup row showing ONLY the word and its translation.
 */
@Composable
private fun CleanRecentRow(
    item: SearchHistoryEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp)
            .testTag("recent_row_${item.entryId}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.headword,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = item.shortGloss,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun OnlineTranslationSection(
    state: TranslationUiState,
    ttsState: TtsState,
    isDark: Boolean,
    onSpeak: (String, String) -> Unit,
    onClearTtsNotice: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val cardBg = if (isDark) Color(0xFF1A1F28) else Color(0xFFFFFFFF)
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.36f else 0.24f)

    AnimatedContent(
        targetState = state,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(spring(stiffness = Spring.StiffnessMediumLow), initialScale = 0.97f))
                .togetherWith(fadeOut(tween(130)))
        },
        label = "online_translation_state",
        modifier = modifier.fillMaxWidth(),
    ) { current ->
        when (current) {
            TranslationUiState.Idle -> Unit

            TranslationUiState.Loading -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, borderColor, RoundedCornerShape(22.dp))
                        .testTag("online_translation_loading"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = strings.translateOnlineBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = strings.translateOnlineLoading,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            is TranslationUiState.Success -> {
                OnlineTranslationSuccessCard(
                    result = current.result,
                    ttsState = ttsState,
                    cardBg = cardBg,
                    borderColor = borderColor,
                    isDark = isDark,
                    onSpeak = onSpeak,
                    onClearTtsNotice = onClearTtsNotice,
                )
            }

            is TranslationUiState.UnsupportedLanguage -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(22.dp),
                        )
                        .testTag("online_translation_unsupported"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(22.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.translateOnlineUnsupportedTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.translateOnlineUnsupportedBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            is TranslationUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isDark) 0.35f else 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_translation_error"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = strings.translateOnlineErrorTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = current.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.testTag("online_translation_retry_button"),
                        ) {
                            Text(text = strings.translateOnlineRetry)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineTranslationSuccessCard(
    result: OnlineTranslationResult,
    ttsState: TtsState,
    cardBg: Color,
    borderColor: Color,
    isDark: Boolean,
    onSpeak: (String, String) -> Unit,
    onClearTtsNotice: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var copied by remember(result.translation) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        shadowElevation = if (isDark) 4.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
            .testTag("online_translation_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header: Direction badge + Online label + TTS / Copy controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "${result.detectedLanguage} → ${result.targetLanguage}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = strings.translateOnlineBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onSpeak(result.translation, result.targetLanguage) },
                        modifier = Modifier.testTag("online_translation_speak_button"),
                    ) {
                        if (ttsState == TtsState.LOADING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Icon(
                                imageVector = if (ttsState == TtsState.SPEAKING) {
                                    Icons.Rounded.Stop
                                } else {
                                    Icons.Rounded.VolumeUp
                                },
                                contentDescription = strings.detailListenDesc,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText(strings.translateOnlineBadge, result.translation),
                            )
                            copied = true
                        },
                        modifier = Modifier.testTag("online_translation_copy_button"),
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                            contentDescription = if (copied) strings.translateOnlineCopied else strings.translateOnlineCopy,
                            tint = if (copied) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // Source query + Main translation
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = result.query,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = result.translation,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (result.pronunciation.isNotBlank()) {
                    Text(
                        text = result.pronunciation,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = IpaFontFamily),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    )
                }
            }

            if (ttsState == TtsState.VOICE_MISSING) {
                val langName = if (result.targetLanguage.equals("EN", ignoreCase = true)) {
                    strings.settingsLanguageEn
                } else {
                    strings.settingsLanguageId
                }
                Text(
                    text = strings.detailTtsUnavailable(langName),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.clickable(onClick = onClearTtsNotice),
                )
            }

            // Optional example pair
            if (result.exampleSource.isNotBlank() && result.exampleTranslation.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isDark) Color(0xFF232936) else Color(0xFFF3F5FC),
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = strings.translateOnlineExampleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = result.exampleSource,
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = result.exampleTranslation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (result.note.isNotBlank()) {
                Text(
                    text = result.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
