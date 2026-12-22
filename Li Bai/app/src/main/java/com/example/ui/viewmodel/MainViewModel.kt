package com.example.ui.viewmodel

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.ChineseSpeechManager
import com.example.data.local.SettingsDataStore
import com.example.data.local.UserPreferences
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.WordEntity
import com.example.data.local.entity.WordListEntity
import com.example.data.local.entity.WordListSummary
import com.example.data.local.entity.WordSummary
import com.example.data.local.entity.WordWithMastery
import com.example.data.model.HskLevel
import com.example.data.repository.LiBaiRepository
import com.example.data.repository.SeedingState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(
    private val repository: LiBaiRepository,
    private val settingsDataStore: SettingsDataStore,
    private val speechManager: ChineseSpeechManager
) : ViewModel() {

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val uiMessages: SharedFlow<String> = _uiMessages.asSharedFlow()

    val preferences: StateFlow<UserPreferences> = settingsDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val seedingState: StateFlow<SeedingState> = repository.seedingState

    val totalWordCount: StateFlow<Int> = repository.observeWordCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val dueWordsCount: StateFlow<Int> = repository.observeDueWordsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val categories: StateFlow<List<CategoryEntity>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWordLists: StateFlow<List<WordListSummary>> = repository.observeWordListSummaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedCategoryId = MutableStateFlow<Long?>(null)
    val selectedCategoryId: StateFlow<Long?> = _selectedCategoryId.asStateFlow()

    val filteredWordLists: StateFlow<List<WordListSummary>> = combine(
        allWordLists,
        _selectedCategoryId
    ) { lists, catId ->
        if (catId == null) lists else lists.filter { it.categoryId == catId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Omni-search on Notebooks screen (LIMIT 80, WordSummary projection)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<WordSummary>> = _searchQuery
        .debounce { query -> if (query.isBlank()) 0L else 100L }
        .distinctUntilChanged()
        .flatMapLatest { query ->
            if (query.isBlank()) flowOf(emptyList())
            else repository.searchWordSummaries(query = query, level = null, limit = 80)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Archive screen state (LIMIT 200 pagination + LIMIT 80 search, WordSummary projection)
    private val _archiveHskFilter = MutableStateFlow<HskLevel?>(null)
    val archiveHskFilter: StateFlow<HskLevel?> = _archiveHskFilter.asStateFlow()

    private val _archiveSearchQuery = MutableStateFlow("")
    val archiveSearchQuery: StateFlow<String> = _archiveSearchQuery.asStateFlow()

    private val _archiveLimit = MutableStateFlow(ARCHIVE_PAGE_SIZE)

    val archiveWords: StateFlow<List<WordSummary>> = combine(
        _archiveHskFilter,
        _archiveSearchQuery.debounce { q -> if (q.isBlank()) 0L else 100L }.distinctUntilChanged(),
        _archiveLimit
    ) { level, query, limit -> Triple(level, query, limit) }
        .flatMapLatest { (level, query, limit) ->
            if (query.isBlank()) {
                repository.observeWordSummaries(level = level, limit = limit)
            } else {
                repository.searchWordSummaries(query = query, level = level, limit = 80)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archiveFilteredTotalCount: StateFlow<Int> = combine(
        _archiveHskFilter,
        _archiveSearchQuery,
        archiveWords
    ) { level, query, searchMatches ->
        Triple(level, query, searchMatches.size)
    }.flatMapLatest { (level, query, matchCount) ->
        if (query.isBlank()) {
            repository.observeWordCountByHsk(level)
        } else {
            flowOf(matchCount)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val canLoadMoreArchive: StateFlow<Boolean> = combine(
        _archiveSearchQuery,
        archiveWords,
        archiveFilteredTotalCount,
        _archiveLimit
    ) { query, words, totalFiltered, limit ->
        query.isBlank() && words.size < totalFiltered && words.size >= limit
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val wordOfTheDay: StateFlow<WordEntity?> = combine(
        seedingState,
        totalWordCount
    ) { state, count -> state == SeedingState.Ready && count > 0 }
        .distinctUntilChanged()
        .flatMapLatest { ready ->
            if (!ready) flowOf<WordEntity?>(null) else flow { emit(repository.loadWordOfTheDay()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Selected Word for Word Detail Sheet
    private val _activeWordId = MutableStateFlow<String?>(null)
    val activeWordId: StateFlow<String?> = _activeWordId.asStateFlow()

    val activeWord: StateFlow<WordEntity?> = _activeWordId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeWordById(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeWordListIds: StateFlow<List<Long>> = _activeWordId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeListIdsForWord(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            speechManager.messages.collect { msg ->
                _uiMessages.emit(msg)
            }
        }
    }

    fun speak(text: String) {
        speechManager.speak(text, preferences.value.speechRate)
    }

    fun openWordDetail(wordId: String) {
        _activeWordId.value = wordId
    }

    fun closeWordDetail() {
        _activeWordId.value = null
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategoryFilter(categoryId: Long?) {
        _selectedCategoryId.value = categoryId
    }

    fun setArchiveHskFilter(level: HskLevel?) {
        _archiveHskFilter.value = level
        _archiveLimit.value = ARCHIVE_PAGE_SIZE
    }

    fun setArchiveSearchQuery(query: String) {
        _archiveSearchQuery.value = query
        _archiveLimit.value = ARCHIVE_PAGE_SIZE
    }

    fun loadMoreArchiveWords() {
        _archiveLimit.value += ARCHIVE_PAGE_SIZE
    }

    fun observeWordList(listId: Long): Flow<WordListEntity?> = repository.observeWordList(listId)

    fun observeWordsInList(listId: Long): Flow<List<WordWithMastery>> = repository.observeWordsInList(listId)

    // CRUD: Categories
    fun createCategory(name: String, description: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createCategory(name, description)
            _uiMessages.emit("Раздел «${name.trim()}» создан")
        }
    }

    fun renameCategory(category: CategoryEntity, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renameCategory(category, newName)
            _uiMessages.emit("Раздел переименован")
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            if (_selectedCategoryId.value == categoryId) {
                _selectedCategoryId.value = null
            }
            repository.deleteCategory(categoryId)
            _uiMessages.emit("Раздел удалён")
        }
    }

    // CRUD: Word Lists
    fun createWordList(
        title: String,
        description: String = "",
        categoryId: Long? = null,
        alsoAddWordId: String? = null
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val newId = repository.createWordList(title, description, categoryId)
            if (alsoAddWordId != null) {
                repository.toggleWordInList(alsoAddWordId, newId, true)
                _uiMessages.emit("Создан список «${title.trim()}» и слово добавлено")
            } else {
                _uiMessages.emit("Список «${title.trim()}» создан")
            }
        }
    }

    fun updateWordList(listId: Long, newTitle: String, newCategoryId: Long?) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            val current = repository.observeWordList(listId).let { flow ->
                var found: WordListEntity? = null
                flow.collect {
                    found = it
                    return@collect
                }
                found
            }
            if (current != null) {
                repository.updateWordList(current, newTitle, newCategoryId)
                _uiMessages.emit("Список обновлён")
            }
        }
    }

    fun deleteWordList(listId: Long) {
        viewModelScope.launch {
            repository.deleteWordList(listId)
            _uiMessages.emit("Список удалён")
        }
    }

    fun toggleWordInList(wordId: String, listId: Long, shouldAdd: Boolean) {
        viewModelScope.launch {
            repository.toggleWordInList(wordId, listId, shouldAdd)
        }
    }

    fun removeWordFromList(listId: Long, wordId: String) {
        viewModelScope.launch {
            repository.toggleWordInList(wordId, listId, false)
            _uiMessages.emit("Слово удалено из списка")
        }
    }

    // Settings
    fun setToneColors(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setToneColorsEnabled(enabled) }
    }

    fun setShowTraditional(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setShowTraditional(enabled) }
    }

    fun setShowPinyinOnCardFront(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setShowPinyinOnCardFront(enabled) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setDarkThemeEnabled(enabled) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { settingsDataStore.setSpeechRate(rate) }
    }

    // Import / Export
    fun importDictionary(uri: Uri, contentResolver: ContentResolver, displayName: String?) {
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val res = repository.importDictionaryFromUri(uri, contentResolver, displayName)
                if (res.importedCount > 0) {
                    val listMsg = if (res.createdListTitle != null) {
                        " и создан список «${res.createdListTitle}»"
                    } else ""
                    _uiMessages.emit("Импортировано слов: ${res.importedCount}$listMsg")
                } else {
                    _uiMessages.emit("Не удалось распознать слова в файле. Проверьте формат JSON или CSV.")
                }
            } catch (e: Exception) {
                _uiMessages.emit("Ошибка импорта: ${e.localizedMessage ?: "неизвестный формат"}")
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun exportListsToUri(uri: Uri, contentResolver: ContentResolver) {
        viewModelScope.launch {
            try {
                val json = repository.exportUserListsAsJson()
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                _uiMessages.emit("Списки успешно экспортированы в JSON")
            } catch (e: Exception) {
                _uiMessages.emit("Не удалось сохранить файл: ${e.localizedMessage ?: "ошибка записи"}")
            }
        }
    }

    class Factory(
        private val repository: LiBaiRepository,
        private val settingsDataStore: SettingsDataStore,
        private val speechManager: ChineseSpeechManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, settingsDataStore, speechManager) as T
        }
    }

    companion object {
        const val ARCHIVE_PAGE_SIZE = 200
    }
}
