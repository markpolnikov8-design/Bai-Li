package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserPreferences
import com.example.ui.components.BookFrameCard
import com.example.ui.components.CinnabarSealEmblem
import com.example.ui.components.LiteratiDivider
import com.example.ui.components.formatRussianWordCount
import com.example.ui.theme.LiBaiTheme

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    totalWordCount: Int,
    isImporting: Boolean,
    onToggleToneColors: (Boolean) -> Unit,
    onToggleTraditional: (Boolean) -> Unit,
    onTogglePinyinOnFront: (Boolean) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onTestSpeech: () -> Unit,
    onImportUri: (Uri, String?) -> Unit,
    onExportUri: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiBaiTheme.colors
    val context = LocalContext.current
    var showImportInfoDialog by remember { mutableStateOf(false) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var displayName: String? = null
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(idx)
                }
            }
            onImportUri(uri, displayName)
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportUri(uri)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Настройки",
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.pineSootInk
                        )
                        Text(
                            text = "Оформление свитка, речь и база словаря",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.dilutedInk
                        )
                    }
                    CinnabarSealEmblem(text = "章\n法", size = 38.dp, fontSizeSp = 11f)
                }
            }

            // Reading & Study Preferences
            item {
                BookFrameCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Чтение и карточки",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.pineSootInk
                        )

                        SettingSwitchRow(
                            title = "Подсветка тонов",
                            subtitle = "Окрашивает слоги пиньинь по тонам (1–4 и нейтральный)",
                            checked = preferences.toneColorsEnabled,
                            onCheckedChange = onToggleToneColors,
                            tag = "toggle_tone_colors"
                        )

                        LiteratiDivider()

                        SettingSwitchRow(
                            title = "Показывать традиционные иероглифы",
                            subtitle = "Отображает полную (繁體) форму в скобках, если она отличается",
                            checked = preferences.showTraditional,
                            onCheckedChange = onToggleTraditional,
                            tag = "toggle_traditional"
                        )

                        LiteratiDivider()

                        SettingSwitchRow(
                            title = "Показывать пиньинь на лицевой стороне карточек",
                            subtitle = "Удобно на начальном этапе знакомства со словами",
                            checked = preferences.showPinyinOnCardFront,
                            onCheckedChange = onTogglePinyinOnFront,
                            tag = "toggle_pinyin_front"
                        )

                        LiteratiDivider()

                        SettingSwitchRow(
                            title = "Вечерний свиток (тёмная тема)",
                            subtitle = "Тёплая палитра тушечницы для чтения при мягком свете",
                            checked = preferences.darkThemeEnabled,
                            onCheckedChange = onToggleDarkTheme,
                            tag = "toggle_dark_theme"
                        )
                    }
                }
            }

            // Speech Rate
            item {
                BookFrameCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Голосовое произношение (zh-CN)",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.pineSootInk
                        )
                        Text(
                            text = "Скорость диктора при озвучивании слов и примеров",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.dilutedInk
                        )
                        val speeds = listOf(0.75f to "0.75×", 1.0f to "1.0×", 1.15f to "1.15×")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            speeds.forEach { (rate, label) ->
                                val selected = kotlin.math.abs(preferences.speechRate - rate) < 0.05f
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSpeechRateChange(rate) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.cinnabarSeal,
                                        selectedLabelColor = colors.ivoryXuanCard,
                                        containerColor = colors.agedXuanSurface,
                                        labelColor = colors.pineSootInk
                                    )
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onTestSpeech,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("test_tts_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.mineralIndigo.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = colors.mineralIndigo
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Проверить озвучку (床前明月光)",
                                color = colors.mineralIndigo
                            )
                        }
                    }
                }
            }

            // Dictionary Expansion / Import & Export
            item {
                BookFrameCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Словарь и резервные копии",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.pineSootInk
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.agedXuanSurface
                            ) {
                                Text(
                                    text = formatRussianWordCount(totalWordCount),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.pineSootInk
                                )
                            }
                        }

                        Text(
                            text = "Всего слов в локальной базе: $totalWordCount. Вы можете загрузить дополнительные базы HSK 3.0 или БКРС объёмом более 10 000 слов.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.dilutedInk
                        )

                        Button(
                            onClick = { showImportInfoDialog = true },
                            enabled = !isImporting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("import_dictionary_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.cinnabarSeal,
                                contentColor = colors.ivoryXuanCard
                            )
                        ) {
                            if (isImporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = colors.ivoryXuanCard,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Импортируем словарь...")
                            } else {
                                Icon(Icons.Rounded.FileUpload, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Импортировать словарь (JSON / CSV)")
                            }
                        }

                        OutlinedButton(
                            onClick = { createDocumentLauncher.launch("libai_lists_backup.json") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_lists_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.cinnabarSeal.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = null,
                                tint = colors.cinnabarSeal
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Экспортировать мои списки (JSON)",
                                color = colors.cinnabarSeal
                            )
                        }
                    }
                }
            }
        }
    }

    if (showImportInfoDialog) {
        AlertDialog(
            onDismissRequest = { showImportInfoDialog = false },
            containerColor = colors.ivoryXuanCard,
            title = {
                Text("Формат импорта словаря", style = MaterialTheme.typography.headlineMedium)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Поддерживаются файлы JSON (массив объектов) и CSV (с разделителем «,», «;» или Tab):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.pineSootInk
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.agedXuanSurface,
                        border = BorderStroke(1.dp, colors.borderHairline)
                    ) {
                        Text(
                            text = "JSON поля:\nsimplified, pinyin, hskLevel,\nrussianTranslation, examples\n(zh, pinyin, ru, contextTag)\n\nCSV колонки:\nsimplified,pinyin,hskLevel,\nrussianTranslation,partOfSpeech",
                            modifier = Modifier.padding(10.dp),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = colors.pineSootInk
                        )
                    }
                    Text(
                        text = "Небольшие подборки (до 300 слов) также автоматически добавляются в новый список для повторения.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.dilutedInk
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showImportInfoDialog = false
                        openDocumentLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cinnabarSeal)
                ) {
                    Text("Выбрать файл")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportInfoDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    val colors = LiBaiTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.pineSootInk
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.dilutedInk
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.ivoryXuanCard,
                checkedTrackColor = colors.cinnabarSeal,
                uncheckedThumbColor = colors.dilutedInk,
                uncheckedTrackColor = colors.agedXuanSurface
            )
        )
    }
}
