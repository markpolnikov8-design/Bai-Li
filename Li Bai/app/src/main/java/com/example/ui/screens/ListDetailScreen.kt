package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserPreferences
import com.example.data.local.entity.WordWithMastery
import com.example.data.model.MasteryStatus
import com.example.ui.components.BookFrameCard
import com.example.ui.components.HskSealBadge
import com.example.ui.components.PinyinText
import com.example.ui.components.SpeakerIconButton
import com.example.ui.components.formatRussianWordCount
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LiBaiTheme
import com.example.ui.theme.NotoSerifScFontFamily

enum class StudyMode(val routeArg: String, val title: String) {
    FLASHCARDS("flashcards", "Карточки"),
    QUIZ("quiz", "Тест: 1 из 4"),
    CLOZE("cloze", "Предложение с пропуском")
}

@Composable
fun ListDetailScreen(
    title: String,
    subtitle: String?,
    words: List<WordWithMastery>,
    preferences: UserPreferences,
    isCategoryView: Boolean,
    onBack: () -> Unit,
    onStartStudy: (StudyMode) -> Unit,
    onWordClick: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onRemoveWord: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LiBaiTheme.colors
    val masteredCount = words.count { it.masteryLevel >= 3 }
    val learningCount = words.count { it.masteryLevel in 1..2 }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("back_from_list_detail")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            tint = colors.pineSootInk
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.pineSootInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val stats = buildString {
                            if (!subtitle.isNullOrBlank()) {
                                append(subtitle)
                                append(" · ")
                            }
                            append(formatRussianWordCount(words.size))
                            if (words.isNotEmpty()) {
                                append(" · выучено $masteredCount")
                            }
                        }
                        Text(
                            text = stats,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.dilutedInk
                        )
                    }
                }
            }

            // Mastery Summary Strip
            if (words.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.agedXuanSurface,
                        border = BorderStroke(1.dp, colors.borderHairline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatPill("Новые", words.count { it.masteryLevel == 0 }, colors.dilutedInk)
                            StatPill("В процессе", learningCount, colors.ochreGold)
                            StatPill("Выучено", masteredCount, colors.celadonJade)
                        }
                    }
                }
            }

            // 3 Study Mode Launch Cards
            if (words.isNotEmpty()) {
                item {
                    Text(
                        text = "Режимы запоминания",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.pineSootInk
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudyModeLaunchCard(
                            title = "Карточки",
                            description = "Устная проверка на память · перелистывание свитка",
                            icon = Icons.Rounded.Style,
                            accent = colors.cinnabarSeal,
                            onClick = { onStartStudy(StudyMode.FLASHCARDS) },
                            tag = "launch_flashcards_button"
                        )
                        StudyModeLaunchCard(
                            title = "Тест: 1 из 4",
                            description = "Выбор иероглифа или перевода с подбором вариантов",
                            icon = Icons.Rounded.Quiz,
                            accent = colors.mineralIndigo,
                            onClick = { onStartStudy(StudyMode.QUIZ) },
                            tag = "launch_quiz_button"
                        )
                        StudyModeLaunchCard(
                            title = "Предложение с пропуском",
                            description = "Контекстное чтение и вставка слова в живую фразу",
                            icon = Icons.Rounded.Translate,
                            accent = colors.celadonJade,
                            onClick = { onStartStudy(StudyMode.CLOZE) },
                            tag = "launch_cloze_button"
                        )
                    }
                }
            }

            // Word List Section
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Слова в подборке",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.pineSootInk
                )
            }

            if (words.isEmpty()) {
                item {
                    BookFrameCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = colors.cinnabarSeal.copy(alpha = 0.7f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Тетрадь пока пуста",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.pineSootInk
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Найдите нужные слова через поиск на главном экране или в «Архиве HSK» и нажмите «Добавить в список».",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.dilutedInk
                            )
                        }
                    }
                }
            } else {
                items(words, key = { it.word.id }) { item ->
                    val status = item.masteryStatus
                    val statusColor = when (status) {
                        MasteryStatus.MASTERED -> colors.celadonJade
                        MasteryStatus.LEARNING -> colors.ochreGold
                        MasteryStatus.REPEAT -> colors.cinnabarSeal
                        MasteryStatus.NEW -> colors.mutedWash
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onWordClick(item.word.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.ivoryXuanCard,
                        border = BorderStroke(1.dp, colors.borderHairline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = item.word.simplified,
                                        fontFamily = NotoSerifScFontFamily,
                                        fontSize = 22.sp,
                                        color = colors.pineSootInk
                                    )
                                    PinyinText(
                                        pinyin = item.word.pinyin,
                                        toneColorsEnabled = preferences.toneColorsEnabled,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = InterFontFamily,
                                            fontSize = 14.sp
                                        )
                                    )
                                    HskSealBadge(level = item.word.hskLevel)
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = item.word.russianTranslation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.dilutedInk
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = status.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor
                                )
                            }

                            SpeakerIconButton(
                                onClick = { onSpeak(item.word.simplified) },
                                contentDescriptionText = "Озвучить ${item.word.simplified}"
                            )

                            if (!isCategoryView && onRemoveWord != null) {
                                IconButton(
                                    onClick = { onRemoveWord(item.word.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Убрать слово из списка",
                                        tint = colors.mutedWash
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LiBaiTheme.colors.dilutedInk
        )
    }
}

@Composable
private fun StudyModeLaunchCard(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    val colors = LiBaiTheme.colors
    BookFrameCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        onClick = onClick,
        bracketColor = accent.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.pineSootInk
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.dilutedInk
                )
            }
        }
    }
}
