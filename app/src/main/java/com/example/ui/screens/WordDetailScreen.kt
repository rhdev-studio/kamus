package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EntryDetail
import com.example.data.model.EntrySummary
import com.example.data.model.SenseItem
import com.example.data.model.VerbForms
import com.example.tts.TtsState
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.LanguageBadge
import com.example.ui.components.PosTag
import com.example.ui.components.SubtleTagPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.IpaFontFamily
import com.example.ui.theme.LocalKamusColors
import com.example.ui.vm.DetailUiState
import com.example.ui.vm.WordDetailViewModel
import kotlinx.coroutines.launch

@Suppress("DEPRECATION")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDetailScreen(
    viewModel: WordDetailViewModel,
    onBack: () -> Unit,
    onOpenEntry: (Int) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isBookmarked by viewModel.isBookmarked.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val activeTtsIsEnglish by viewModel.activeTtsIsEnglish.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val kamusColors = LocalKamusColors.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val bookmarkScale by animateFloatAsState(
        targetValue = if (isBookmarked) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "bookmark_scale",
    )

    // Show friendly missing voice notice if offline TTS pack isn't installed
    LaunchedEffect(ttsState, activeTtsIsEnglish, uiState) {
        if (ttsState == TtsState.VOICE_MISSING) {
            val detail = (uiState as? DetailUiState.Success)?.detail
            val isEn = activeTtsIsEnglish ?: (detail?.summary?.isEnglish == true)
            val langName = if (isEn) "English" else "Indonesian"
            snackbarHostState.showSnackbar(strings.detailTtsUnavailable(langName))
            viewModel.clearTtsNotice()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = if (uiState is DetailUiState.Success) {
                    Modifier
                } else {
                    Modifier.navigationBarsPadding()
                },
            )
        },
        bottomBar = {
            val successState = uiState as? DetailUiState.Success
            if (successState != null) {
                ListenTtsBottomBar(
                    detail = successState.detail,
                    ttsState = ttsState,
                    activeTtsIsEnglish = activeTtsIsEnglish,
                    onListenEnglish = { viewModel.speakLanguage(isEnglish = true) },
                    onListenIndonesian = { viewModel.speakLanguage(isEnglish = false) },
                )
            }
        },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("detail_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.detailBackDesc,
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }

                if (uiState is DetailUiState.Success) {
                    val savedTint = if (isBookmarked) {
                        kamusColors.bookmarkActive
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    IconButton(
                        onClick = {
                            viewModel.toggleBookmark { saved ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (saved) strings.detailBookmarkedToast
                                        else strings.detailUnbookmarkedToast,
                                    )
                                }
                            }
                        },
                        modifier = Modifier.testTag("detail_bookmark_button"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) strings.detailBookmarkRemove else strings.detailBookmarkAdd,
                            tint = savedTint,
                            modifier = Modifier
                                .size(26.dp)
                                .graphicsLayer {
                                    scaleX = bookmarkScale
                                    scaleY = bookmarkScale
                                },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = uiState,
                transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(120))) },
                label = "detail_state_content",
            ) { state ->
                when (state) {
                    is DetailUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    is DetailUiState.NotFound -> {
                        EmptyStateBlock(
                            icon = Icons.Rounded.Translate,
                            title = strings.detailNotFound,
                            body = "",
                        )
                    }

                    is DetailUiState.Success -> {
                        DetailBody(
                            detail = state.detail,
                            ttsState = ttsState,
                            activeTtsIsEnglish = activeTtsIsEnglish,
                            onSpeak = viewModel::speakHeadword,
                            onCopyForm = { value ->
                                clipboard.setText(AnnotatedString(value))
                                scope.launch {
                                    snackbarHostState.showSnackbar(strings.detailCopiedMessage(value))
                                }
                            },
                            onOpenEntry = onOpenEntry,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailBody(
    detail: EntryDetail,
    ttsState: TtsState,
    activeTtsIsEnglish: Boolean?,
    onSpeak: () -> Unit,
    onCopyForm: (String) -> Unit,
    onOpenEntry: (Int) -> Unit,
) {
    val strings = LocalAppStrings.current
    val kamusColors = LocalKamusColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
            .testTag("detail_scroll_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero Headword + Pronunciation Bar (Roadmap Block 1)
        item(key = "hero_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                    MaterialTheme.colorScheme.surface,
                                ),
                            ),
                        )
                        .padding(20.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LanguageBadge(isEnglish = detail.summary.isEnglish)
                        PosTag(pos = detail.summary.pos)
                        if (detail.summary.isHomograph) {
                            SubtleTagPill(text = strings.searchHomographTag, isAccent = true)
                        }
                        detail.registerTags.take(3).forEach { tag ->
                            SubtleTagPill(text = tag, isAccent = false)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = detail.summary.headword,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("detail_headword"),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = detail.summary.shortGloss,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Block 1: Pronunciation Bar (IPA + Respelling + Lazy Android TTS)
                    val headwordTtsState = if (activeTtsIsEnglish == null || activeTtsIsEnglish == detail.summary.isEnglish) {
                        ttsState
                    } else {
                        TtsState.IDLE
                    }
                    PronunciationBar(
                        ipa = detail.ipa,
                        respelling = detail.phoneticRespelling,
                        ttsState = headwordTtsState,
                        onSpeak = onSpeak,
                    )
                }
            }
        }

        // Block 2: Verb Forms Strip (only shown for verbs with V1/V2/V3)
        val forms = detail.verbForms
        if (forms != null) {
            item(key = "verb_forms") {
                VerbFormsStrip(
                    forms = forms,
                    onCopy = onCopyForm,
                )
            }
        }

        // Definitions & Bilingual Examples
        item(key = "senses_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = strings.detailDefinitionsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    detail.senses.forEachIndexed { idx, sense ->
                        SenseBlock(sense = sense)
                        if (idx < detail.senses.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 14.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                    }
                }
            }
        }

        // Block 3: Semantic Chips (Synonyms & Antonyms — chained navigation)
        if (detail.synonyms.isNotEmpty() || detail.antonyms.isNotEmpty()) {
            item(key = "semantic_chips") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (detail.synonyms.isNotEmpty()) {
                            SemanticChipGroup(
                                title = strings.detailSynonymsTitle,
                                subtitle = strings.detailRelatedFormHint,
                                items = detail.synonyms,
                                chipBg = kamusColors.synonymBg,
                                chipFg = kamusColors.synonymFg,
                                chipBorder = kamusColors.synonymBorder,
                                testTagPrefix = "synonym_chip",
                                onChipClick = onOpenEntry,
                            )
                        }
                        if (detail.antonyms.isNotEmpty()) {
                            if (detail.synonyms.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            SemanticChipGroup(
                                title = strings.detailAntonymsTitle,
                                subtitle = null,
                                items = detail.antonyms,
                                chipBg = kamusColors.antonymBg,
                                chipFg = kamusColors.antonymFg,
                                chipBorder = kamusColors.antonymBorder,
                                testTagPrefix = "antonym_chip",
                                onChipClick = onOpenEntry,
                            )
                        } else {
                            Text(
                                text = strings.detailNoAntonymsNote,
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PronunciationBar(
    ipa: String,
    respelling: String,
    ttsState: TtsState,
    onSpeak: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val isSpeaking = ttsState == TtsState.SPEAKING
    val isLoading = ttsState == TtsState.LOADING

    val pulseTransition = rememberInfiniteTransition(label = "tts_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isSpeaking) 1.24f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "tts_pulse_scale",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pronunciation_bar"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.detailPronunciationTitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = ipa,
                    fontFamily = IpaFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (respelling.isNotBlank()) {
                    Text(
                        text = "• $respelling",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (isLoading || isSpeaking) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isLoading) strings.detailTtsLoading else strings.detailTtsPlaying,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Box(contentAlignment = Alignment.Center) {
            if (isSpeaking) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer {
                            scaleX = pulseScale
                            scaleY = pulseScale
                        }
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            CircleShape,
                        ),
                )
            }
            Surface(
                shape = CircleShape,
                color = if (isSpeaking) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
            ) {
                IconButton(
                    onClick = onSpeak,
                    modifier = Modifier.testTag("tts_speak_button"),
                ) {
                    when {
                        isLoading -> CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        isSpeaking -> Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = strings.detailListenDesc,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                        else -> Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = strings.detailListenDesc,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerbFormsStrip(
    forms: VerbForms,
    onCopy: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val kamusColors = LocalKamusColors.current
    val entries = buildList {
        add(strings.detailFormV1 to forms.v1)
        add(strings.detailFormV2 to forms.v2)
        add(strings.detailFormV3 to forms.v3)
        if (forms.vIng.isNotBlank()) add(strings.detailFormVing to forms.vIng)
        if (forms.vS.isNotBlank()) add(strings.detailFormVs to forms.vS)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verb_forms_strip"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.detailVerbFormsTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = strings.detailTapToCopy,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            entries.forEach { (label, word) ->
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 96.dp, minHeight = 64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onCopy(word) }
                        .testTag("verb_form_card_$word"),
                    shape = RoundedCornerShape(16.dp),
                    color = kamusColors.verbStripBg,
                    border = BorderStroke(1.dp, kamusColors.verbStripBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                modifier = Modifier.size(11.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = word,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SenseBlock(sense: SenseItem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = sense.index.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = sense.definition,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = sense.translation,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
            )
            if (sense.examples.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sense.examples.forEach { ex ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.source,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ex.translation,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontStyle = FontStyle.Italic,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SemanticChipGroup(
    title: String,
    subtitle: String?,
    items: List<EntrySummary>,
    chipBg: androidx.compose.ui.graphics.Color,
    chipFg: androidx.compose.ui.graphics.Color,
    chipBorder: androidx.compose.ui.graphics.Color,
    testTagPrefix: String,
    onChipClick: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEach { target ->
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onChipClick(target.id) }
                        .testTag("${testTagPrefix}_${target.id}"),
                    color = chipBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, chipBorder),
                ) {
                    Text(
                        text = target.headword,
                        style = MaterialTheme.typography.labelLarge,
                        color = chipFg,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ListenTtsBottomBar(
    detail: EntryDetail,
    ttsState: TtsState,
    activeTtsIsEnglish: Boolean?,
    onListenEnglish: () -> Unit,
    onListenIndonesian: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val kamusColors = LocalKamusColors.current

    val englishText = if (detail.summary.isEnglish) {
        detail.summary.headword
    } else {
        detail.summary.shortGloss.ifBlank { detail.senses.firstOrNull()?.translation.orEmpty() }
    }.trim()
    val indonesianText = if (!detail.summary.isEnglish) {
        detail.summary.headword
    } else {
        detail.summary.shortGloss.ifBlank { detail.senses.firstOrNull()?.translation.orEmpty() }
    }.trim()

    val isEnSpeaking = ttsState == TtsState.SPEAKING && activeTtsIsEnglish == true
    val isEnLoading = ttsState == TtsState.LOADING && activeTtsIsEnglish == true
    val isIdSpeaking = ttsState == TtsState.SPEAKING && activeTtsIsEnglish == false
    val isIdLoading = ttsState == TtsState.LOADING && activeTtsIsEnglish == false

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ListenActionButton(
                        label = strings.detailListenEnglish,
                        containerColor = kamusColors.listenEnBg,
                        contentColor = kamusColors.listenEnFg,
                        isSpeaking = isEnSpeaking,
                        isLoading = isEnLoading,
                        enabled = englishText.isNotEmpty(),
                        onClick = onListenEnglish,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_listen_en_button"),
                    )
                    ListenActionButton(
                        label = strings.detailListenIndonesian,
                        containerColor = kamusColors.listenIdBg,
                        contentColor = kamusColors.listenIdFg,
                        isSpeaking = isIdSpeaking,
                        isLoading = isIdLoading,
                        enabled = indonesianText.isNotEmpty(),
                        onClick = onListenIndonesian,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_listen_id_button"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ListenActionButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    isSpeaking: Boolean,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.4f),
            disabledContentColor = contentColor.copy(alpha = 0.7f),
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 52.dp),
    ) {
        when {
            isLoading -> CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = contentColor,
            )
            isSpeaking -> Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            else -> Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
