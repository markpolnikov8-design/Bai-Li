package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.UserPreferences
import com.example.data.local.entity.WordEntity
import com.example.data.local.entity.WordSummary
import com.example.data.model.HskLevel
import com.example.ui.components.BookFrameCard
import com.example.ui.components.CinnabarSealEmblem
import com.example.ui.components.HskSealBadge
import com.example.ui.components.PinyinText
import com.example.ui.components.SpeakerIconButton
import com.example.ui.components.formatRussianWordCount
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LiBaiTheme
import com.example.ui.theme.NotoSerifScFontFamily

@Composable
fun ArchiveScreen(
    preferences: UserPreferences,
    totalWordCount: Int,
    wordOfTheDay: WordEntity?,
    selectedHsk: HskLevel?,
    searchQuery: String,
    words: List<WordSummary>,
    filteredTotalCount: Int,
    canLoadMore: Boolean,
    onHskSelected: (HskLevel?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onLoadMore: () -> Unit,
    onWordClick: (String) -> Unit,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiBaiTheme.colors

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Архив HSK",
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.pineSootInk
                        )
                        Text(
                            text = "В базе: ${formatRussianWordCount(totalWordCount)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.dilutedInk
                        )
                    }
                    CinnabarSealEmblem(text = "典\n藏", size = 38.dp, fontSizeSp = 11f)
                }
            }

            // Word of the Day Calligraphic Card
            if (wordOfTheDay != null) {
                item {
                    BookFrameCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("word_of_the_day_card"),
                        onClick = { onWordClick(wordOfTheDay.id) },
                        containerColor = colors.ivoryXuanCard
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_tang_ink_banner),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .alpha(if (colors.isDark) 0.14f else 0.30f)
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = colors.ochreGold.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, colors.ochreGold.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "СЛОВО ДНЯ",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.ochreGold
                                        )
                                    }
                                    HskSealBadge(level = wordOfTheDay.hskLevel)
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = wordOfTheDay.simplified,
                                            fontFamily = NotoSerifScFontFamily,
                                            fontSize = 38.sp,
                                            lineHeight = 44.sp,
                                            color = colors.pineSootInk
                                        )
                                        PinyinText(
                                            pinyin = wordOfTheDay.pinyin,
                                            toneColorsEnabled = preferences.toneColorsEnabled,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = InterFontFamily
                                            )
                                        )
                                    }

                                    SpeakerIconButton(
                                        onClick = { onSpeak(wordOfTheDay.simplified) },
                                        contentDescriptionText = "Озвучить слово дня"
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = wordOfTheDay.russianTranslation,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.pineSootInk
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedButton(
                                    onClick = { onWordClick(wordOfTheDay.id) },
                                    modifier = Modifier.height(48.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, colors.cinnabarSeal.copy(alpha = 0.6f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = null,
                                        tint = colors.cinnabarSeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "+ В список и подробнее",
                                        color = colors.cinnabarSeal,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Archive Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "Фильтр в архиве (иероглиф, пиньинь, перевод)...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedWash,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.cinnabarSeal)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Очистить")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.ivoryXuanCard,
                        unfocusedContainerColor = colors.agedXuanSurface,
                        focusedBorderColor = colors.cinnabarSeal,
                        unfocusedBorderColor = colors.borderHairline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // HSK Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedHsk == null,
                        onClick = { onHskSelected(null) },
                        label = { Text("Все") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.cinnabarSeal,
                            selectedLabelColor = colors.ivoryXuanCard,
                            containerColor = colors.agedXuanSurface,
                            labelColor = colors.pineSootInk
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedHsk == null,
                            borderColor = colors.borderHairline
                        )
                    )

                    HskLevel.entries.forEach { level ->
                        val selected = selectedHsk == level
                        FilterChip(
                            selected = selected,
                            onClick = { onHskSelected(level) },
                            label = { Text(level.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (level == HskLevel.HSK_7_9) colors.ochreGold else colors.cinnabarSeal,
                                selectedLabelColor = colors.ivoryXuanCard,
                                containerColor = colors.agedXuanSurface,
                                labelColor = colors.pineSootInk
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colors.borderHairline
                            )
                        )
                    }
                }
            }

            item {
                val countLabel = if (searchQuery.isBlank() && filteredTotalCount > words.size) {
                    "Показано: ${words.size} из $filteredTotalCount"
                } else {
                    "Показано: ${formatRussianWordCount(words.size)}"
                }
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedWash
                )
            }

            if (words.isEmpty()) {
                item {
                    BookFrameCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Слова не найдены",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.pineSootInk
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Попробуйте выбрать другой уровень HSK или изменить поисковый запрос.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.dilutedInk
                            )
                        }
                    }
                }
            } else {
                items(words, key = { it.id }) { word ->
                    ArchiveWordCard(
                        word = word,
                        preferences = preferences,
                        onClick = { onWordClick(word.id) },
                        onSpeak = { onSpeak(word.simplified) }
                    )
                }

                if (canLoadMore) {
                    item(key = "load_more_footer") {
                        OutlinedButton(
                            onClick = onLoadMore,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("archive_load_more_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.cinnabarSeal.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.ivoryXuanCard,
                                contentColor = colors.cinnabarSeal
                            )
                        ) {
                            Text(
                                text = "Показать ещё (осталось ${(filteredTotalCount - words.size).coerceAtLeast(0)})",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveWordCard(
    word: WordSummary,
    preferences: UserPreferences,
    onClick: () -> Unit,
    onSpeak: () -> Unit
) {
    val colors = LiBaiTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = colors.ivoryXuanCard,
        border = BorderStroke(1.dp, colors.borderHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = word.simplified,
                        fontFamily = NotoSerifScFontFamily,
                        fontSize = 23.sp,
                        color = colors.pineSootInk
                    )
                    if (preferences.showTraditional && word.traditional != word.simplified) {
                        Text(
                            text = "(${word.traditional})",
                            fontFamily = NotoSerifScFontFamily,
                            fontSize = 15.sp,
                            color = colors.mutedWash
                        )
                    }
                    PinyinText(
                        pinyin = word.pinyin,
                        toneColorsEnabled = preferences.toneColorsEnabled,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp
                        )
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = word.russianTranslation,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.dilutedInk
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                HskSealBadge(level = word.hskLevel)
                Spacer(modifier = Modifier.height(2.dp))
                SpeakerIconButton(
                    onClick = onSpeak,
                    contentDescriptionText = "Озвучить ${word.simplified}"
                )
            }
        }
    }
}
