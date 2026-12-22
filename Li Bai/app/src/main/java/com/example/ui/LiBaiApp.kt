package com.example.ui

import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.entity.WordWithMastery
import com.example.data.repository.SeedingState
import com.example.di.LiBaiAppContainer
import com.example.ui.components.BookFrameCard
import com.example.ui.components.CinnabarSealEmblem
import com.example.ui.components.WordDetailBottomSheet
import com.example.ui.components.bambooPaperBackground
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.ListDetailScreen
import com.example.ui.screens.NotebooksScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyMode
import com.example.ui.screens.StudyScreen
import com.example.ui.theme.LiBaiTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.StudyViewModel

object Routes {
    const val NOTEBOOKS = "notebooks"
    const val ARCHIVE = "archive"
    const val SETTINGS = "settings"
    const val LIST_DETAIL = "list_detail/{listId}"
    const val CATEGORY_DETAIL = "category_detail/{categoryId}/{categoryName}"
    const val STUDY = "study/{scope}/{scopeId}/{mode}/{title}"

    fun listDetail(listId: Long) = "list_detail/$listId"
    fun categoryDetail(categoryId: Long, categoryName: String) =
        "category_detail/$categoryId/${Uri.encode(categoryName)}"

    fun studyList(listId: Long, mode: StudyMode, title: String) =
        "study/list/$listId/${mode.routeArg}/${Uri.encode(title)}"

    fun studyCategory(categoryId: Long, mode: StudyMode, title: String) =
        "study/category/$categoryId/${mode.routeArg}/${Uri.encode(title)}"

    fun studyDue(mode: StudyMode = StudyMode.FLASHCARDS) =
        "study/due/0/${mode.routeArg}/${Uri.encode("Повторение к сроку")}"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val bottomTabs = listOf(
    BottomTab(
        route = Routes.NOTEBOOKS,
        label = "Тетради",
        selectedIcon = Icons.Rounded.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        tag = "tab_notebooks"
    ),
    BottomTab(
        route = Routes.ARCHIVE,
        label = "Архив HSK",
        selectedIcon = Icons.Rounded.AutoStories,
        unselectedIcon = Icons.Outlined.AutoStories,
        tag = "tab_archive"
    ),
    BottomTab(
        route = Routes.SETTINGS,
        label = "Настройки",
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        tag = "tab_settings"
    )
)

@Composable
fun LiBaiApp(container: LiBaiAppContainer) {
    val mainViewModel: MainViewModel = viewModel(
        factory = MainViewModel.Factory(
            repository = container.repository,
            settingsDataStore = container.settingsDataStore,
            speechManager = container.speechManager
        )
    )

    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
    val seedingState by mainViewModel.seedingState.collectAsStateWithLifecycle()
    val totalWordCount by mainViewModel.totalWordCount.collectAsStateWithLifecycle()
    val dueWordsCount by mainViewModel.dueWordsCount.collectAsStateWithLifecycle()
    val categories by mainViewModel.categories.collectAsStateWithLifecycle()
    val selectedCategoryId by mainViewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val allWordLists by mainViewModel.allWordLists.collectAsStateWithLifecycle()
    val filteredWordLists by mainViewModel.filteredWordLists.collectAsStateWithLifecycle()
    val searchQuery by mainViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by mainViewModel.searchResults.collectAsStateWithLifecycle()
    val archiveHsk by mainViewModel.archiveHskFilter.collectAsStateWithLifecycle()
    val archiveQuery by mainViewModel.archiveSearchQuery.collectAsStateWithLifecycle()
    val archiveWords by mainViewModel.archiveWords.collectAsStateWithLifecycle()
    val archiveFilteredTotal by mainViewModel.archiveFilteredTotalCount.collectAsStateWithLifecycle()
    val canLoadMoreArchive by mainViewModel.canLoadMoreArchive.collectAsStateWithLifecycle()
    val wordOfTheDay by mainViewModel.wordOfTheDay.collectAsStateWithLifecycle()
    val activeWord by mainViewModel.activeWord.collectAsStateWithLifecycle()
    val activeWordListIds by mainViewModel.activeWordListIds.collectAsStateWithLifecycle()
    val isImporting by mainViewModel.isImporting.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(mainViewModel) {
        mainViewModel.uiMessages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    LiBaiTheme(darkTheme = preferences.darkThemeEnabled) {
        val colors = LiBaiTheme.colors
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination
        val showTopLevelNav = currentDestination?.route in setOf(
            Routes.NOTEBOOKS,
            Routes.ARCHIVE,
            Routes.SETTINGS
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .bambooPaperBackground()
        ) {
            if (seedingState is SeedingState.Loading) {
                BambooScrollLoadingScreen()
            } else {
                val useRail = maxWidth >= 720.dp

                Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showTopLevelNav && !useRail) {
                        NavigationBar(
                            containerColor = colors.agedXuanSurface,
                            contentColor = colors.pineSootInk,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route == tab.route
                                } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.tag),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colors.cinnabarSeal,
                                        selectedTextColor = colors.cinnabarSeal,
                                        indicatorColor = colors.cinnabarSeal.copy(alpha = 0.14f),
                                        unselectedIconColor = colors.dilutedInk,
                                        unselectedTextColor = colors.dilutedInk
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showTopLevelNav && useRail) {
                        NavigationRail(
                            containerColor = colors.agedXuanSurface,
                            header = {
                                CinnabarSealEmblem(
                                    text = "李\n白",
                                    size = 38.dp,
                                    fontSizeSp = 11f,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                                )
                            }
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route == tab.route
                                } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = colors.cinnabarSeal,
                                        selectedTextColor = colors.cinnabarSeal,
                                        indicatorColor = colors.cinnabarSeal.copy(alpha = 0.14f),
                                        unselectedIconColor = colors.dilutedInk,
                                        unselectedTextColor = colors.dilutedInk
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        val topTabRoutes = setOf(Routes.NOTEBOOKS, Routes.ARCHIVE, Routes.SETTINGS)
                        NavHost(
                            navController = navController,
                            startDestination = Routes.NOTEBOOKS,
                            enterTransition = {
                                if (targetState.destination.route in topTabRoutes &&
                                    initialState.destination.route in topTabRoutes
                                ) {
                                    fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing))
                                } else {
                                    fadeIn(animationSpec = tween(220)) + slideInHorizontally(
                                        animationSpec = tween(240, easing = FastOutSlowInEasing),
                                        initialOffsetX = { it / 6 }
                                    )
                                }
                            },
                            exitTransition = {
                                if (targetState.destination.route in topTabRoutes &&
                                    initialState.destination.route in topTabRoutes
                                ) {
                                    fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing))
                                } else {
                                    fadeOut(animationSpec = tween(180))
                                }
                            },
                            popEnterTransition = {
                                if (targetState.destination.route in topTabRoutes &&
                                    initialState.destination.route in topTabRoutes
                                ) {
                                    fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing))
                                } else {
                                    fadeIn(animationSpec = tween(200))
                                }
                            },
                            popExitTransition = {
                                if (targetState.destination.route in topTabRoutes &&
                                    initialState.destination.route in topTabRoutes
                                ) {
                                    fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing))
                                } else {
                                    fadeOut(animationSpec = tween(200)) + slideOutHorizontally(
                                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                                        targetOffsetX = { it / 6 }
                                    )
                                }
                            }
                        ) {
                            composable(Routes.NOTEBOOKS) {
                                NotebooksScreen(
                                    preferences = preferences,
                                    dueWordsCount = dueWordsCount,
                                    categories = categories,
                                    selectedCategoryId = selectedCategoryId,
                                    wordLists = filteredWordLists,
                                    searchQuery = searchQuery,
                                    searchResults = searchResults,
                                    onSearchQueryChange = mainViewModel::setSearchQuery,
                                    onSelectCategory = mainViewModel::selectCategoryFilter,
                                    onCreateCategory = mainViewModel::createCategory,
                                    onRenameCategory = mainViewModel::renameCategory,
                                    onDeleteCategory = mainViewModel::deleteCategory,
                                    onCreateWordList = { title, desc, catId ->
                                        mainViewModel.createWordList(title, desc, catId)
                                    },
                                    onRenameWordList = mainViewModel::updateWordList,
                                    onDeleteWordList = mainViewModel::deleteWordList,
                                    onOpenWordList = { listId ->
                                        navController.navigate(Routes.listDetail(listId))
                                    },
                                    onStudyCategory = { catId, catName ->
                                        navController.navigate(Routes.categoryDetail(catId, catName))
                                    },
                                    onStudyDueWords = {
                                        navController.navigate(Routes.studyDue())
                                    },
                                    onWordClick = mainViewModel::openWordDetail,
                                    onSpeak = mainViewModel::speak
                                )
                            }

                            composable(Routes.ARCHIVE) {
                                ArchiveScreen(
                                    preferences = preferences,
                                    totalWordCount = totalWordCount,
                                    wordOfTheDay = wordOfTheDay,
                                    selectedHsk = archiveHsk,
                                    searchQuery = archiveQuery,
                                    words = archiveWords,
                                    filteredTotalCount = archiveFilteredTotal,
                                    canLoadMore = canLoadMoreArchive,
                                    onHskSelected = mainViewModel::setArchiveHskFilter,
                                    onSearchQueryChange = mainViewModel::setArchiveSearchQuery,
                                    onLoadMore = mainViewModel::loadMoreArchiveWords,
                                    onWordClick = mainViewModel::openWordDetail,
                                    onSpeak = mainViewModel::speak
                                )
                            }

                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    preferences = preferences,
                                    totalWordCount = totalWordCount,
                                    isImporting = isImporting,
                                    onToggleToneColors = mainViewModel::setToneColors,
                                    onToggleTraditional = mainViewModel::setShowTraditional,
                                    onTogglePinyinOnFront = mainViewModel::setShowPinyinOnCardFront,
                                    onToggleDarkTheme = mainViewModel::setDarkTheme,
                                    onSpeechRateChange = mainViewModel::setSpeechRate,
                                    onTestSpeech = { mainViewModel.speak("床前明月光") },
                                    onImportUri = { uri, name ->
                                        mainViewModel.importDictionary(uri, context.contentResolver, name)
                                    },
                                    onExportUri = { uri ->
                                        mainViewModel.exportListsToUri(uri, context.contentResolver)
                                    }
                                )
                            }

                            composable(
                                route = Routes.LIST_DETAIL,
                                arguments = listOf(navArgument("listId") { type = NavType.LongType })
                            ) { entry ->
                                val listId = entry.arguments?.getLong("listId") ?: 0L
                                val listEntity by mainViewModel.observeWordList(listId)
                                    .collectAsStateWithLifecycle(initialValue = null)
                                val words by mainViewModel.observeWordsInList(listId)
                                    .collectAsStateWithLifecycle(initialValue = emptyList())
                                val categoryName = categories.firstOrNull {
                                    it.id == listEntity?.categoryId
                                }?.name

                                ListDetailScreen(
                                    title = listEntity?.title ?: "Список",
                                    subtitle = categoryName,
                                    words = words,
                                    preferences = preferences,
                                    isCategoryView = false,
                                    onBack = { navController.popBackStack() },
                                    onStartStudy = { mode ->
                                        val title = listEntity?.title ?: "Список"
                                        navController.navigate(Routes.studyList(listId, mode, title))
                                    },
                                    onWordClick = mainViewModel::openWordDetail,
                                    onSpeak = mainViewModel::speak,
                                    onRemoveWord = { wordId ->
                                        mainViewModel.removeWordFromList(listId, wordId)
                                    }
                                )
                            }

                            composable(
                                route = Routes.CATEGORY_DETAIL,
                                arguments = listOf(
                                    navArgument("categoryId") { type = NavType.LongType },
                                    navArgument("categoryName") { type = NavType.StringType }
                                )
                            ) { entry ->
                                val categoryId = entry.arguments?.getLong("categoryId") ?: 0L
                                val categoryName = entry.arguments?.getString("categoryName") ?: "Раздел"
                                val words by produceState<List<WordWithMastery>>(
                                    initialValue = emptyList(),
                                    key1 = categoryId
                                ) {
                                    value = container.repository.loadStudyWords(
                                        listId = null,
                                        categoryId = categoryId
                                    )
                                }

                                ListDetailScreen(
                                    title = categoryName,
                                    subtitle = "Все слова раздела",
                                    words = words,
                                    preferences = preferences,
                                    isCategoryView = true,
                                    onBack = { navController.popBackStack() },
                                    onStartStudy = { mode ->
                                        navController.navigate(
                                            Routes.studyCategory(categoryId, mode, categoryName)
                                        )
                                    },
                                    onWordClick = mainViewModel::openWordDetail,
                                    onSpeak = mainViewModel::speak
                                )
                            }

                            composable(
                                route = Routes.STUDY,
                                arguments = listOf(
                                    navArgument("scope") { type = NavType.StringType },
                                    navArgument("scopeId") { type = NavType.LongType },
                                    navArgument("mode") { type = NavType.StringType },
                                    navArgument("title") { type = NavType.StringType }
                                )
                            ) { entry ->
                                val scope = entry.arguments?.getString("scope") ?: "list"
                                val scopeId = entry.arguments?.getLong("scopeId") ?: 0L
                                val modeArg = entry.arguments?.getString("mode") ?: "flashcards"
                                val title = entry.arguments?.getString("title") ?: "Повторение"
                                val studyMode = StudyMode.entries.firstOrNull {
                                    it.routeArg == modeArg
                                } ?: StudyMode.FLASHCARDS

                                val studyViewModel: StudyViewModel = viewModel(
                                    factory = StudyViewModel.Factory(
                                        listId = if (scope == "list") scopeId else null,
                                        categoryId = if (scope == "category") scopeId else null,
                                        dueOnly = scope == "due",
                                        mode = studyMode,
                                        title = title,
                                        repository = container.repository,
                                        settingsDataStore = container.settingsDataStore,
                                        speechManager = container.speechManager
                                    )
                                )
                                val studyState by studyViewModel.uiState.collectAsStateWithLifecycle()
                                val studyPrefs by studyViewModel.preferences.collectAsStateWithLifecycle()

                                StudyScreen(
                                    state = studyState,
                                    preferences = studyPrefs,
                                    onBack = { navController.popBackStack() },
                                    onSpeak = studyViewModel::speak,
                                    onFlipCard = studyViewModel::flipCard,
                                    onGradeFlashcard = studyViewModel::gradeFlashcard,
                                    onToggleQuizDirection = studyViewModel::toggleQuizDirection,
                                    onSelectQuizOption = studyViewModel::selectQuizOption,
                                    onAdvanceQuiz = studyViewModel::advanceQuiz,
                                    onToggleClozeTranslationHint = studyViewModel::toggleClozeTranslationHint,
                                    onToggleClozePinyinHint = studyViewModel::toggleClozePinyinHint,
                                    onSelectClozeOption = studyViewModel::selectClozeOption,
                                    onAdvanceCloze = studyViewModel::advanceCloze,
                                    onRetryMistakes = studyViewModel::retryMistakes,
                                    onSwitchMode = studyViewModel::switchStudyMode
                                )
                            }
                        }
                    }
                }
            }
            }
        }

        // Global Word Detail Sheet
        activeWord?.let { word ->
            WordDetailBottomSheet(
                word = word,
                preferences = preferences,
                userLists = allWordLists,
                wordListIds = activeWordListIds,
                onDismiss = mainViewModel::closeWordDetail,
                onSpeak = mainViewModel::speak,
                onToggleInList = { listId, shouldAdd ->
                    mainViewModel.toggleWordInList(word.id, listId, shouldAdd)
                },
                onCreateListWithWord = { title ->
                    mainViewModel.createWordList(
                        title = title,
                        categoryId = selectedCategoryId,
                        alsoAddWordId = word.id
                    )
                }
            )
        }
    }
}

@Composable
private fun BambooScrollLoadingScreen() {
    val colors = LiBaiTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("seeding_loading_screen"),
        contentAlignment = Alignment.Center
    ) {
        BookFrameCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            containerColor = colors.ivoryXuanCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CinnabarSealEmblem(
                    text = "李\n白",
                    size = 56.dp,
                    fontSizeSp = 15f
                )
                Text(
                    text = "Раскрываем свиток... Подготовка библиотеки слов",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.pineSootInk,
                    textAlign = TextAlign.Center
                )
                CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    color = colors.cinnabarSeal,
                    trackColor = colors.agedXuanSurface,
                    strokeWidth = 2.5.dp
                )
            }
        }
    }
}
