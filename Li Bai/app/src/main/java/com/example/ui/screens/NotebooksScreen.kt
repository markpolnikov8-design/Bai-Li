package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserPreferences
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.WordListSummary
import com.example.data.local.entity.WordSummary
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
fun NotebooksScreen(
    preferences: UserPreferences,
    dueWordsCount: Int,
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    wordLists: List<WordListSummary>,
    searchQuery: String,
    searchResults: List<WordSummary>,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (Long?) -> Unit,
    onCreateCategory: (String, String) -> Unit,
    onRenameCategory: (CategoryEntity, String) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onCreateWordList: (String, String, Long?) -> Unit,
    onRenameWordList: (Long, String, Long?) -> Unit,
    onDeleteWordList: (Long) -> Unit,
    onOpenWordList: (Long) -> Unit,
    onStudyCategory: (Long, String) -> Unit,
    onStudyDueWords: () -> Unit,
    onWordClick: (String) -> Unit,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiBaiTheme.colors

    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var categoryToRename by remember { mutableStateOf<CategoryEntity?>(null) }
    var categoryToDelete by remember { mutableStateOf<CategoryEntity?>(null) }

    var showCreateListDialog by remember { mutableStateOf(false) }
    var listToEdit by remember { mutableStateOf<WordListSummary?>(null) }
    var listToDelete by remember { mutableStateOf<WordListSummary?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header with Cinnabar Seal Emblem 李白 and due-review badge
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        CinnabarSealEmblem(
                            text = "李\n白",
                            size = 42.dp,
                            fontSizeSp = 12f
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Li Bai",
                                style = MaterialTheme.typography.displayMedium,
                                color = colors.pineSootInk
                            )
                            Text(
                                text = "Тетради для слов и иероглифов",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.dilutedInk
                            )
                        }
                    }

                    if (dueWordsCount > 0) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onStudyDueWords)
                                .testTag("due_notification_badge"),
                            shape = RoundedCornerShape(10.dp),
                            color = colors.cinnabarSeal,
                            border = BorderStroke(1.dp, colors.ivoryXuanCard.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "К повторению сегодня: $dueWordsCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.ivoryXuanCard,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Smart Spaced Repetition Card ("Повторить слова к сроку")
            item {
                BookFrameCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("due_review_card"),
                    onClick = if (dueWordsCount > 0) onStudyDueWords else null,
                    bracketColor = if (dueWordsCount > 0) {
                        colors.cinnabarSeal.copy(alpha = 0.65f)
                    } else {
                        colors.celadonJade.copy(alpha = 0.55f)
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = if (dueWordsCount > 0) {
                                    "К повторению сегодня: $dueWordsCount"
                                } else {
                                    "На сегодня повторений нет"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (dueWordsCount > 0) colors.cinnabarSeal else colors.celadonJade
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (dueWordsCount > 0) {
                                    "Интервальное повторение по алгоритму памяти"
                                } else {
                                    "Все запланированные слова уже закреплены"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.dilutedInk
                            )
                        }

                        if (dueWordsCount > 0) {
                            Button(
                                onClick = onStudyDueWords,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("study_due_words_button"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.cinnabarSeal,
                                    contentColor = colors.ivoryXuanCard
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "Повторить слова к сроку",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Omni-Search Bar
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.agedXuanSurface,
                    border = BorderStroke(1.dp, colors.borderHairline)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = "Поиск по иероглифу, пиньинь или русскому слову...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedWash,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Поиск",
                                tint = colors.cinnabarSeal
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_omni_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Очистить поиск",
                                        tint = colors.dilutedInk
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.cinnabarSeal.copy(alpha = 0.6f),
                            unfocusedBorderColor = colors.agedXuanSurface,
                            focusedContainerColor = colors.ivoryXuanCard.copy(alpha = 0.7f),
                            unfocusedContainerColor = colors.agedXuanSurface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("omni_search_input")
                    )
                }
            }

            // Instant Search Results Dropdown / Panel
            if (searchQuery.isNotBlank()) {
                item {
                    BookFrameCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("omni_search_results_panel"),
                        containerColor = colors.ivoryXuanCard
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (searchResults.isEmpty()) {
                                        "Ничего не найдено"
                                    } else {
                                        "Найдено: ${formatRussianWordCount(searchResults.size)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.dilutedInk
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            if (searchResults.isEmpty()) {
                                Text(
                                    text = "Попробуйте ввести иероглиф (月), пиньинь (yueliang или yue4) или русское значение.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.mutedWash,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                searchResults.take(25).forEachIndexed { idx, word ->
                                    SearchWordRow(
                                        word = word,
                                        preferences = preferences,
                                        onClick = { onWordClick(word.id) },
                                        onSpeak = { onSpeak(word.simplified) }
                                    )
                                    if (idx < minOf(searchResults.lastIndex, 24)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(colors.borderHairline.copy(alpha = 0.5f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Category Filter Chips + "+ Категория"
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("Все разделы") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.cinnabarSeal,
                            selectedLabelColor = colors.ivoryXuanCard,
                            containerColor = colors.agedXuanSurface,
                            labelColor = colors.pineSootInk
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCategoryId == null,
                            borderColor = colors.borderHairline
                        )
                    )

                    categories.forEach { category ->
                        val isSelected = selectedCategoryId == category.id
                        var catMenuOpen by remember { mutableStateOf(false) }
                        Box {
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) catMenuOpen = true else onSelectCategory(category.id)
                                },
                                label = { Text(category.name) },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Действия с разделом",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.cinnabarSeal,
                                    selectedLabelColor = colors.ivoryXuanCard,
                                    selectedTrailingIconColor = colors.ivoryXuanCard,
                                    containerColor = colors.agedXuanSurface,
                                    labelColor = colors.pineSootInk
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = colors.borderHairline
                                )
                            )
                            DropdownMenu(
                                expanded = catMenuOpen,
                                onDismissRequest = { catMenuOpen = false },
                                containerColor = colors.ivoryXuanCard
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Учить весь раздел") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.School, contentDescription = null)
                                    },
                                    onClick = {
                                        catMenuOpen = false
                                        onStudyCategory(category.id, category.name)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Переименовать") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Edit, contentDescription = null)
                                    },
                                    onClick = {
                                        catMenuOpen = false
                                        categoryToRename = category
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Удалить раздел", color = colors.cinnabarSeal) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = null,
                                            tint = colors.cinnabarSeal
                                        )
                                    },
                                    onClick = {
                                        catMenuOpen = false
                                        categoryToDelete = category
                                    }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showCreateCategoryDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_category_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, colors.cinnabarSeal.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = null,
                            tint = colors.cinnabarSeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "+ Категория",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.cinnabarSeal
                        )
                    }
                }
            }

            // Optional "Учить раздел" banner when a specific category is selected
            val activeCategory = categories.firstOrNull { it.id == selectedCategoryId }
            if (activeCategory != null && wordLists.any { it.totalWords > 0 }) {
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeCategory.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.pineSootInk
                                )
                                if (activeCategory.description.isNotBlank()) {
                                    Text(
                                        text = activeCategory.description,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.dilutedInk,
                                        maxLines = 2
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onStudyCategory(activeCategory.id, activeCategory.name) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.mineralIndigo,
                                    contentColor = colors.ivoryXuanCard
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Учить раздел", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Word Lists rendered like thread-bound Chinese notebooks (线装书)
            if (wordLists.isEmpty()) {
                item {
                    BookFrameCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = colors.cinnabarSeal.copy(alpha = 0.7f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "В этом разделе пока нет тетрадей",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.pineSootInk
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Нажмите «+ Новый список», чтобы собрать собственную подборку иероглифов.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.dilutedInk
                            )
                        }
                    }
                }
            } else {
                items(wordLists, key = { it.id }) { summary ->
                    ThreadBoundNotebookCard(
                        summary = summary,
                        onOpen = { onOpenWordList(summary.id) },
                        onRename = { listToEdit = summary },
                        onDelete = { listToDelete = summary }
                    )
                }
            }
        }

        // Floating Action Button "+ Новый список"
        FloatingActionButton(
            onClick = { showCreateListDialog = true },
            containerColor = colors.cinnabarSeal,
            contentColor = colors.ivoryXuanCard,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("create_list_fab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Новый список", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    // Dialogs for Category & WordList CRUD
    if (showCreateCategoryDialog) {
        CategoryFormDialog(
            title = "Новая категория",
            initialName = "",
            initialDescription = "",
            confirmLabel = "Создать",
            onConfirm = { name, desc ->
                onCreateCategory(name, desc)
                showCreateCategoryDialog = false
            },
            onDismiss = { showCreateCategoryDialog = false }
        )
    }

    categoryToRename?.let { cat ->
        CategoryFormDialog(
            title = "Переименовать раздел",
            initialName = cat.name,
            initialDescription = cat.description,
            confirmLabel = "Сохранить",
            showDescriptionField = false,
            onConfirm = { name, _ ->
                onRenameCategory(cat, name)
                categoryToRename = null
            },
            onDismiss = { categoryToRename = null }
        )
    }

    categoryToDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            containerColor = colors.ivoryXuanCard,
            title = { Text("Удалить раздел «${cat.name}»?") },
            text = {
                Text("Сами списки слов не будут удалены — они перейдут в общий перечень без категории.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat.id)
                        categoryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cinnabarSeal)
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showCreateListDialog) {
        WordListFormDialog(
            dialogTitle = "Новый список слов",
            initialTitle = "",
            initialDescription = "",
            initialCategoryId = selectedCategoryId,
            categories = categories,
            confirmLabel = "Создать",
            onConfirm = { title, desc, catId ->
                onCreateWordList(title, desc, catId)
                showCreateListDialog = false
            },
            onDismiss = { showCreateListDialog = false }
        )
    }

    listToEdit?.let { list ->
        WordListFormDialog(
            dialogTitle = "Редактировать список",
            initialTitle = list.title,
            initialDescription = list.description,
            initialCategoryId = list.categoryId,
            categories = categories,
            confirmLabel = "Сохранить",
            showDescriptionField = false,
            onConfirm = { title, _, catId ->
                onRenameWordList(list.id, title, catId)
                listToEdit = null
            },
            onDismiss = { listToEdit = null }
        )
    }

    listToDelete?.let { list ->
        AlertDialog(
            onDismissRequest = { listToDelete = null },
            containerColor = colors.ivoryXuanCard,
            title = { Text("Удалить список «${list.title}»?") },
            text = {
                Text("Список будет удалён из ваших тетрадей, но сами слова останутся в общем словаре HSK.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWordList(list.id)
                        listToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cinnabarSeal)
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { listToDelete = null }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun ThreadBoundNotebookCard(
    summary: WordListSummary,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LiBaiTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }
    val progress = if (summary.totalWords > 0) {
        summary.masteredWords.toFloat() / summary.totalWords.toFloat()
    } else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .testTag("word_list_card_${summary.id}"),
        shape = RoundedCornerShape(12.dp),
        color = colors.ivoryXuanCard,
        border = BorderStroke(1.dp, colors.borderHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Thread-bound spine accent on the left (线装书)
                    val spineX = 14.dp.toPx()
                    drawLine(
                        color = colors.borderHairline,
                        start = Offset(spineX, 0f),
                        end = Offset(spineX, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    // 4 delicate thread binding stitches
                    val stitchPositions = listOf(0.18f, 0.39f, 0.61f, 0.82f)
                    stitchPositions.forEach { frac ->
                        val y = size.height * frac
                        drawLine(
                            color = colors.cinnabarSeal.copy(alpha = 0.55f),
                            start = Offset(4.dp.toPx(), y),
                            end = Offset(spineX, y),
                            strokeWidth = 1.8.dp.toPx()
                        )
                    }
                }
                .padding(start = 24.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!summary.categoryName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = colors.agedXuanSurface
                        ) {
                            Text(
                                text = summary.categoryName,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.dilutedInk
                            )
                        }
                    }
                    Text(
                        text = formatRussianWordCount(summary.totalWords),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedWash
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.pineSootInk
                )

                if (summary.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = summary.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.dilutedInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = colors.celadonJade,
                        trackColor = colors.agedXuanSurface
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Выучено ${summary.masteredWords}/${summary.totalWords}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (summary.masteredWords > 0) colors.celadonJade else colors.mutedWash
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Меню списка",
                            tint = colors.dilutedInk
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.ivoryXuanCard
                    ) {
                        DropdownMenuItem(
                            text = { Text("Переименовать") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Удалить", color = colors.cinnabarSeal) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.cinnabarSeal)
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpen),
                    shape = RoundedCornerShape(8.dp),
                    color = colors.cinnabarSeal.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.cinnabarSeal.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = colors.cinnabarSeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "Учить",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.cinnabarSeal
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchWordRow(
    word: WordSummary,
    preferences: UserPreferences,
    onClick: () -> Unit,
    onSpeak: () -> Unit
) {
    val colors = LiBaiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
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
                    fontSize = 21.sp,
                    color = colors.pineSootInk
                )
                PinyinText(
                    pinyin = word.pinyin,
                    toneColorsEnabled = preferences.toneColorsEnabled,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp
                    )
                )
                HskSealBadge(level = word.hskLevel)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = word.russianTranslation,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.dilutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        SpeakerIconButton(
            onClick = onSpeak,
            contentDescriptionText = "Озвучить ${word.simplified}"
        )
    }
}

@Composable
private fun CategoryFormDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    confirmLabel: String,
    showDescriptionField: Boolean = true,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LiBaiTheme.colors
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.ivoryXuanCard,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название раздела") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showDescriptionField) {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Описание (необязательно)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, description) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.cinnabarSeal)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun WordListFormDialog(
    dialogTitle: String,
    initialTitle: String,
    initialDescription: String,
    initialCategoryId: Long?,
    categories: List<CategoryEntity>,
    confirmLabel: String,
    showDescriptionField: Boolean = true,
    onConfirm: (String, String, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LiBaiTheme.colors
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf(initialDescription) }
    var selectedCatId by remember { mutableStateOf(initialCategoryId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.ivoryXuanCard,
        title = { Text(dialogTitle, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название списка") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showDescriptionField) {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Краткое описание") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (categories.isNotEmpty()) {
                    Text(
                        text = "Раздел",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.dilutedInk
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedCatId == null,
                            onClick = { selectedCatId = null },
                            label = { Text("Без раздела") }
                        )
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, description, selectedCatId) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.cinnabarSeal)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
