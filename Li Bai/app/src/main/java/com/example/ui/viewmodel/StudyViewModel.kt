package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.ChineseSpeechManager
import com.example.data.local.SettingsDataStore
import com.example.data.local.UserPreferences
import com.example.data.local.entity.WordEntity
import com.example.data.local.entity.WordWithMastery
import com.example.data.model.ExampleSentence
import com.example.data.model.ReviewQuality
import com.example.data.model.SpacedRepetitionScheduler
import com.example.data.repository.LiBaiRepository
import com.example.ui.screens.StudyMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class QuizDirection(val label: String) {
    HANZI_TO_RU("Иероглиф → Перевод"),
    RU_TO_HANZI("Перевод → Иероглиф")
}

data class QuizQuestion(
    val target: WordEntity,
    val options: List<WordEntity>,
    val selectedOptionId: String? = null,
    val nextReviewHint: String? = null
) {
    val isAnswered: Boolean get() = selectedOptionId != null
    val isCorrect: Boolean get() = selectedOptionId == target.id
}

data class ClozeQuestion(
    val target: WordEntity,
    val sentence: ExampleSentence,
    val options: List<WordEntity>,
    val selectedOptionId: String? = null
) {
    val isAnswered: Boolean get() = selectedOptionId != null
    val isCorrect: Boolean get() = selectedOptionId == target.id
}

data class StudySummary(
    val totalAttempts: Int,
    val correctCount: Int,
    val sealsEarned: Int,
    val mistakeWordIds: List<String>
) {
    val accuracyPercent: Int
        get() = if (totalAttempts == 0) 100 else ((correctCount * 100f) / totalAttempts).toInt()
}

data class StudyUiState(
    val isLoading: Boolean = true,
    val dueOnly: Boolean = false,
    val mode: StudyMode = StudyMode.FLASHCARDS,
    val title: String = "",
    val emptyMessage: String? = null,
    // Flashcard state
    val flashcardQueue: List<WordWithMastery> = emptyList(),
    val flashcardIndex: Int = 0,
    val isCardFlipped: Boolean = false,
    val requeuedWordIds: Set<String> = emptySet(),
    // Quiz state
    val quizDirection: QuizDirection = QuizDirection.HANZI_TO_RU,
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val quizIndex: Int = 0,
    // Cloze state
    val clozeQuestions: List<ClozeQuestion> = emptyList(),
    val clozeIndex: Int = 0,
    val clozeShowTranslationHint: Boolean = false,
    val clozeShowPinyinHint: Boolean = false,
    val skippedWithoutExamplesCount: Int = 0,
    // Session metrics
    val attempts: Int = 0,
    val correct: Int = 0,
    val sealsEarned: Int = 0,
    val mistakeWords: List<WordWithMastery> = emptyList(),
    val summary: StudySummary? = null
)

class StudyViewModel(
    private val listId: Long?,
    private val categoryId: Long?,
    private val dueOnly: Boolean,
    private val initialMode: StudyMode,
    private val initialTitle: String,
    private val repository: LiBaiRepository,
    private val settingsDataStore: SettingsDataStore,
    private val speechManager: ChineseSpeechManager
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = settingsDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private val _uiState = MutableStateFlow(
        StudyUiState(
            isLoading = true,
            dueOnly = dueOnly,
            mode = initialMode,
            title = initialTitle
        )
    )
    val uiState: StateFlow<StudyUiState> = _uiState.asStateFlow()

    private var allSourceWords: List<WordWithMastery> = emptyList()

    init {
        loadAndStartSession(subsetWordIds = null)
    }

    fun speak(text: String) {
        speechManager.speak(text, preferences.value.speechRate)
    }

    fun switchStudyMode(newMode: StudyMode) {
        if (_uiState.value.mode == newMode) return
        _uiState.value = _uiState.value.copy(mode = newMode)
        loadAndStartSession(subsetWordIds = null)
    }

    private fun loadAndStartSession(subsetWordIds: Set<String>?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, summary = null, emptyMessage = null)
            if (allSourceWords.isEmpty() || subsetWordIds == null) {
                allSourceWords = repository.loadStudyWords(listId, categoryId, dueOnly)
            }
            val sessionWords = if (subsetWordIds == null) {
                allSourceWords
            } else {
                allSourceWords.filter { it.word.id in subsetWordIds }
            }.ifEmpty { allSourceWords }

            if (sessionWords.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    emptyMessage = if (dueOnly) {
                        "На сегодня все слова уже повторены! Отличный ритм — загляните завтра или откройте любую тетрадь."
                    } else {
                        "В этой подборке пока нет слов для повторения."
                    }
                )
                return@launch
            }

            when (_uiState.value.mode) {
                StudyMode.FLASHCARDS -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        flashcardQueue = sessionWords,
                        flashcardIndex = 0,
                        isCardFlipped = false,
                        requeuedWordIds = emptySet(),
                        attempts = 0,
                        correct = 0,
                        sealsEarned = 0,
                        mistakeWords = emptyList(),
                        summary = null
                    )
                }

                StudyMode.QUIZ -> {
                    val pool = allSourceWords.map { it.word }
                    val questions = sessionWords.map { item ->
                        val distractors = repository.pickDistractors(item.word, pool, 3)
                        val options = (distractors + item.word).shuffled()
                        QuizQuestion(target = item.word, options = options)
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        quizQuestions = questions,
                        quizIndex = 0,
                        attempts = 0,
                        correct = 0,
                        sealsEarned = 0,
                        mistakeWords = emptyList(),
                        summary = null
                    )
                }

                StudyMode.CLOZE -> {
                    val pool = allSourceWords.map { it.word }
                    var skipped = 0
                    val questions = mutableListOf<ClozeQuestion>()
                    for (item in sessionWords.shuffled()) {
                        val validExample = item.word.examples.firstOrNull { ex ->
                            ex.zh.contains(item.word.simplified)
                        }
                        if (validExample == null) {
                            skipped++
                            continue
                        }
                        val distractors = repository.pickDistractors(item.word, pool, 3)
                        val options = (distractors + item.word).shuffled()
                        questions.add(
                            ClozeQuestion(
                                target = item.word,
                                sentence = validExample,
                                options = options
                            )
                        )
                    }
                    if (questions.isEmpty()) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            skippedWithoutExamplesCount = skipped,
                            emptyMessage = "Для слов из этого списка пока нет примеров предложений с пропуском. Добавьте примеры при импорте или выберите режим «Карточки»."
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            clozeQuestions = questions,
                            clozeIndex = 0,
                            clozeShowTranslationHint = false,
                            clozeShowPinyinHint = false,
                            skippedWithoutExamplesCount = skipped,
                            attempts = 0,
                            correct = 0,
                            sealsEarned = 0,
                            mistakeWords = emptyList(),
                            summary = null
                        )
                    }
                }
            }
        }
    }

    // ---- Flashcards ----
    fun flipCard() {
        val state = _uiState.value
        _uiState.value = state.copy(isCardFlipped = !state.isCardFlipped)
    }

    fun gradeFlashcard(grade: Int) {
        val state = _uiState.value
        val current = state.flashcardQueue.getOrNull(state.flashcardIndex) ?: return
        val quality = when (grade) {
            1 -> ReviewQuality.AGAIN
            2 -> ReviewQuality.HARD
            else -> ReviewQuality.GOOD
        }
        val isCorrect = quality != ReviewQuality.AGAIN

        val targetListId = if (dueOnly) current.listId else listId
        val localSchedule = SpacedRepetitionScheduler.schedule(
            currentIntervalDays = current.intervalDays,
            currentEaseFactor = current.easeFactor,
            currentMasteryLevel = current.masteryLevel,
            quality = quality
        )
        val updatedCurrent = current.copy(
            masteryLevel = localSchedule.masteryLevel,
            intervalDays = localSchedule.intervalDays,
            easeFactor = localSchedule.easeFactor,
            nextReviewAt = localSchedule.nextReviewAt
        )

        viewModelScope.launch {
            repository.recordSpacedStudyOutcome(targetListId, current, quality)
        }

        // Replace updated item in source pool so retry/subsequent views stay consistent
        allSourceWords = allSourceWords.map {
            if (it.word.id == current.word.id) updatedCurrent else it
        }

        val updatedQueue = if (quality == ReviewQuality.AGAIN && current.word.id !in state.requeuedWordIds) {
            state.flashcardQueue + updatedCurrent
        } else {
            state.flashcardQueue
        }
        val updatedRequeued = if (quality == ReviewQuality.AGAIN) {
            state.requeuedWordIds + current.word.id
        } else {
            state.requeuedWordIds
        }
        val updatedMistakes = if (quality == ReviewQuality.AGAIN &&
            state.mistakeWords.none { it.word.id == current.word.id }
        ) {
            state.mistakeWords + updatedCurrent
        } else {
            state.mistakeWords
        }
        val newAttempts = state.attempts + 1
        val newCorrect = state.correct + if (isCorrect) 1 else 0
        val newSeals = state.sealsEarned + if (quality == ReviewQuality.GOOD) 1 else 0

        val nextIdx = state.flashcardIndex + 1
        if (nextIdx >= updatedQueue.size) {
            _uiState.value = state.copy(
                flashcardQueue = updatedQueue,
                requeuedWordIds = updatedRequeued,
                attempts = newAttempts,
                correct = newCorrect,
                sealsEarned = newSeals,
                mistakeWords = updatedMistakes,
                summary = StudySummary(
                    totalAttempts = newAttempts,
                    correctCount = newCorrect,
                    sealsEarned = newSeals,
                    mistakeWordIds = updatedMistakes.map { it.word.id }
                )
            )
        } else {
            _uiState.value = state.copy(
                flashcardQueue = updatedQueue,
                flashcardIndex = nextIdx,
                isCardFlipped = false,
                requeuedWordIds = updatedRequeued,
                attempts = newAttempts,
                correct = newCorrect,
                sealsEarned = newSeals,
                mistakeWords = updatedMistakes
            )
        }
    }

    // ---- Quiz ----
    fun toggleQuizDirection() {
        val state = _uiState.value
        val nextDir = if (state.quizDirection == QuizDirection.HANZI_TO_RU) {
            QuizDirection.RU_TO_HANZI
        } else {
            QuizDirection.HANZI_TO_RU
        }
        _uiState.value = state.copy(quizDirection = nextDir)
    }

    fun selectQuizOption(optionId: String) {
        val state = _uiState.value
        val q = state.quizQuestions.getOrNull(state.quizIndex) ?: return
        if (q.isAnswered) return

        val isCorrect = optionId == q.target.id
        val quality = if (isCorrect) ReviewQuality.GOOD else ReviewQuality.AGAIN
        val sourceItem = allSourceWords.firstOrNull { it.word.id == q.target.id }

        val targetListId = if (dueOnly) sourceItem?.listId else listId
        val scheduled = if (sourceItem != null) {
            val srs = SpacedRepetitionScheduler.schedule(
                currentIntervalDays = sourceItem.intervalDays,
                currentEaseFactor = sourceItem.easeFactor,
                currentMasteryLevel = sourceItem.masteryLevel,
                quality = quality
            )
            val updatedItem = sourceItem.copy(
                masteryLevel = srs.masteryLevel,
                intervalDays = srs.intervalDays,
                easeFactor = srs.easeFactor,
                nextReviewAt = srs.nextReviewAt
            )
            allSourceWords = allSourceWords.map {
                if (it.word.id == sourceItem.word.id) updatedItem else it
            }
            viewModelScope.launch {
                repository.recordSpacedStudyOutcome(targetListId, sourceItem, quality)
            }
            srs
        } else {
            null
        }

        val hint = scheduled?.let {
            if (it.intervalDays <= 0f) {
                "Повторение: сегодня"
            } else {
                "Повтор через ${SpacedRepetitionScheduler.formatIntervalHint(it.intervalDays)}"
            }
        }

        val updatedQ = q.copy(selectedOptionId = optionId, nextReviewHint = hint)
        val updatedList = state.quizQuestions.toMutableList().apply {
            set(state.quizIndex, updatedQ)
        }

        speechManager.speak(q.target.simplified, preferences.value.speechRate)

        val updatedMistakes = if (!isCorrect && sourceItem != null &&
            state.mistakeWords.none { it.word.id == q.target.id }
        ) {
            state.mistakeWords + sourceItem
        } else {
            state.mistakeWords
        }

        _uiState.value = state.copy(
            quizQuestions = updatedList,
            attempts = state.attempts + 1,
            correct = state.correct + if (isCorrect) 1 else 0,
            sealsEarned = state.sealsEarned + if (isCorrect) 1 else 0,
            mistakeWords = updatedMistakes
        )
    }

    fun advanceQuiz() {
        val state = _uiState.value
        val next = state.quizIndex + 1
        if (next >= state.quizQuestions.size) {
            _uiState.value = state.copy(
                summary = StudySummary(
                    totalAttempts = state.attempts,
                    correctCount = state.correct,
                    sealsEarned = state.sealsEarned,
                    mistakeWordIds = state.mistakeWords.map { it.word.id }
                )
            )
        } else {
            _uiState.value = state.copy(quizIndex = next)
        }
    }

    // ---- Cloze ----
    fun toggleClozeTranslationHint() {
        val state = _uiState.value
        _uiState.value = state.copy(clozeShowTranslationHint = !state.clozeShowTranslationHint)
    }

    fun toggleClozePinyinHint() {
        val state = _uiState.value
        _uiState.value = state.copy(clozeShowPinyinHint = !state.clozeShowPinyinHint)
    }

    fun selectClozeOption(optionId: String) {
        val state = _uiState.value
        val q = state.clozeQuestions.getOrNull(state.clozeIndex) ?: return
        if (q.isAnswered) return

        val isCorrect = optionId == q.target.id
        val quality = if (isCorrect) ReviewQuality.GOOD else ReviewQuality.AGAIN
        val sourceItem = allSourceWords.firstOrNull { it.word.id == q.target.id }
        val targetListId = if (dueOnly) sourceItem?.listId else listId

        if (sourceItem != null) {
            viewModelScope.launch {
                repository.recordSpacedStudyOutcome(targetListId, sourceItem, quality)
            }
        }

        val updatedQ = q.copy(selectedOptionId = optionId)
        val updatedList = state.clozeQuestions.toMutableList().apply {
            set(state.clozeIndex, updatedQ)
        }

        speechManager.speak(q.sentence.zh, preferences.value.speechRate)

        val updatedMistakes = if (!isCorrect && sourceItem != null &&
            state.mistakeWords.none { it.word.id == q.target.id }
        ) {
            state.mistakeWords + sourceItem
        } else {
            state.mistakeWords
        }

        _uiState.value = state.copy(
            clozeQuestions = updatedList,
            attempts = state.attempts + 1,
            correct = state.correct + if (isCorrect) 1 else 0,
            sealsEarned = state.sealsEarned + if (isCorrect) 1 else 0,
            mistakeWords = updatedMistakes
        )
    }

    fun advanceCloze() {
        val state = _uiState.value
        val next = state.clozeIndex + 1
        if (next >= state.clozeQuestions.size) {
            _uiState.value = state.copy(
                summary = StudySummary(
                    totalAttempts = state.attempts,
                    correctCount = state.correct,
                    sealsEarned = state.sealsEarned,
                    mistakeWordIds = state.mistakeWords.map { it.word.id }
                )
            )
        } else {
            _uiState.value = state.copy(
                clozeIndex = next,
                clozeShowTranslationHint = false,
                clozeShowPinyinHint = false
            )
        }
    }

    fun retryMistakes() {
        val mistakeIds = _uiState.value.summary?.mistakeWordIds?.toSet() ?: return
        if (mistakeIds.isNotEmpty()) {
            loadAndStartSession(subsetWordIds = mistakeIds)
        }
    }

    class Factory(
        private val listId: Long?,
        private val categoryId: Long?,
        private val dueOnly: Boolean,
        private val mode: StudyMode,
        private val title: String,
        private val repository: LiBaiRepository,
        private val settingsDataStore: SettingsDataStore,
        private val speechManager: ChineseSpeechManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudyViewModel(
                listId = listId,
                categoryId = categoryId,
                dueOnly = dueOnly,
                initialMode = mode,
                initialTitle = title,
                repository = repository,
                settingsDataStore = settingsDataStore,
                speechManager = speechManager
            ) as T
        }
    }
}
