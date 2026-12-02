package com.example.mylist

import androidx.compose.ui.zIndex
import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.mylist.ui.theme.MYLISTTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MYLISTTheme {
                AppRoot()
            }
        }
    }
}

private sealed interface ScreenDestination {
    data object Home : ScreenDestination
    data object Settings : ScreenDestination
    data class OpenedList(val listId: Int) : ScreenDestination
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val initialPersisted = remember { LocalAppStorage.loadState(context) }

    var allLists by remember { mutableStateOf(initialPersisted.allLists) }
    var cinemaCategories by remember { mutableStateOf(initialPersisted.cinemaCategories) }
    var passwordCategories by remember { mutableStateOf(initialPersisted.passwordCategories) }
    var appearance by remember { mutableStateOf(initialPersisted.appearance) }
    var encryptedPinCode by remember { mutableStateOf(initialPersisted.encryptedPinCode) }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (appearance.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }

    SideEffect {
        val window = (context as? Activity)?.window ?: return@SideEffect
        val insetsController = WindowCompat.getInsetsController(window, view)
        insetsController.isAppearanceLightStatusBars = !isDark
        insetsController.isAppearanceLightNavigationBars = !isDark
    }

    val customColorScheme = buildCustomColorScheme(
        isDark = isDark,
        palette = appearance.accentPalette
    )

    LaunchedEffect(allLists, cinemaCategories, passwordCategories, appearance, encryptedPinCode) {
        LocalAppStorage.saveState(
            context = context,
            state = PersistedAppState(
                allLists = allLists,
                cinemaCategories = cinemaCategories,
                passwordCategories = passwordCategories,
                appearance = appearance,
                encryptedPinCode = encryptedPinCode
            )
        )
    }

    DisposableEffect(lifecycleOwner, allLists, cinemaCategories, passwordCategories, appearance, encryptedPinCode) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                LocalAppStorage.saveState(
                    context = context,
                    state = PersistedAppState(
                        allLists = allLists,
                        cinemaCategories = cinemaCategories,
                        passwordCategories = passwordCategories,
                        appearance = appearance,
                        encryptedPinCode = encryptedPinCode
                    )
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    MaterialTheme(colorScheme = customColorScheme) {
        CompositionLocalProvider(LocalContentColor provides customColorScheme.onSurface) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                DynamicAppBackground(
                    style = appearance.backgroundStyle,
                    palette = appearance.accentPalette,
                    isDark = isDark
                )

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    contentColor = customColorScheme.onSurface
                ) { innerPadding ->
                    AppSkeleton(
                        modifier = Modifier.padding(innerPadding),
                        allLists = allLists,
                        onAllListsChange = { allLists = it },
                        cinemaCategories = cinemaCategories,
                        onCinemaCategoriesChange = { cinemaCategories = it },
                        passwordCategories = passwordCategories,
                        onPasswordCategoriesChange = { passwordCategories = it },
                        appearance = appearance,
                        onAppearanceChange = { appearance = it },
                        encryptedPinCode = encryptedPinCode,
                        onEncryptedPinCodeChange = { encryptedPinCode = it },
                        onRestoreFullState = { restored ->
                            allLists = restored.allLists
                            cinemaCategories = restored.cinemaCategories
                            passwordCategories = restored.passwordCategories
                            appearance = restored.appearance
                            encryptedPinCode = restored.encryptedPinCode
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppSkeleton(
    modifier: Modifier = Modifier,
    allLists: List<AppList>,
    onAllListsChange: (List<AppList>) -> Unit,
    cinemaCategories: List<String>,
    onCinemaCategoriesChange: (List<String>) -> Unit,
    passwordCategories: List<String>,
    onPasswordCategoriesChange: (List<String>) -> Unit,
    appearance: AppearanceSettings,
    onAppearanceChange: (AppearanceSettings) -> Unit,
    encryptedPinCode: String,
    onEncryptedPinCodeChange: (String) -> Unit,
    onRestoreFullState: (PersistedAppState) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var openedListId by remember { mutableStateOf<Int?>(null) }
    var isSettingsPageOpen by remember { mutableStateOf(false) }
    var movingListId by remember { mutableStateOf<Int?>(null) }

    var activeCategoryFilter by remember(openedListId) {
        mutableStateOf(ALL_CATEGORIES_FILTER)
    }
    var activeColorFilter by remember(openedListId) {
        mutableStateOf<CinemaCellColor?>(null)
    }
    var isSearchActive by remember(openedListId) {
        mutableStateOf(false)
    }
    var searchQuery by remember(openedListId) {
        mutableStateOf("")
    }
    var isNoteEditMode by remember(openedListId) {
        mutableStateOf(false)
    }
    var showClearNoteDialog by remember(openedListId) {
        mutableStateOf(false)
    }
    var isChecklistDeleteMode by remember(openedListId) {
        mutableStateOf(false)
    }
    var showUncheckAllDialog by remember(openedListId) {
        mutableStateOf(false)
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf(ListTemplate.CINEMA) }
    var templateDropdownExpanded by remember { mutableStateOf(false) }

    var listToRename by remember { mutableStateOf<AppList?>(null) }
    var listPendingDelete by remember { mutableStateOf<AppList?>(null) }
    var listPendingPinUnlock by remember { mutableStateOf<AppList?>(null) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val openedList = allLists.firstOrNull { it.id == openedListId }

    DisposableEffect(openedList?.template, isSettingsPageOpen) {
        val window = (context as? Activity)?.window
        if (!isSettingsPageOpen && openedList?.template == ListTemplate.PASSWORDS) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    BackHandler(enabled = isSettingsPageOpen || openedList != null || movingListId != null) {
        when {
            movingListId != null -> movingListId = null
            isSettingsPageOpen -> isSettingsPageOpen = false
            isChecklistDeleteMode -> isChecklistDeleteMode = false
            isSearchActive -> {
                isSearchActive = false
                searchQuery = ""
            }
            else -> openedListId = null
        }
    }

    val isBrandTitle = !isSettingsPageOpen && openedList == null
    val topBarTitle = when {
        isSettingsPageOpen -> "Настройки"
        openedList != null -> openedList.title
        else -> "MYLIST"
    }

    val showFilterAndSearchInTopBar = !isSettingsPageOpen &&
            openedList != null &&
            openedList.template.supportsFilterAndSearch

    val showColorFilterInTopBar = !isSettingsPageOpen &&
            openedList?.template == ListTemplate.CINEMA

    val showTrashInTopBar = !isSettingsPageOpen &&
            (openedList?.template == ListTemplate.NOTE || openedList?.template == ListTemplate.CHECKLIST)

    val showUncheckAllInTopBar = !isSettingsPageOpen &&
            openedList?.template == ListTemplate.CHECKLIST

    val showNoteEditInTopBar = !isSettingsPageOpen &&
            openedList?.template == ListTemplate.NOTE

    val currentFilterOptions = when (openedList?.template) {
        ListTemplate.CINEMA -> listOf(ALL_CATEGORIES_FILTER) + cinemaCategories + NO_CATEGORY
        ListTemplate.PASSWORDS -> listOf(ALL_CATEGORIES_FILTER) + passwordCategories + NO_CATEGORY
        else -> emptyList()
    }

    val currentDestination: ScreenDestination = when {
        isSettingsPageOpen -> ScreenDestination.Settings
        openedList != null -> ScreenDestination.OpenedList(openedList.id)
        else -> ScreenDestination.Home
    }

    val requestOpenList: (AppList) -> Unit = { target ->
        val activePin = PasswordCryptoManager.decrypt(encryptedPinCode)
        if (target.template == ListTemplate.PASSWORDS && activePin.length == 4) {
            listPendingPinUnlock = target
        } else {
            openedListId = target.id
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = UiSkeletonTokens.ScreenHorizontalPadding)
    ) {
        TopNavigationBar(
            title = topBarTitle,
            isBrandTitle = isBrandTitle,
            isSettingsOpen = isSettingsPageOpen,
            showFilterAndSearch = showFilterAndSearchInTopBar,
            showColorFilter = showColorFilterInTopBar,
            isSearchActive = isSearchActive || searchQuery.isNotBlank(),
            onToggleSearch = {
                if (isSearchActive) {
                    isSearchActive = false
                    searchQuery = ""
                } else {
                    isSearchActive = true
                }
            },
            activeFilter = activeCategoryFilter,
            activeColorFilter = activeColorFilter,
            filterOptions = currentFilterOptions,
            onSelectFilter = { selected -> activeCategoryFilter = selected },
            onSelectColorFilter = { color -> activeColorFilter = color },
            showNoteEditButton = showNoteEditInTopBar,
            isNoteEditActive = isNoteEditMode,
            onToggleNoteEdit = {
                AppHaptics.tick(context)
                isNoteEditMode = !isNoteEditMode
            },
            showTrashButton = showTrashInTopBar,
            isTrashHighlighted = isChecklistDeleteMode,
            onTrashClick = {
                AppHaptics.tick(context)
                when (openedList?.template) {
                    ListTemplate.NOTE -> showClearNoteDialog = true
                    ListTemplate.CHECKLIST -> isChecklistDeleteMode = !isChecklistDeleteMode
                    else -> {}
                }
            },
            showUncheckAllButton = showUncheckAllInTopBar,
            onUncheckAllClick = {
                AppHaptics.tick(context)
                showUncheckAllDialog = true
            },
            onHomeClick = {
                movingListId = null
                isSettingsPageOpen = false
                isSearchActive = false
                isNoteEditMode = false
                isChecklistDeleteMode = false
                searchQuery = ""
                openedListId = null
            },
            onSettingsClick = {
                movingListId = null
                isSettingsPageOpen = true
            },
            onAboutClick = { showAboutDialog = true }
        )

        Spacer(modifier = Modifier.height(UiSkeletonTokens.TopBarToContentSpacing))

        AnimatedContent(
            targetState = currentDestination,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            transitionSpec = {
                (fadeIn(animationSpec = tween(280, easing = FastOutSlowInEasing)) +
                        scaleIn(
                            initialScale = 0.94f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )) togetherWith
                        (fadeOut(animationSpec = tween(200)) +
                                scaleOut(targetScale = 0.96f, animationSpec = tween(200)))
            },
            label = "screenTransition"
        ) { destination ->
            when (destination) {
                is ScreenDestination.Settings -> {
                    SettingsScreen(
                        modifier = Modifier.fillMaxSize(),
                        appearance = appearance,
                        onAppearanceChange = onAppearanceChange,
                        cinemaCategories = cinemaCategories,
                        passwordCategories = passwordCategories,
                        encryptedPinCode = encryptedPinCode,
                        onEncryptedPinCodeChange = onEncryptedPinCodeChange,
                        currentFullState = PersistedAppState(
                            allLists = allLists,
                            cinemaCategories = cinemaCategories,
                            passwordCategories = passwordCategories,
                            appearance = appearance,
                            encryptedPinCode = encryptedPinCode
                        ),
                        onRestoreFullState = onRestoreFullState,
                        onAddCategory = { template, newCat ->
                            val clean = newCat.trim()
                            if (clean.isNotEmpty() && clean != NO_CATEGORY && clean != ALL_CATEGORIES_FILTER) {
                                if (template == ListTemplate.CINEMA && clean !in cinemaCategories) {
                                    onCinemaCategoriesChange(cinemaCategories + clean)
                                } else if (template == ListTemplate.PASSWORDS && clean !in passwordCategories) {
                                    onPasswordCategoriesChange(passwordCategories + clean)
                                }
                            }
                        },
                        onDeleteCategory = { template, catToRemove ->
                            if (template == ListTemplate.CINEMA) {
                                onCinemaCategoriesChange(cinemaCategories.filterNot { it == catToRemove })
                                onAllListsChange(
                                    allLists.map { list ->
                                        list.copy(
                                            cinemaEntries = list.cinemaEntries.map { entry ->
                                                if (entry.category == catToRemove) entry.copy(category = NO_CATEGORY) else entry
                                            }
                                        )
                                    }
                                )
                            } else if (template == ListTemplate.PASSWORDS) {
                                onPasswordCategoriesChange(passwordCategories.filterNot { it == catToRemove })
                                onAllListsChange(
                                    allLists.map { list ->
                                        list.copy(
                                            passwordEntries = list.passwordEntries.map { entry ->
                                                if (entry.category == catToRemove) entry.copy(category = NO_CATEGORY) else entry
                                            }
                                        )
                                    }
                                )
                            }
                            if (activeCategoryFilter == catToRemove) {
                                activeCategoryFilter = ALL_CATEGORIES_FILTER
                            }
                        }
                    )
                }

                is ScreenDestination.Home -> {
                    val gridState = rememberLazyGridState()
                    val showGridScrollDownBtn = rememberGridScrollDownTrigger(gridState)
                    val gridDragState = rememberLazyGridDragAndDropState(gridState) { fromId, toId ->
                        AppHaptics.tick(context)
                        onAllListsChange(allLists.swapByIds(fromId, toId) { it.id })
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(UiSkeletonTokens.GridColumns),
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(UiSkeletonTokens.GridHorizontalSpacing),
                            verticalArrangement = Arrangement.spacedBy(UiSkeletonTokens.GridVerticalSpacing),
                            contentPadding = PaddingValues(bottom = UiSkeletonTokens.ListBottomPadding)
                        ) {
                            items(
                                items = allLists,
                                key = { it.id }
                            ) { appList ->
                                val isDraggingThis = gridDragState.draggedKey == appList.id
                                ListTile(
                                    appList = appList,
                                    dragState = gridDragState,
                                    onOpen = { requestOpenList(appList) },
                                    onRename = { item -> listToRename = item },
                                    onDuplicate = { item ->
                                        AppHaptics.heavy(context)
                                        val nextId = (allLists.maxOfOrNull { it.id } ?: 0) + 1
                                        val baseCopyTitle = "${item.title} (копия)"
                                        val copyTitle = if (baseCopyTitle.length <= MAX_LIST_TITLE_LENGTH) {
                                            baseCopyTitle
                                        } else {
                                            "${item.title.take(MAX_LIST_TITLE_LENGTH - 2)} к"
                                        }
                                        val duplicated = item.copy(
                                            id = nextId,
                                            title = copyTitle,
                                            isPinned = false
                                        )
                                        onAllListsChange(allLists + duplicated)
                                    },
                                    onRequestDelete = { item -> listPendingDelete = item },
                                    modifier = if (isDraggingThis) {
                                        Modifier.zIndex(25f)
                                    } else {
                                        Modifier.animateItem()
                                    }
                                )
                            }

                            item(key = "create-list-tile") {
                                CreateListTile(
                                    onClick = {
                                        newListName = ""
                                        selectedTemplate = ListTemplate.CINEMA
                                        templateDropdownExpanded = false
                                        showCreateDialog = true
                                    },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        ScrollToBottomFab(
                            visible = showGridScrollDownBtn,
                            onClick = {
                                coroutineScope.launch {
                                    val total = gridState.layoutInfo.totalItemsCount
                                    if (total > 0) gridState.animateScrollToItem(total - 1)
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }

                is ScreenDestination.OpenedList -> {
                    val targetList = allLists.firstOrNull { it.id == destination.listId }
                    if (targetList != null) {
                        OpenedListContainer(
                            modifier = Modifier.fillMaxSize(),
                            appList = targetList,
                            isSearchActive = isSearchActive,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            onCloseSearch = {
                                isSearchActive = false
                                searchQuery = ""
                            },
                            activeCategoryFilter = activeCategoryFilter,
                            activeColorFilter = activeColorFilter,
                            onResetAllFilters = {
                                activeCategoryFilter = ALL_CATEGORIES_FILTER
                                activeColorFilter = null
                                searchQuery = ""
                                isSearchActive = false
                            },
                            isNoteEditMode = isNoteEditMode,
                            showClearNoteDialog = showClearNoteDialog,
                            onDismissClearNoteDialog = { showClearNoteDialog = false },
                            isChecklistDeleteMode = isChecklistDeleteMode,
                            onExitChecklistDeleteMode = { isChecklistDeleteMode = false },
                            showUncheckAllDialog = showUncheckAllDialog,
                            onDismissUncheckAllDialog = { showUncheckAllDialog = false },
                            availableCinemaCategories = cinemaCategories + NO_CATEGORY,
                            availablePasswordCategories = passwordCategories + NO_CATEGORY,
                            onUpdateList = { updated ->
                                onAllListsChange(
                                    allLists.map { if (it.id == updated.id) updated else it }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    val targetPinList = listPendingPinUnlock
    if (targetPinList != null) {
        val expectedPin = PasswordCryptoManager.decrypt(encryptedPinCode)
        PinUnlockDialog(
            listTitle = targetPinList.title,
            expectedPin = expectedPin,
            onUnlocked = {
                listPendingPinUnlock = null
                openedListId = targetPinList.id
            },
            onDismiss = { listPendingPinUnlock = null }
        )
    }

    if (showCreateDialog) {
        val focusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current
        val density = LocalDensity.current
        var selectorWidthPx by remember { mutableIntStateOf(0) }

        LaunchedEffect(Unit) {
            delay(100)
            focusRequester.requestFocus()
            keyboardController?.show()
        }

        AnimatedGlassDialog(
            onDismissRequest = {
                showCreateDialog = false
                newListName = ""
                templateDropdownExpanded = false
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(UiSkeletonTokens.SectionSpacing)) {
                Text(
                    text = "Новый список",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = newListName,
                    onValueChange = { input ->
                        if (input.length <= MAX_LIST_TITLE_LENGTH) {
                            newListName = input
                        }
                    },
                    label = { Text("Название (до 15 симв.)") },
                    supportingText = {
                        Text("${newListName.length} / $MAX_LIST_TITLE_LENGTH")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            selectorWidthPx = coordinates.size.width
                        }
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius))
                            .clickable { templateDropdownExpanded = true },
                        shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                        border = BorderStroke(
                            UiSkeletonTokens.BorderWidthStandard,
                            MaterialTheme.colorScheme.outline
                        ),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Шаблон списка",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = selectedTemplate.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = if (templateDropdownExpanded) "▲" else "▼",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (templateDropdownExpanded) {
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { templateDropdownExpanded = false },
                            offset = DpOffset(0.dp, UiSkeletonTokens.DropdownVerticalOffset),
                            shape = RoundedCornerShape(UiSkeletonTokens.DropdownCornerRadius),
                            modifier = if (selectorWidthPx > 0) {
                                Modifier.width(with(density) { selectorWidthPx.toDp() })
                            } else {
                                Modifier
                            }
                        ) {
                            ListTemplate.entries.forEach { template ->
                                val isSelected = template == selectedTemplate
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = template.displayName,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            if (isSelected) {
                                                Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    },
                                    onClick = {
                                        selectedTemplate = template
                                        templateDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        enabled = newListName.isNotBlank(),
                        onClick = {
                            val title = newListName.trim().take(MAX_LIST_TITLE_LENGTH)
                            if (title.isNotEmpty()) {
                                val nextId = (allLists.maxOfOrNull { it.id } ?: 0) + 1
                                onAllListsChange(
                                    allLists + AppList(
                                        id = nextId,
                                        title = title,
                                        template = selectedTemplate
                                    )
                                )
                                showCreateDialog = false
                                newListName = ""
                            }
                        }
                    ) {
                        Text("Создать")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            showCreateDialog = false
                            newListName = ""
                            templateDropdownExpanded = false
                        }
                    ) {
                        Text("Отмена")
                    }
                }
            }
        }
    }

    val targetRename = listToRename
    if (targetRename != null) {
        var renameField by remember(targetRename.id) {
            mutableStateOf(
                TextFieldValue(
                    text = targetRename.title,
                    selection = TextRange(targetRename.title.length)
                )
            )
        }
        val focusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current

        LaunchedEffect(Unit) {
            delay(100)
            focusRequester.requestFocus()
            keyboardController?.show()
        }

        AnimatedGlassDialog(onDismissRequest = { listToRename = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(UiSkeletonTokens.SectionSpacing)) {
                Text(
                    text = "Переименовать список",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = renameField,
                    onValueChange = { input ->
                        if (input.text.length <= MAX_LIST_TITLE_LENGTH) {
                            renameField = input
                        }
                    },
                    label = { Text("Название (до 15 симв.)") },
                    supportingText = {
                        Text("${renameField.text.length} / $MAX_LIST_TITLE_LENGTH")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        enabled = renameField.text.isNotBlank(),
                        onClick = {
                            val clean = renameField.text.trim().take(MAX_LIST_TITLE_LENGTH)
                            if (clean.isNotEmpty()) {
                                onAllListsChange(
                                    allLists.map {
                                        if (it.id == targetRename.id) it.copy(title = clean) else it
                                    }
                                )
                                listToRename = null
                            }
                        }
                    ) {
                        Text("Сохранить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { listToRename = null }) {
                        Text("Отмена")
                    }
                }
            }
        }
    }

    val targetToDelete = listPendingDelete
    if (targetToDelete != null) {
        var deletionConfirmed by remember(targetToDelete.id) { mutableStateOf(false) }

        AnimatedGlassDialog(onDismissRequest = { listPendingDelete = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Удалить список?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Список «${targetToDelete.title}» будет удалён. Это действие нельзя отменить.",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { deletionConfirmed = !deletionConfirmed }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = deletionConfirmed,
                        onCheckedChange = { deletionConfirmed = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Точно хочу удалить",
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        enabled = deletionConfirmed,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            if (deletionConfirmed) {
                                onAllListsChange(allLists.filterNot { it.id == targetToDelete.id })
                                if (openedListId == targetToDelete.id) openedListId = null
                                listPendingDelete = null
                            }
                        }
                    ) {
                        Text("Удалить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { listPendingDelete = null }) {
                        Text("Отмена")
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AnimatedGlassDialog(onDismissRequest = { showAboutDialog = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "MYLIST",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.5.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Персональное пространство для ведения списков, форматированных заметок, трекинга кино и аппаратно защищённого хранения паролей (AES-256-GCM).\nhttps://github.com/mamin-sibiryak-86\nmylist v0.1",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(onClick = { showAboutDialog = false }) {
                        Text("Закрыть")
                    }
                }
            }
        }
    }
}

@Composable
fun PinUnlockDialog(
    listTitle: String,
    expectedPin: String,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var enteredPin by remember { mutableStateOf("") }
    var hasError by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(100)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    AnimatedGlassDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Введите PIN-код",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Доступ к списку «$listTitle» защищён",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            OutlinedTextField(
                value = enteredPin,
                onValueChange = { input ->
                    val digitsOnly = input.filter { it.isDigit() }.take(4)
                    enteredPin = digitsOnly
                    hasError = false
                    if (digitsOnly.length == 4) {
                        if (digitsOnly == expectedPin) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onUnlocked()
                        } else {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            hasError = true
                            enteredPin = ""
                        }
                    }
                },
                label = { Text("4 цифры") },
                singleLine = true,
                isError = hasError,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                textStyle = TextStyle(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    letterSpacing = 8.sp
                ),
                shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            if (hasError) {
                Text(
                    text = "Неверный PIN-код",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Отмена")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    appearance: AppearanceSettings,
    onAppearanceChange: (AppearanceSettings) -> Unit,
    cinemaCategories: List<String>,
    passwordCategories: List<String>,
    encryptedPinCode: String,
    onEncryptedPinCodeChange: (String) -> Unit,
    currentFullState: PersistedAppState,
    onRestoreFullState: (PersistedAppState) -> Unit,
    onAddCategory: (ListTemplate, String) -> Unit,
    onDeleteCategory: (ListTemplate, String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var isAppearanceExpanded by remember { mutableStateOf(false) }
    var isCategoriesExpanded by remember { mutableStateOf(false) }
    var isSecurityExpanded by remember { mutableStateOf(false) }
    var isBackupExpanded by remember { mutableStateOf(false) }

    var selectedTemplate by remember { mutableStateOf(ListTemplate.CINEMA) }
    var templateMenuExpanded by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }

    val density = LocalDensity.current
    var templateBoxWidthPx by remember { mutableIntStateOf(0) }

    val currentCategories = if (selectedTemplate == ListTemplate.CINEMA) {
        cinemaCategories
    } else {
        passwordCategories
    }

    val activePin = remember(encryptedPinCode) { PasswordCryptoManager.decrypt(encryptedPinCode) }
    val isPinSet = activePin.length == 4
    var currentPinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var pinFeedbackMessage by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val json = LocalAppStorage.serializeState(currentFullState, includePlainBackup = true)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                Toast.makeText(context, "Резервная копия успешно сохранена", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Ошибка при сохранении файла", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: ""
                if (raw.isNotBlank()) {
                    val restored = LocalAppStorage.deserializeState(raw)
                    onRestoreFullState(restored)
                    Toast.makeText(context, "Данные успешно восстановлены", Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                Toast.makeText(context, "Не удалось прочитать файл резервной копии", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = UiSkeletonTokens.ListBottomPadding),
        verticalArrangement = Arrangement.spacedBy(UiSkeletonTokens.SectionSpacing)
    ) {
        ExpandableSettingsSection(
            title = "Оформление приложения",
            expanded = isAppearanceExpanded,
            onToggle = { isAppearanceExpanded = !isAppearanceExpanded }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Режим темы",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = appearance.themeMode == mode
                            Surface(
                                onClick = { onAppearanceChange(appearance.copy(themeMode = mode)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .bounceClick(),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mode.displayName,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Цветовой акцент",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppAccentPalette.entries.forEach { palette ->
                            val selected = appearance.accentPalette == palette
                            Surface(
                                onClick = { onAppearanceChange(appearance.copy(accentPalette = palette)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .bounceClick(0.97f),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) palette.primaryDark else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(palette.primaryDark, palette.secondaryDark)
                                                    )
                                                )
                                        )
                                        Text(
                                            text = palette.displayName,
                                            fontSize = 14.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                    if (selected) {
                                        Text("✓", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Динамический фон (6 вариантов)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DynamicBackgroundStyle.entries.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { bgStyle ->
                                    val selected = appearance.backgroundStyle == bgStyle
                                    Surface(
                                        onClick = { onAppearanceChange(appearance.copy(backgroundStyle = bgStyle)) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .bounceClick(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = bgStyle.displayName,
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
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

        ExpandableSettingsSection(
            title = "Редактирование категорий",
            expanded = isCategoriesExpanded,
            onToggle = { isCategoriesExpanded = !isCategoriesExpanded }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(UiSkeletonTokens.SectionSpacing)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            templateBoxWidthPx = coords.size.width
                        }
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius))
                            .clickable { templateMenuExpanded = true },
                        shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                        color = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(UiSkeletonTokens.BorderWidthStandard, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Шаблон",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = selectedTemplate.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = if (templateMenuExpanded) "▲" else "▼",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (templateMenuExpanded) {
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { templateMenuExpanded = false },
                            offset = DpOffset(0.dp, UiSkeletonTokens.DropdownVerticalOffset),
                            shape = RoundedCornerShape(UiSkeletonTokens.DropdownCornerRadius),
                            modifier = if (templateBoxWidthPx > 0) {
                                Modifier.width(with(density) { templateBoxWidthPx.toDp() })
                            } else Modifier
                        ) {
                            listOf(ListTemplate.CINEMA, ListTemplate.PASSWORDS).forEach { tmpl ->
                                val isSelected = tmpl == selectedTemplate
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = tmpl.displayName,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (isSelected) {
                                                Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    },
                                    onClick = {
                                        selectedTemplate = tmpl
                                        templateMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                        color = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(UiSkeletonTokens.BorderWidthStandard, MaterialTheme.colorScheme.outline)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (newCategoryName.isEmpty()) {
                                Text(
                                    text = "Новая категория...",
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            BasicTextField(
                                value = newCategoryName,
                                onValueChange = { newCategoryName = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    val canAdd = newCategoryName.isNotBlank()
                    Surface(
                        onClick = {
                            if (canAdd) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAddCategory(selectedTemplate, newCategoryName)
                                newCategoryName = ""
                            }
                        },
                        enabled = canAdd,
                        modifier = Modifier
                            .size(52.dp)
                            .bounceClick(),
                        shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                        color = if (canAdd) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            UiSkeletonTokens.BorderWidthStandard,
                            if (canAdd) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            PlusGlyph(
                                color = if (canAdd) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.size(22.dp),
                                strokeFactor = 3.2f
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    currentCategories.forEach { category ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(UiSkeletonTokens.BorderWidthStandard, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                TextButton(onClick = { onDeleteCategory(selectedTemplate, category) }) {
                                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        ExpandableSettingsSection(
            title = "Безопасность (PIN-код)",
            expanded = isSecurityExpanded,
            onToggle = { isSecurityExpanded = !isSecurityExpanded }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isPinSet) {
                        "Защита шаблона «Пароли» активна (установлен 4-значный PIN-код)."
                    } else {
                        "Установите 4-значный PIN-код для открытия списков с шаблоном «Пароли»."
                    },
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isPinSet) {
                    OutlinedTextField(
                        value = currentPinInput,
                        onValueChange = { input ->
                            currentPinInput = input.filter { it.isDigit() }.take(4)
                            pinFeedbackMessage = null
                        },
                        label = { Text("Текущий PIN-код (4 цифры)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = { input ->
                        newPinInput = input.filter { it.isDigit() }.take(4)
                        pinFeedbackMessage = null
                    },
                    label = { Text(if (isPinSet) "Новый PIN-код (4 цифры)" else "Задайте PIN-код (4 цифры)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                    modifier = Modifier.fillMaxWidth()
                )

                if (pinFeedbackMessage != null) {
                    Text(
                        text = pinFeedbackMessage!!,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    if (isPinSet) {
                        OutlinedButton(
                            onClick = {
                                if (currentPinInput == activePin) {
                                    onEncryptedPinCodeChange("")
                                    currentPinInput = ""
                                    newPinInput = ""
                                    pinFeedbackMessage = "PIN-код отключён"
                                } else {
                                    pinFeedbackMessage = "Неверный текущий PIN-код"
                                }
                            }
                        ) {
                            Text("Отключить PIN", color = MaterialTheme.colorScheme.error)
                        }
                    }

                    Button(
                        enabled = newPinInput.length == 4 && (!isPinSet || currentPinInput.length == 4),
                        onClick = {
                            if (isPinSet && currentPinInput != activePin) {
                                pinFeedbackMessage = "Неверный текущий PIN-код"
                            } else {
                                onEncryptedPinCodeChange(PasswordCryptoManager.encrypt(newPinInput))
                                currentPinInput = ""
                                newPinInput = ""
                                pinFeedbackMessage = "PIN-код успешно сохранён"
                            }
                        }
                    ) {
                        Text(if (isPinSet) "Сменить PIN" else "Установить PIN")
                    }
                }
            }
        }

        ExpandableSettingsSection(
            title = "Резервное копирование",
            expanded = isBackupExpanded,
            onToggle = { isBackupExpanded = !isBackupExpanded }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Сохраните все списки, заметки, категории и настройки в JSON-файл или восстановите их на любом устройстве.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { exportLauncher.launch("mylist_backup.json") },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .bounceClick(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Экспорт в файл", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .bounceClick(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Импорт из файла",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpandableSettingsSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "arrowRotation"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(UiSkeletonTokens.MainTileCornerRadius),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = BorderStroke(
            UiSkeletonTokens.BorderWidthStandard,
            if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(UiSkeletonTokens.MainTileCornerRadius))
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "▼",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.graphicsLayer { rotationZ = arrowRotation }
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.padding(bottom = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    content()
                }
            }
        }
    }
}