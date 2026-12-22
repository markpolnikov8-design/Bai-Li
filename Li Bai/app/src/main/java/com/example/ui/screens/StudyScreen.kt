package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserPreferences
import com.example.data.local.entity.WordWithMastery
import com.example.data.model.ReviewQuality
import com.example.data.model.SpacedRepetitionScheduler
import com.example.ui.components.BookFrameCard
import com.example.ui.components.CinnabarSealEmblem
import com.example.ui.components.HskSealBadge
import com.example.ui.components.LiteratiDivider
import com.example.ui.components.PinyinText
import com.example.ui.components.SpeakerIconButton
import com.example.ui.components.formatRussianWordCount
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LiBaiTheme
import com.example.ui.theme.NotoSerifScFontFamily
import com.example.ui.viewmodel.ClozeQuestion
import com.example.ui.viewmodel.QuizDirection
import com.example.ui.viewmodel.QuizQuestion
import com.example.ui.viewmodel.StudySummary
import com.example.ui.viewmodel.StudyUiState

@Composable
fun StudyScreen(
    state: StudyUiState,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onFlipCard: () -> Unit,
    onGradeFlashcard: (Int) -> Unit,
    onToggleQuizDirection: () -> Unit,
    onSelectQuizOption: (String) -> Unit,
    onAdvanceQuiz: () -> Unit,
    onToggleClozeTranslationHint: () -> Unit,
    onToggleClozePinyinHint: () -> Unit,
    onSelectClozeOption: (String) -> Unit,
    onAdvanceCloze: () -> Unit,
    onRetryMistakes: () -> Unit,
    onSwitchMode: (StudyMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LiBaiTheme.colors

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("study_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Вернуться к списку",
                        tint = colors.pineSootInk
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.mode.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.pineSootInk
                    )
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.dilutedInk
                    )
                }
            }

            if (state.dueOnly && state.summary == null && state.emptyMessage == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(StudyMode.FLASHCARDS, StudyMode.QUIZ).forEach { m ->
                        FilterChip(
                            selected = state.mode == m,
                            onClick = { onSwitchMode(m) },
                            label = { Text(m.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.cinnabarSeal,
                                selectedLabelColor = colors.ivoryXuanCard,
                                containerColor = colors.agedXuanSurface
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.cinnabarSeal)
                    }
                }

                state.emptyMessage != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        BookFrameCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CinnabarSealEmblem(text = "空\n白", size = 40.dp, fontSizeSp = 12f)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = state.emptyMessage,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.pineSootInk,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onBack,
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.cinnabarSeal)
                                ) {
                                    Text("Вернуться к списку")
                                }
                            }
                        }
                    }
                }

                state.summary != null -> {
                    StudySummaryView(
                        summary = state.summary,
                        onRetryMistakes = onRetryMistakes,
                        onReturnToList = onBack
                    )
                }

                state.mode == StudyMode.FLASHCARDS -> {
                    val item = state.flashcardQueue.getOrNull(state.flashcardIndex)
                    if (item != null) {
                        FlashcardsContent(
                            item = item,
                            index = state.flashcardIndex,
                            total = state.flashcardQueue.size,
                            isFlipped = state.isCardFlipped,
                            preferences = preferences,
                            onFlip = onFlipCard,
                            onSpeak = onSpeak,
                            onGrade = onGradeFlashcard
                        )
                    }
                }

                state.mode == StudyMode.QUIZ -> {
                    val question = state.quizQuestions.getOrNull(state.quizIndex)
                    if (question != null) {
                        QuizContent(
                            question = question,
                            index = state.quizIndex,
                            total = state.quizQuestions.size,
                            direction = state.quizDirection,
                            preferences = preferences,
                            onToggleDirection = onToggleQuizDirection,
                            onSelectOption = onSelectQuizOption,
                            onSpeak = onSpeak,
                            onAdvance = onAdvanceQuiz
                        )
                    }
                }

                state.mode == StudyMode.CLOZE -> {
                    val question = state.clozeQuestions.getOrNull(state.clozeIndex)
                    if (question != null) {
                        ClozeContent(
                            question = question,
                            index = state.clozeIndex,
                            total = state.clozeQuestions.size,
                            skippedCount = state.skippedWithoutExamplesCount,
                            showTranslationHint = state.clozeShowTranslationHint,
                            showPinyinHint = state.clozeShowPinyinHint,
                            preferences = preferences,
                            onToggleTranslationHint = onToggleClozeTranslationHint,
                            onTogglePinyinHint = onToggleClozePinyinHint,
                            onSelectOption = onSelectClozeOption,
                            onSpeak = onSpeak,
                            onAdvance = onAdvanceCloze
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyProgressHeader(index: Int, total: Int) {
    val colors = LiBaiTheme.colors
    val progress = ((index + 1).toFloat() / maxOf(total, 1)).coerceIn(0f, 1f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Прогресс",
                style = MaterialTheme.typography.labelMedium,
                color = colors.dilutedInk
            )
            Text(
                text = "${index + 1} / $total",
                style = MaterialTheme.typography.labelLarge,
                color = colors.cinnabarSeal
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = colors.cinnabarSeal,
            trackColor = colors.agedXuanSurface
        )
    }
}

@Composable
private fun FlashcardsContent(
    item: WordWithMastery,
    index: Int,
    total: Int,
    isFlipped: Boolean,
    preferences: UserPreferences,
    onFlip: () -> Unit,
    onSpeak: (String) -> Unit,
    onGrade: (Int) -> Unit
) {
    val colors = LiBaiTheme.colors
    var localFrontPinyinVisible by remember(item.word.id, preferences.showPinyinOnCardFront) {
        mutableStateOf(preferences.showPinyinOnCardFront)
    }

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "cardFlip"
    )
    val isShowingBack = rotation > 90f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StudyProgressHeader(index = index, total = total)

        // 3D Flipping Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 12f * density
                }
                .testTag("flashcard_surface")
        ) {
            if (!isShowingBack) {
                // FRONT FACE
                BookFrameCard(
                    modifier = Modifier.fillMaxSize(),
                    onClick = onFlip
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { localFrontPinyinVisible = !localFrontPinyinVisible }
                            ) {
                                Icon(
                                    imageVector = if (localFrontPinyinVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = "Показать или скрыть пиньинь",
                                    tint = colors.dilutedInk
                                )
                            }
                            HskSealBadge(level = item.word.hskLevel)
                            SpeakerIconButton(
                                onClick = { onSpeak(item.word.simplified) },
                                contentDescriptionText = "Озвучить ${item.word.simplified}"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = item.word.simplified,
                                fontFamily = NotoSerifScFontFamily,
                                fontSize = 54.sp,
                                lineHeight = 62.sp,
                                color = colors.pineSootInk,
                                textAlign = TextAlign.Center
                            )
                            if (preferences.showTraditional && item.word.traditional != item.word.simplified) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "（${item.word.traditional}）",
                                    fontFamily = NotoSerifScFontFamily,
                                    fontSize = 20.sp,
                                    color = colors.mutedWash
                                )
                            }
                            AnimatedVisibility(
                                visible = localFrontPinyinVisible,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                PinyinText(
                                    pinyin = item.word.pinyin,
                                    toneColorsEnabled = preferences.toneColorsEnabled,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = InterFontFamily,
                                        fontSize = 20.sp
                                    ),
                                    modifier = Modifier.padding(top = 10.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = null,
                                tint = colors.mutedWash,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Нажмите, чтобы перевернуть карточку",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.mutedWash
                            )
                        }
                    }
                }
            } else {
                // BACK FACE (mirror rotationY = 180f so text reads left-to-right)
                BookFrameCard(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f },
                    onClick = onFlip
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.word.simplified,
                                    fontFamily = NotoSerifScFontFamily,
                                    fontSize = 28.sp,
                                    color = colors.pineSootInk
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                PinyinText(
                                    pinyin = item.word.pinyin,
                                    toneColorsEnabled = preferences.toneColorsEnabled,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = InterFontFamily
                                    )
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                HskSealBadge(level = item.word.hskLevel)
                                SpeakerIconButton(
                                    onClick = { onSpeak(item.word.simplified) },
                                    contentDescriptionText = "Озвучить слово"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = item.word.partOfSpeech,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.dilutedInk
                            )
                            if (!item.word.measureWord.isNullOrBlank()) {
                                Text(
                                    text = "· Сч. сл.: ${item.word.measureWord}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.mineralIndigo
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        LiteratiDivider()
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = item.word.russianTranslation,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.pineSootInk
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        item.word.examples.take(2).forEach { ex ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = colors.agedXuanSurface.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, colors.borderHairline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ex.zh,
                                            fontFamily = NotoSerifScFontFamily,
                                            fontSize = 17.sp,
                                            color = colors.pineSootInk
                                        )
                                        Text(
                                            text = ex.ru,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.dilutedInk
                                        )
                                    }
                                    SpeakerIconButton(
                                        onClick = { onSpeak(ex.zh) },
                                        contentDescriptionText = "Озвучить пример",
                                        tint = colors.mineralIndigo
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Self-grading buttons (enabled smoothly after flip) with predicted SM-2/FSRS interval hints
        AnimatedVisibility(
            visible = isFlipped,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val againHint = "сейчас"
            val hardSchedule = remember(item.word.id, item.intervalDays, item.easeFactor) {
                SpacedRepetitionScheduler.schedule(
                    item.intervalDays, item.easeFactor, item.masteryLevel, ReviewQuality.HARD
                )
            }
            val goodSchedule = remember(item.word.id, item.intervalDays, item.easeFactor) {
                SpacedRepetitionScheduler.schedule(
                    item.intervalDays, item.easeFactor, item.masteryLevel, ReviewQuality.GOOD
                )
            }
            val hardHint = SpacedRepetitionScheduler.formatIntervalHint(hardSchedule.intervalDays)
            val goodHint = SpacedRepetitionScheduler.formatIntervalHint(goodSchedule.intervalDays)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onGrade(1) },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("grade_repeat_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.cinnabarSeal.copy(alpha = 0.65f))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Заново", color = colors.cinnabarSeal, style = MaterialTheme.typography.labelLarge)
                        Text(againHint, color = colors.cinnabarSeal.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                    }
                }
                OutlinedButton(
                    onClick = { onGrade(2) },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("grade_hard_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.ochreGold.copy(alpha = 0.7f))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Трудно", color = colors.ochreGold, style = MaterialTheme.typography.labelLarge)
                        Text(hardHint, color = colors.ochreGold.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Button(
                    onClick = { onGrade(3) },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("grade_know_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.celadonJade,
                        contentColor = colors.ivoryXuanCard
                    )
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Помню", style = MaterialTheme.typography.labelLarge)
                        Text(goodHint, color = colors.ivoryXuanCard.copy(alpha = 0.88f), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (!isFlipped) {
            Button(
                onClick = onFlip,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("show_answer_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.cinnabarSeal,
                    contentColor = colors.ivoryXuanCard
                )
            ) {
                Text("Показать ответ", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun QuizContent(
    question: QuizQuestion,
    index: Int,
    total: Int,
    direction: QuizDirection,
    preferences: UserPreferences,
    onToggleDirection: () -> Unit,
    onSelectOption: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onAdvance: () -> Unit
) {
    val colors = LiBaiTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudyProgressHeader(index = index, total = total)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            FilterChip(
                selected = false,
                onClick = onToggleDirection,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.mineralIndigo
                    )
                },
                label = { Text(direction.label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.agedXuanSurface,
                    labelColor = colors.pineSootInk
                )
            )
        }

        BookFrameCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HskSealBadge(level = question.target.hskLevel)
                    SpeakerIconButton(
                        onClick = { onSpeak(question.target.simplified) },
                        contentDescriptionText = "Озвучить слово"
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (direction == QuizDirection.HANZI_TO_RU) {
                    Text(
                        text = question.target.simplified,
                        fontFamily = NotoSerifScFontFamily,
                        fontSize = 46.sp,
                        lineHeight = 52.sp,
                        color = colors.pineSootInk
                    )
                    if (question.isAnswered) {
                        Spacer(modifier = Modifier.height(6.dp))
                        PinyinText(
                            pinyin = question.target.pinyin,
                            toneColorsEnabled = preferences.toneColorsEnabled,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = InterFontFamily)
                        )
                    }
                } else {
                    Text(
                        text = question.target.russianTranslation,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.pineSootInk,
                        textAlign = TextAlign.Center
                    )
                    if (question.isAnswered) {
                        Spacer(modifier = Modifier.height(6.dp))
                        PinyinText(
                            pinyin = question.target.pinyin,
                            toneColorsEnabled = preferences.toneColorsEnabled,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = InterFontFamily)
                        )
                    }
                }
                if (question.isAnswered && !question.nextReviewHint.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (question.isCorrect) colors.celadonJade.copy(alpha = 0.12f) else colors.cinnabarSeal.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = question.nextReviewHint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (question.isCorrect) colors.celadonJade else colors.cinnabarSeal
                        )
                    }
                }
            }
        }

        // 4 tactile paper-slip answer buttons
        question.options.forEach { opt ->
            val isSelected = question.selectedOptionId == opt.id
            val isTarget = opt.id == question.target.id

            val bgColor = when {
                !question.isAnswered -> colors.ivoryXuanCard
                isTarget -> colors.celadonJade.copy(alpha = 0.16f)
                isSelected -> colors.cinnabarSeal.copy(alpha = 0.14f)
                else -> colors.ivoryXuanCard.copy(alpha = 0.65f)
            }
            val borderColor = when {
                !question.isAnswered -> colors.borderHairline
                isTarget -> colors.celadonJade
                isSelected -> colors.cinnabarSeal
                else -> colors.borderHairline
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !question.isAnswered) {
                        onSelectOption(opt.id)
                    }
                    .testTag("quiz_option_${opt.id}"),
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                border = BorderStroke(if (question.isAnswered && (isTarget || isSelected)) 1.5.dp else 1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (direction == QuizDirection.HANZI_TO_RU) {
                        Text(
                            text = opt.russianTranslation,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.pineSootInk,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = opt.simplified,
                                fontFamily = NotoSerifScFontFamily,
                                fontSize = 24.sp,
                                color = colors.pineSootInk
                            )
                            if (question.isAnswered) {
                                PinyinText(
                                    pinyin = opt.pinyin,
                                    toneColorsEnabled = preferences.toneColorsEnabled,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = InterFontFamily)
                                )
                            }
                        }
                    }

                    if (question.isAnswered && isTarget) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Верно",
                            tint = colors.celadonJade,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (question.isAnswered) {
            Button(
                onClick = onAdvance,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(bottom = 8.dp)
                    .testTag("quiz_next_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.cinnabarSeal,
                    contentColor = colors.ivoryXuanCard
                )
            ) {
                Text(
                    text = if (index + 1 >= total) "Завершить" else "Следующий вопрос",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ClozeContent(
    question: ClozeQuestion,
    index: Int,
    total: Int,
    skippedCount: Int,
    showTranslationHint: Boolean,
    showPinyinHint: Boolean,
    preferences: UserPreferences,
    onToggleTranslationHint: () -> Unit,
    onTogglePinyinHint: () -> Unit,
    onSelectOption: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onAdvance: () -> Unit
) {
    val colors = LiBaiTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudyProgressHeader(index = index, total = total)

        if (skippedCount > 0 && index == 0) {
            Text(
                text = "Пропущено слов без примеров предложений: $skippedCount",
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedWash
            )
        }

        // Cloze Sentence Card
        BookFrameCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = colors.mineralIndigo.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = question.sentence.contextTag,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mineralIndigo
                        )
                    }
                    SpeakerIconButton(
                        onClick = { onSpeak(question.sentence.zh) },
                        contentDescriptionText = "Озвучить предложение",
                        tint = colors.mineralIndigo
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Build sentence with [ ______ ] blank or animated filled target
                val annotatedSentence = buildAnnotatedString {
                    val full = question.sentence.zh
                    val targetWord = question.target.simplified
                    val idx = full.indexOf(targetWord)
                    if (idx >= 0) {
                        append(full.substring(0, idx))
                        if (question.isAnswered) {
                            withStyle(
                                SpanStyle(
                                    color = if (question.isCorrect) colors.celadonJade else colors.cinnabarSeal,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append(" $targetWord ")
                            }
                        } else {
                            withStyle(
                                SpanStyle(
                                    color = colors.cinnabarSeal,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append(" [ ______ ] ")
                            }
                        }
                        append(full.substring(idx + targetWord.length))
                    } else {
                        append(full)
                    }
                }

                Text(
                    text = annotatedSentence,
                    fontFamily = NotoSerifScFontFamily,
                    fontSize = 22.sp,
                    lineHeight = 32.sp,
                    color = colors.pineSootInk
                )

                AnimatedVisibility(visible = showPinyinHint || question.isAnswered) {
                    PinyinText(
                        pinyin = question.sentence.pinyin,
                        toneColorsEnabled = preferences.toneColorsEnabled,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp
                        ),
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }

                AnimatedVisibility(visible = showTranslationHint || question.isAnswered) {
                    Text(
                        text = question.sentence.ru,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.dilutedInk,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        // Helper Chips
        if (!question.isAnswered) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = showTranslationHint,
                    onClick = onToggleTranslationHint,
                    label = { Text("Подсказка: перевод") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.mineralIndigo,
                        selectedLabelColor = colors.ivoryXuanCard,
                        containerColor = colors.agedXuanSurface
                    )
                )
                FilterChip(
                    selected = showPinyinHint,
                    onClick = onTogglePinyinHint,
                    label = { Text("Пиньинь") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.mineralIndigo,
                        selectedLabelColor = colors.ivoryXuanCard,
                        containerColor = colors.agedXuanSurface
                    )
                )
            }
        }

        // 4 word options
        question.options.forEach { opt ->
            val isSelected = question.selectedOptionId == opt.id
            val isTarget = opt.id == question.target.id

            val bgColor = when {
                !question.isAnswered -> colors.ivoryXuanCard
                isTarget -> colors.celadonJade.copy(alpha = 0.16f)
                isSelected -> colors.cinnabarSeal.copy(alpha = 0.14f)
                else -> colors.ivoryXuanCard.copy(alpha = 0.65f)
            }
            val borderColor = when {
                !question.isAnswered -> colors.borderHairline
                isTarget -> colors.celadonJade
                isSelected -> colors.cinnabarSeal
                else -> colors.borderHairline
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !question.isAnswered) {
                        onSelectOption(opt.id)
                    }
                    .testTag("cloze_option_${opt.id}"),
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                border = BorderStroke(if (question.isAnswered && (isTarget || isSelected)) 1.5.dp else 1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = opt.simplified,
                            fontFamily = NotoSerifScFontFamily,
                            fontSize = 23.sp,
                            color = colors.pineSootInk
                        )
                        if (question.isAnswered || showPinyinHint) {
                            PinyinText(
                                pinyin = opt.pinyin,
                                toneColorsEnabled = preferences.toneColorsEnabled,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = InterFontFamily)
                            )
                        }
                    }

                    if (question.isAnswered) {
                        Text(
                            text = opt.russianTranslation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.dilutedInk
                        )
                    }
                }
            }
        }

        if (question.isAnswered) {
            Button(
                onClick = onAdvance,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(bottom = 8.dp)
                    .testTag("cloze_next_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.celadonJade,
                    contentColor = colors.ivoryXuanCard
                )
            ) {
                Text(
                    text = if (index + 1 >= total) "Итоги повторения" else "Следующее предложение",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun StudySummaryView(
    summary: StudySummary,
    onRetryMistakes: () -> Unit,
    onReturnToList: () -> Unit
) {
    val colors = LiBaiTheme.colors
    var sealPopped by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { sealPopped = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BookFrameCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CinnabarSealEmblem(
                    text = "印\n成",
                    size = 54.dp,
                    fontSizeSp = 16f,
                    highlighted = sealPopped
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Итоги повторения",
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.pineSootInk
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Отличная работа над китайской лексикой!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.dilutedInk
                )

                Spacer(modifier = Modifier.height(18.dp))
                LiteratiDivider()
                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryMetric("${summary.accuracyPercent}%", "Точность", colors.celadonJade)
                    SummaryMetric("${summary.totalAttempts}", "Проверено", colors.pineSootInk)
                    SummaryMetric("${summary.sealsEarned}", "Печатей", colors.cinnabarSeal)
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (summary.mistakeWordIds.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onRetryMistakes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("retry_mistakes_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.cinnabarSeal.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            tint = colors.cinnabarSeal
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Повторить ошибки (${formatRussianWordCount(summary.mistakeWordIds.size)})",
                            color = colors.cinnabarSeal
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Button(
                    onClick = onReturnToList,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("return_to_list_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.cinnabarSeal,
                        contentColor = colors.ivoryXuanCard
                    )
                ) {
                    Text("Вернуться к списку", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.displayMedium,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = LiBaiTheme.colors.dilutedInk
        )
    }
}
