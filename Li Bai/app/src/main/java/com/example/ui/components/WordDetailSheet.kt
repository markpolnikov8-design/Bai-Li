package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserPreferences
import com.example.data.local.entity.WordEntity
import com.example.data.local.entity.WordListSummary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LiBaiTheme
import com.example.ui.theme.LiterataFontFamily
import com.example.ui.theme.NotoSerifScFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WordDetailBottomSheet(
    word: WordEntity,
    preferences: UserPreferences,
    userLists: List<WordListSummary>,
    wordListIds: List<Long>,
    onDismiss: () -> Unit,
    onSpeak: (String) -> Unit,
    onToggleInList: (Long, Boolean) -> Unit,
    onCreateListWithWord: (String) -> Unit
) {
    val colors = LiBaiTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAddToListSheet by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.ivoryXuanCard,
        contentColor = colors.pineSootInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            // Top bar: HSK seal + POS + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HskSealBadge(level = word.hskLevel)
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = colors.agedXuanSurface
                    ) {
                        Text(
                            text = word.partOfSpeech,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.dilutedInk
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_word_detail_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть карточку слова",
                        tint = colors.dilutedInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Hanzi + Traditional + Speaker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = word.simplified,
                            fontFamily = NotoSerifScFontFamily,
                            fontSize = 44.sp,
                            lineHeight = 50.sp,
                            color = colors.pineSootInk
                        )
                        if (preferences.showTraditional && word.traditional != word.simplified) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "（${word.traditional}）",
                                fontFamily = NotoSerifScFontFamily,
                                fontSize = 22.sp,
                                color = colors.mutedWash,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    PinyinText(
                        pinyin = word.pinyin,
                        toneColorsEnabled = preferences.toneColorsEnabled,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 18.sp
                        )
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.agedXuanSurface,
                    border = BorderStroke(1.dp, colors.borderHairline)
                ) {
                    SpeakerIconButton(
                        onClick = { onSpeak(word.simplified) },
                        contentDescriptionText = "Озвучить слово ${word.simplified}",
                        modifier = Modifier.testTag("word_detail_speak_button")
                    )
                }
            }

            // Measure word chip if available
            if (!word.measureWord.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.mineralIndigo.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, colors.mineralIndigo.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "Счётное слово: ${word.measureWord}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mineralIndigo
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            LiteratiDivider()
            Spacer(modifier = Modifier.height(14.dp))

            // Translations
            Text(
                text = word.russianTranslation,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.pineSootInk
            )

            if (word.detailedMeaning.isNotBlank() && word.detailedMeaning != word.russianTranslation) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = word.detailedMeaning,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.dilutedInk
                )
            }

            // Examples
            val examples = word.examples
            if (examples.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Примеры употребления",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.pineSootInk
                )
                Spacer(modifier = Modifier.height(10.dp))

                examples.forEachIndexed { idx, ex ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (idx < examples.lastIndex) 10.dp else 0.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = colors.agedXuanSurface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.borderHairline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = colors.mineralIndigo.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = ex.contextTag,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.mineralIndigo
                                    )
                                }
                                SpeakerIconButton(
                                    onClick = { onSpeak(ex.zh) },
                                    contentDescriptionText = "Озвучить пример ${idx + 1}",
                                    tint = colors.mineralIndigo
                                )
                            }
                            Text(
                                text = ex.zh,
                                fontFamily = NotoSerifScFontFamily,
                                fontSize = 19.sp,
                                lineHeight = 27.sp,
                                color = colors.pineSootInk
                            )
                            if (ex.pinyin.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                PinyinText(
                                    pinyin = ex.pinyin,
                                    toneColorsEnabled = preferences.toneColorsEnabled,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.sp
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = ex.ru,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = LiterataFontFamily
                                ),
                                color = colors.dilutedInk
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Primary Cinnabar Seal Action: Add to list
            Button(
                onClick = { showAddToListSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("add_word_to_list_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.cinnabarSeal,
                    contentColor = colors.ivoryXuanCard
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val inCount = wordListIds.size
                Text(
                    text = if (inCount == 0) "Добавить в список" else "В списках ($inCount) · Изменить",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showAddToListSheet) {
        AddToListChecklistSheet(
            word = word,
            userLists = userLists,
            selectedListIds = wordListIds.toSet(),
            onToggleInList = onToggleInList,
            onCreateNewList = onCreateListWithWord,
            onDismiss = { showAddToListSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddToListChecklistSheet(
    word: WordEntity,
    userLists: List<WordListSummary>,
    selectedListIds: Set<Long>,
    onToggleInList: (Long, Boolean) -> Unit,
    onCreateNewList: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LiBaiTheme.colors
    var showCreateField by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.ivoryXuanCard,
        contentColor = colors.pineSootInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Сохранить в тетрадь",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.pineSootInk
                    )
                    Text(
                        text = "${word.simplified} · ${word.russianTranslation}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.dilutedInk
                    )
                }
                CinnabarSealEmblem(
                    text = "印",
                    size = 30.dp,
                    fontSizeSp = 12f,
                    highlighted = selectedListIds.isNotEmpty()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (userLists.isEmpty()) {
                Text(
                    text = "У вас пока нет списков. Создайте первый список ниже.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.dilutedInk
                )
                Spacer(modifier = Modifier.height(12.dp))
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    userLists.forEach { list ->
                        val checked = list.id in selectedListIds
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleInList(list.id, !checked) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (checked) colors.cinnabarSeal.copy(alpha = 0.08f) else colors.agedXuanSurface.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (checked) colors.cinnabarSeal.copy(alpha = 0.45f) else colors.borderHairline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onToggleInList(list.id, it) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.cinnabarSeal,
                                        checkmarkColor = colors.ivoryXuanCard
                                    )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = list.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.pineSootInk
                                    )
                                    val sub = buildString {
                                        if (!list.categoryName.isNullOrBlank()) {
                                            append(list.categoryName)
                                            append(" · ")
                                        }
                                        append(formatRussianWordCount(list.totalWords))
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.dilutedInk
                                    )
                                }
                                if (checked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Добавлено",
                                        tint = colors.cinnabarSeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedVisibility(
                visible = showCreateField,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = newListName,
                        onValueChange = { newListName = it },
                        label = { Text("Название нового списка") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(onClick = { showCreateField = false }) {
                            Text("Отмена")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (newListName.isNotBlank()) {
                                    onCreateNewList(newListName)
                                    newListName = ""
                                    showCreateField = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.cinnabarSeal,
                                contentColor = colors.ivoryXuanCard
                            )
                        ) {
                            Text("Создать и добавить")
                        }
                    }
                }
            }

            if (!showCreateField) {
                OutlinedButton(
                    onClick = { showCreateField = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("inline_create_list_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.cinnabarSeal.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.cinnabarSeal
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+ Создать список",
                        color = colors.cinnabarSeal
                    )
                }
            }
        }
    }
}
