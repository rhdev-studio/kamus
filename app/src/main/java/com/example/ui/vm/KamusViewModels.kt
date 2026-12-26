package com.example.ui.vm

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.OnlineTranslator
import com.example.ai.TranslationUiState
import com.example.data.db.BookmarkEntity
import com.example.data.db.SearchHistoryEntity
import com.example.data.model.DbStats
import com.example.data.model.EntryDetail
import com.example.data.model.SearchFilter
import com.example.data.model.SearchResponse
import com.example.data.pack.DictionaryPackManager
import com.example.data.pack.PackInstallState
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UiLanguage
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesStore
import com.example.data.repo.DictionaryRepository
import com.example.data.repo.UserDataRepository
import com.example.tts.OfflineTtsManager
import com.example.tts.TtsState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val isReady: Boolean = false,
    val isSearching: Boolean = false,
    val response: SearchResponse = SearchResponse("", emptyList(), emptyList(), emptyList()),
    /** null = none/idle, 0 = ID->EN, 1 = EN->ID, 2 = both languages (homograph/mixed) */
    val detectedDirection: Int? = null,
)

private const val SEARCH_VM_TAG = "SearchViewModel"

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val dictRepo: DictionaryRepository,
    private val userRepo: UserDataRepository,
    private val onlineTranslator: OnlineTranslator,
    private val ttsManager: OfflineTtsManager,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    private val _isReady = MutableStateFlow(false)
    private val _translationState = MutableStateFlow<TranslationUiState>(TranslationUiState.Idle)
    val translationState: StateFlow<TranslationUiState> = _translationState.asStateFlow()

    val ttsState: StateFlow<TtsState> = ttsManager.state

    private var translationJob: Job? = null

    val recentHistory: StateFlow<List<SearchHistoryEntity>> = userRepo.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isFullPackInstalled: StateFlow<Boolean> = combine(
        dictRepo.packVersionTick,
        _isReady,
    ) { _, _ -> dictRepo.isFullPackInstalled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), dictRepo.isFullPackInstalled)

    private val debouncedQueryFlow = _query
        .debounce { q -> if (q.isBlank()) 0L else 260L }

    private val searchResultsFlow = combine(
        debouncedQueryFlow,
        dictRepo.packVersionTick,
    ) { q, tick -> q.trim() to tick }
        .distinctUntilChanged()
        .flatMapLatest { (trimmed, _) ->
            flow {
                if (trimmed.isEmpty()) {
                    emit(false to SearchResponse("", emptyList(), emptyList(), emptyList()))
                } else {
                    emit(true to SearchResponse(trimmed, emptyList(), emptyList(), emptyList()))
                    // Always search bidirectionally across both EN & ID automatically
                    val res = dictRepo.search(trimmed, SearchFilter.ALL)
                    emit(false to res)
                }
            }
        }

    val uiState: StateFlow<SearchUiState> = combine(
        _query,
        _isReady,
        searchResultsFlow,
    ) { q, ready, (loading, res) ->
        val trimmed = q.trim()
        val isPendingDebounce = trimmed.isNotEmpty() && trimmed != res.query
        val effectiveLoading = loading || isPendingDebounce
        val detected = when {
            trimmed.isEmpty() || effectiveLoading -> null
            else -> {
                val directLangs = buildSet {
                    res.redirects.forEach { add(it.rootEntry.lang) }
                    res.results.filter { it.tier == com.example.data.model.SearchTier.PREFIX }
                        .take(4)
                        .forEach { add(it.lang) }
                }
                when {
                    directLangs.size > 1 -> 2
                    directLangs.size == 1 -> directLangs.first()
                    res.results.isNotEmpty() -> res.results.first().lang
                    else -> null
                }
            }
        }
        SearchUiState(
            query = q,
            isReady = ready,
            isSearching = effectiveLoading,
            response = res,
            detectedDirection = detected,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchUiState())

    init {
        viewModelScope.launch {
            dictRepo.ensureReady()
            _isReady.value = true
        }
    }

    fun onQueryChange(newQuery: String) {
        if (newQuery != _query.value) {
            cancelTranslation()
        }
        _query.value = newQuery
    }

    fun clearQuery() {
        cancelTranslation()
        _query.value = ""
    }

    fun translateCurrentQuery(timeoutMessage: String = "Translation timed out. Please try again.") {
        val target = _query.value.trim()
        if (target.isEmpty()) return

        translationJob?.cancel()
        _translationState.value = TranslationUiState.Loading
        translationJob = viewModelScope.launch {
            try {
                val resultState = onlineTranslator.translate(target)
                if (_query.value.trim() == target) {
                    _translationState.value = resultState
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(SEARCH_VM_TAG, "Online translation timed out", e)
                if (_query.value.trim() == target) {
                    _translationState.value = TranslationUiState.Error(timeoutMessage)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(SEARCH_VM_TAG, "Online translation failed", e)
                if (_query.value.trim() == target) {
                    _translationState.value = TranslationUiState.Error(
                        e.localizedMessage ?: "Online translation failed.",
                    )
                }
            }
        }
    }

    fun speakTranslation(text: String, targetLanguage: String) {
        if (ttsState.value == TtsState.SPEAKING) {
            ttsManager.stop()
        } else {
            ttsManager.speak(text, isEnglish = targetLanguage.equals("EN", ignoreCase = true))
        }
    }

    fun clearTtsNotice() {
        ttsManager.clearMissingNotice()
    }

    fun clearRecentHistory() {
        viewModelScope.launch {
            userRepo.clearAllHistory()
        }
    }

    private fun cancelTranslation() {
        translationJob?.cancel()
        translationJob = null
        if (_translationState.value != TranslationUiState.Idle) {
            _translationState.value = TranslationUiState.Idle
        }
        ttsManager.stop()
    }

    override fun onCleared() {
        translationJob?.cancel()
        ttsManager.stop()
        super.onCleared()
    }
}

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Success(val detail: EntryDetail) : DetailUiState
    data object NotFound : DetailUiState
}

class WordDetailViewModel(
    private val entryId: Int,
    private val dictRepo: DictionaryRepository,
    private val userRepo: UserDataRepository,
    private val ttsManager: OfflineTtsManager,
    private val fallbackHeadword: String? = null,
    private val fallbackLang: Int? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    val isBookmarked: StateFlow<Boolean> = userRepo.observeIsBookmarked(entryId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val ttsState: StateFlow<TtsState> = ttsManager.state
    val activeTtsIsEnglish: StateFlow<Boolean?> = ttsManager.activeIsEnglish

    init {
        viewModelScope.launch {
            val detail = dictRepo.getEntryDetail(
                entryId = entryId,
                fallbackHeadword = fallbackHeadword,
                fallbackLang = fallbackLang,
            )
            if (detail != null) {
                _uiState.value = DetailUiState.Success(detail)
                userRepo.recordHistory(detail.summary)
            } else {
                _uiState.value = DetailUiState.NotFound
            }
        }
    }

    fun toggleBookmark(onResult: (Boolean) -> Unit) {
        val current = (_uiState.value as? DetailUiState.Success)?.detail ?: return
        viewModelScope.launch {
            val saved = userRepo.toggleBookmark(current.summary)
            onResult(saved)
        }
    }

    fun speakHeadword() {
        val current = (_uiState.value as? DetailUiState.Success)?.detail ?: return
        speakLanguage(current.summary.isEnglish)
    }

    fun speakLanguage(isEnglish: Boolean) {
        val current = (_uiState.value as? DetailUiState.Success)?.detail ?: return
        val text = if (current.summary.isEnglish == isEnglish) {
            current.summary.headword
        } else {
            current.summary.shortGloss.ifBlank {
                current.senses.firstOrNull()?.translation.orEmpty()
            }
        }.trim()
        if (text.isEmpty()) return

        if (ttsState.value == TtsState.SPEAKING && activeTtsIsEnglish.value == isEnglish) {
            ttsManager.stop()
        } else {
            ttsManager.speak(text, isEnglish = isEnglish)
        }
    }

    fun clearTtsNotice() {
        ttsManager.clearMissingNotice()
    }

    override fun onCleared() {
        ttsManager.stop()
        super.onCleared()
    }
}

class LibraryViewModel(
    private val userRepo: UserDataRepository,
) : ViewModel() {
    private val _bookmarkFilter = MutableStateFlow(SearchFilter.ALL)
    val bookmarkFilter: StateFlow<SearchFilter> = _bookmarkFilter.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> = combine(
        userRepo.bookmarksFlow,
        _bookmarkFilter,
    ) { items, filter ->
        when (filter) {
            SearchFilter.ALL -> items
            SearchFilter.EN_TO_ID -> items.filter { it.lang == 1 }
            SearchFilter.ID_TO_EN -> items.filter { it.lang == 0 }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<SearchHistoryEntity>> = userRepo.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setBookmarkFilter(filter: SearchFilter) {
        _bookmarkFilter.value = filter
    }

    fun removeBookmark(item: BookmarkEntity) {
        viewModelScope.launch {
            userRepo.removeBookmark(item.entryId)
        }
    }

    fun restoreBookmark(item: BookmarkEntity) {
        viewModelScope.launch {
            userRepo.restoreBookmark(item)
        }
    }

    fun removeHistory(entryId: Int) {
        viewModelScope.launch {
            userRepo.removeHistoryItem(entryId)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            userRepo.clearAllHistory()
        }
    }
}

class SettingsViewModel(
    private val prefsStore: UserPreferencesStore,
    private val dictRepo: DictionaryRepository,
    private val packManager: DictionaryPackManager,
) : ViewModel() {
    val preferences: StateFlow<UserPreferences> = prefsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val packState: StateFlow<PackInstallState> = packManager.state

    val defaultPack = DictionaryPackManager.DEFAULT_PACK

    private val _stats = MutableStateFlow<DbStats?>(null)
    val stats: StateFlow<DbStats?> = _stats.asStateFlow()

    private var packJob: Job? = null

    init {
        viewModelScope.launch {
            packManager.attachExistingPackIfPresent()
            dictRepo.packVersionTick.collect {
                _stats.value = dictRepo.getStats()
            }
        }
    }

    fun setUiLanguage(language: UiLanguage) {
        viewModelScope.launch {
            prefsStore.setUiLanguage(language)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsStore.setThemeMode(mode)
        }
    }

    fun saveManifestUrl(url: String) {
        viewModelScope.launch {
            prefsStore.setPackManifestUrl(url)
        }
    }

    fun downloadDefaultPack(onInstalled: () -> Unit) {
        packJob?.cancel()
        packJob = viewModelScope.launch {
            packManager.downloadDefaultPack(defaultPack)
            if (packManager.state.value is PackInstallState.Installed) {
                onInstalled()
            }
        }
    }

    fun downloadPack(manifestUrl: String, onInstalled: () -> Unit) {
        packJob?.cancel()
        packJob = viewModelScope.launch {
            prefsStore.setPackManifestUrl(manifestUrl)
            packManager.downloadFromManifest(manifestUrl)
            if (packManager.state.value is PackInstallState.Installed) {
                onInstalled()
            }
        }
    }

    fun importPackUri(uri: Uri, onInstalled: () -> Unit) {
        packJob?.cancel()
        packJob = viewModelScope.launch {
            packManager.importFromUri(uri)
            if (packManager.state.value is PackInstallState.Installed) {
                onInstalled()
            }
        }
    }

    fun cancelPackOperation() {
        packJob?.cancel()
        packJob = null
        packManager.refreshInstalledState()
    }

    fun removeInstalledPack(onRemoved: () -> Unit) {
        packJob?.cancel()
        packJob = viewModelScope.launch {
            packManager.removeInstalledPack()
            onRemoved()
        }
    }
}

@Suppress("UNCHECKED_CAST")
class SimpleViewModelFactory<T : ViewModel>(
    private val creator: () -> T,
) : ViewModelProvider.Factory {
    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
}
